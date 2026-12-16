package net.ltdiamond.hei.metal;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.config.HeiSettings;
import net.ltdiamond.hei.config.HeiTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * 金系金属片的动量物理模型。
 *
 * <p>把「飞出去的金属片」当成一个有质量、有速度的实体：</p>
 * <ul>
 *     <li>动量 {@code p = m × v}。质量取决于形态：剑 1.6、镖 0.55、盘 1.0；
 *         满速是 {@code FLY_SPEED × 形态速度倍率}（剑约 1.19、镖约 2.03、盘 1.4 格/tick）。</li>
 *     <li><b>打生物</b>：把动量传给目标，Δv = p × 0.5 / 目标质量（上限 1.2）。
 *         目标质量 = 0.4 + 最大生命 × 0.12：鸡约 0.9、玩家约 2.8、铁傀儡约 12.4。
 *         所以轻的小生物会被击飞，重甲/首领几乎不动；伤害随当前速度/满速衰减（下限 35%）。</li>
 *     <li><b>打方块</b>：只有硬度 ≤ 0.6 的薄脆方块（植物、树叶、玻璃、泥土、沙砾等）
 *         且动量 ≥ {@code max(0.15, 硬度 × 3)} 才能切穿；切穿会消耗动量并继续飞，
 *         切不动就弹回（火花 + 声音）。可用 GameRule {@code heiMetalBlockBreak} 关闭。</li>
 * </ul>
 *
 * <p>系数都在 {@code config/hei-common.toml} 的 {@code [work.metal]} 段。</p>
 */
public final class MetalPhysics {

    /** 目标质量的基础值。 */
    private static final double TARGET_MASS_BASE = 0.4D;
    /** 每点最大生命折算的目标质量。 */
    private static final double TARGET_MASS_PER_HEALTH = 0.12D;
    /** 切穿方块的最低动量（保证引导模式也能切植物）。 */
    private static final double MIN_CUT_COST = 0.15D;

    private MetalPhysics() {
    }

    /** 形态质量。 */
    public static double mass(final int morph) {
        if (morph == MetalState.MORPH_SWORD) {
            return HeiTuning.d(HeiConfig.COMMON.metalMassSword, 1.6D);
        }
        if (morph == MetalState.MORPH_DART) {
            return HeiTuning.d(HeiConfig.COMMON.metalMassDart, 0.55D);
        }
        return HeiTuning.d(HeiConfig.COMMON.metalMassDisk, 1.0D);
    }

    /** 形态的满速（格/tick）。 */
    public static double nominalSpeed(final int morph) {
        return MetalShardEntity.FLY_SPEED * MetalState.speedMultiplier(morph);
    }

    /** 动量 p = m × v。 */
    public static double momentum(final int morph, final double speed) {
        return mass(morph) * speed;
    }

    /** 伤害随动量衰减：当前速度 / 满速，夹在 [minDamageScale, 1]。 */
    public static double damageScale(final double speed, final int morph) {
        final double nominal = nominalSpeed(morph);
        if (nominal < 1.0E-4D) {
            return 1.0D;
        }
        final double min = HeiTuning.d(HeiConfig.COMMON.metalMinDamageScale, 0.35D);
        return Math.max(min, Math.min(1.0D, speed / nominal));
    }

    /** 目标质量（越大越难推动）。 */
    public static double targetMass(final LivingEntity entity) {
        return Math.max(0.5D, TARGET_MASS_BASE + entity.getMaxHealth() * TARGET_MASS_PER_HEALTH);
    }

    /**
     * 把动量传给目标：Δv = p × 系数 / 目标质量，封顶；地面目标再补一点上抛。
     * 玩家的移动由客户端权威，额外补发一次速度包，保证击退立刻可见。
     */
    public static void applyKnockback(final LivingEntity target, final Vec3 velocity, final int morph) {
        final double speed = velocity.length();
        if (speed < 1.0E-4D) {
            return;
        }
        final double factor = HeiTuning.d(HeiConfig.COMMON.metalKnockbackFactor, 0.5D);
        final double cap = HeiTuning.d(HeiConfig.COMMON.metalKnockbackCap, 1.2D);
        final double dv = Math.min(cap, momentum(morph, speed) * factor / targetMass(target));
        if (dv < 1.0E-4D) {
            return;
        }
        Vec3 impulse = velocity.normalize().scale(dv);
        if (target.onGround()) {
            impulse = impulse.add(0.0D, Math.min(0.18D, dv * 0.35D), 0.0D);
        }
        target.setDeltaMovement(target.getDeltaMovement().add(impulse));
        target.hurtMarked = true;
        if (target instanceof ServerPlayer player && player.connection != null) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
    }

    /**
     * 这种方块能不能被金属片切穿。
     *
     * <p>条件：非空气/液体、可破坏（硬度 ≥ 0）、硬度 ≤ 配置上限、且
     * GameRule/配置允许切穿方块。</p>
     */
    public static boolean canCut(final ServerLevel level, final BlockPos pos, final BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        final float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0.0F) {
            return false;
        }
        final double max = HeiTuning.d(HeiConfig.COMMON.metalBlockBreakMaxHardness, 0.6D);
        if (hardness > max) {
            return false;
        }
        return HeiSettings.metalBreakBlocks(level);
    }

    /** 切穿方块需要的动量：max(0.15, 硬度 × 系数)。 */
    public static double cutCost(final ServerLevel level, final BlockPos pos, final BlockState state) {
        final float hardness = Math.max(0.0F, state.getDestroySpeed(level, pos));
        final double factor = HeiTuning.d(HeiConfig.COMMON.metalBlockBreakMomentumFactor, 3.0D);
        return Math.max(MIN_CUT_COST, hardness * factor);
    }

    /** 切穿/弹回后仍低于这个动量就回位。 */
    public static double minFlightMomentum() {
        return HeiTuning.d(HeiConfig.COMMON.metalMinFlightMomentum, 0.25D);
    }

    /** 主人当前模式能否用金属片切方块：旁观者与冒险模式不能（生存/创造可以）。 */
    public static boolean ownerMayBreak(final Player owner) {
        if (owner.isSpectator()) {
            return false;
        }
        if (owner instanceof ServerPlayer player) {
            final GameType type = player.gameMode.getGameModeForPlayer();
            return type != GameType.ADVENTURE && type != GameType.SPECTATOR;
        }
        return true;
    }
}
