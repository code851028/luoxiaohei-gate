package net.ltdiamond.hei.ling;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.config.HeiTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * 对灵的感知。
 *
 * <p>原作：感知灵的波动是一种体质表现，与对灵的运用程度有关，也有相关天赋，
 * 也可以单独练习。因此在本模组中：<b>所有灵的使用者天生就能感知</b>，
 * 它不是术法、不占技能位、不需要解锁。</p>
 *
 * <p>个体差异只体现在两个量上：</p>
 * <ul>
 *     <li><b>范围</b>——由灵质空间大小决定：{@code 8 + 0.5 × 半径} 格。</li>
 *     <li><b>精度</b>——由感知熟练度与空间大小共同决定，分三档。</li>
 * </ul>
 *
 * <p>感知只对「含灵之物」生效（妖精、玩家、灵兽、灵草、灵脉、残留灵），
 * 不显示地形，因此不构成透视。</p>
 */
public final class Perception {

    /** 感知熟练度在 {@link ILing} 中的键。 */
    public static final ResourceLocation MASTERY_KEY = new ResourceLocation(HeiMod.MOD_ID, "perception");

    /** 基础感知半径。 */
    public static final float BASE_RADIUS = 8.0F;
    /** 每点空间半径带来的感知加成。 */
    public static final float RADIUS_PER_SIZE = 0.5F;
    /** 方块干扰的默认采样参数与惩罚。 */
    public static final int INTERFERENCE_RADIUS = 5;
    public static final int INTERFERENCE_VERTICAL = 2;
    public static final float INTERFERENCE_RADIUS_PENALTY = 0.30F;
    public static final float INTERFERENCE_PRECISION_PENALTY = 0.20F;

    private Perception() {
    }

    /** 感知半径（格）。 */
    public static float radius(final ILing ling) {
        return HeiTuning.f(HeiConfig.COMMON.perceptionBaseRadius, BASE_RADIUS)
                + HeiTuning.f(HeiConfig.COMMON.perceptionRadiusPerSize, RADIUS_PER_SIZE) * ling.getRadius();
    }

    /**
     * 感知精度，0–1。
     *
     * <pre>
     *   P = 0.25 + 0.5 × 熟练度/100 + 0.25 × 半径/48
     * </pre>
     */
    public static float precision(final ILing ling) {
        final float mastery = Math.min(1.0F, Math.max(0.0F, ling.getMastery(MASTERY_KEY) / 100.0F));
        final float size = Math.min(1.0F, Math.max(0.0F, ling.getRadius() / 48.0F));
        final float base = HeiTuning.f(HeiConfig.COMMON.perceptionPrecisionBase, 0.25F);
        final float fromMastery = HeiTuning.f(HeiConfig.COMMON.perceptionPrecisionMastery, 0.5F);
        final float fromSize = HeiTuning.f(HeiConfig.COMMON.perceptionPrecisionSize, 0.25F);
        return clamp01(base + fromMastery * mastery + fromSize * size);
    }

    /** 感知半径（含方块干扰）：{@code 基础半径 × (1 − 占比 × 半径惩罚)}。 */
    public static float radius(final ILing ling, final Player player) {
        final float penalty = HeiTuning.f(
                HeiConfig.COMMON.perceptionBlockInterferenceRadiusPenalty, INTERFERENCE_RADIUS_PENALTY);
        return radius(ling) * (1.0F - interference(player) * penalty);
    }

    /** 感知精度（含方块干扰）：{@code clamp01(基础精度 − 占比 × 精度惩罚)}。 */
    public static float precision(final ILing ling, final Player player) {
        final float penalty = HeiTuning.f(
                HeiConfig.COMMON.perceptionBlockInterferencePrecisionPenalty, INTERFERENCE_PRECISION_PENALTY);
        return clamp01(precision(ling) - interference(player) * penalty);
    }

    /**
     * 方块干扰：以玩家为中心，统计水平半径 radius、垂直半径 vertical 范围内的实心方块占比（0–1）。
     *
     * <p>用 {@code isSolidRender} 判断实心（空气/水/草/花不算）；在露天时接近 0，
     * 室内/地下/石堆里接近 1。占比越高，感知半径与精度被压得越低。</p>
     */
    public static float interference(final Player player) {
        if (!HeiTuning.b(HeiConfig.COMMON.perceptionBlockInterference, true)) {
            return 0.0F;
        }
        final int radius = Math.max(1,
                HeiTuning.i(HeiConfig.COMMON.perceptionBlockInterferenceRadius, INTERFERENCE_RADIUS));
        final int vertical = Math.max(0,
                HeiTuning.i(HeiConfig.COMMON.perceptionBlockInterferenceVertical, INTERFERENCE_VERTICAL));
        final BlockPos center = player.blockPosition();
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int solid = 0;
        int total = 0;
        for (int y = -vertical; y <= vertical; y++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + z * z > radius * radius) {
                        continue;
                    }
                    cursor.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                    total++;
                    if (player.level().getBlockState(cursor).isSolidRender(player.level(), cursor)) {
                        solid++;
                    }
                }
            }
        }
        return total == 0 ? 0.0F : (float) solid / total;
    }

    public static Tier tier(final float precision) {
        if (precision >= 0.7F) {
            return Tier.RESOLVED;
        }
        if (precision >= 0.4F) {
            return Tier.CLEAR;
        }
        return Tier.VAGUE;
    }

    private static float clamp01(final float value) {
        return Math.min(1.0F, Math.max(0.0F, value));
    }

    /** 感知精度档位。 */
    public enum Tier {
        /** 只有方向与距离档位。 */
        VAGUE,
        /** 精确位置，可按系别着色。 */
        CLEAR,
        /** 可分辨归属与残留时间。 */
        RESOLVED
    }
}
