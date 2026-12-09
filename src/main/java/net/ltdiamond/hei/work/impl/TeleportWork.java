package net.ltdiamond.hei.work.impl;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.effect.WorkVisuals;
import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.LingWorkContext;
import net.ltdiamond.hei.work.LingWorkResult;
import net.ltdiamond.hei.work.School;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * 传送（空间系）。
 *
 * <p>原作：传送是空间系最基本的施展方法，在一定距离内从一个位置瞬间移动到另一个位置。
 * 小黑可以传送 50 米，宿诃能传送 200 米——两人都练了很久；
 * 而且<b>小黑不需要依赖视觉</b>就能把传送门放对位置。</p>
 *
 * <p>因此本模组：</p>
 * <ul>
 *     <li>距离由<b>空间大小与熟练度</b>共同决定，不是固定值；</li>
 *     <li><b>不做视线判定</b>——传送是「开门」，门后是什么不影响能不能开；</li>
 *     <li>只要求落点可以站立，否则按步回退，避免卡墙与窒息。</li>
 * </ul>
 *
 * <p>距离公式（格）：{@code 4 + 半径 × (0.5 + 1.0 × 熟练度)}，上限 128 格。</p>
 * <pre>
 *   半径 4、熟练度 0     → 6 格
 *   半径 24、熟练度 1.0  → 40 格
 *   半径 48、熟练度 1.0  → 76 格（小黑级）
 * </pre>
 * <p>宿诃级的 200 米超出玩家上限，属于传说人物，不做进数值。</p>
 */
public final class TeleportWork implements LingWork {

    /** 基础距离（格）。 */
    private static final double BASE_DISTANCE = 4.0D;
    /** 每点空间半径提供的基础距离。 */
    private static final double RADIUS_FACTOR = 0.5D;
    /** 熟练度对半径系数的放大。 */
    private static final double MASTERY_FACTOR = 1.0D;
    /** 距离上限（格）。 */
    private static final double MAX_DISTANCE = 128.0D;

    @Override
    public School school() {
        return School.KONGJIAN;
    }

    @Override
    public float baseCost() {
        return HeiConfig.COMMON.teleport.costValue();
    }

    @Override
    public float basePower() {
        return HeiConfig.COMMON.teleport.powerValue();
    }

    @Override
    public int cooldownTicks() {
        return HeiConfig.COMMON.teleport.cooldownValue();
    }

    @Override
    public float load(final LingWorkContext ctx) {
        return (float) (distance(ctx) / MAX_DISTANCE);
    }

    @Override
    public LingWorkResult apply(final LingWorkContext ctx, final float power, final float cost) {
        final ServerPlayer player = ctx.player();
        final double distance = distance(ctx);
        final Vec3 look = ctx.look();
        final Vec3 from = player.position();

        Vec3 dest = null;
        for (double d = distance; d >= 1.0D; d -= 0.5D) {
            final Vec3 candidate = from.add(look.scale(d));
            if (isStandable(ctx, candidate)) {
                dest = candidate;
                break;
            }
        }
        if (dest == null) {
            return LingWorkResult.fail(failKey("blocked"));
        }

        player.teleportTo(dest.x, dest.y, dest.z);
        player.fallDistance = 0.0F;
        if (ctx.level() instanceof net.minecraft.server.level.ServerLevel level) {
            WorkVisuals.teleport(level, from, dest);
        }
        return LingWorkResult.ok(cost);
    }

    /** 距离 = 基础 + 半径 × (0.5 + 熟练掌握度)，封顶 128。 */
    private static double distance(final LingWorkContext ctx) {
        final ILing ling = ctx.player().getCapability(LingCapability.LING).orElse(null);
        final int radius = ling == null ? 4 : ling.getRadius();
        final double factor = RADIUS_FACTOR + MASTERY_FACTOR * ctx.mastery01();
        return Math.min(MAX_DISTANCE, BASE_DISTANCE + radius * factor);
    }

    private static boolean isStandable(final LingWorkContext ctx, final Vec3 point) {
        final BlockPos feet = BlockPos.containing(point.x, point.y, point.z);
        if (!ctx.level().hasChunkAt(feet)) {
            return false;
        }
        final BlockState feetState = ctx.level().getBlockState(feet);
        final BlockState headState = ctx.level().getBlockState(feet.above());
        return !feetState.isSuffocating(ctx.level(), feet)
                && !headState.isSuffocating(ctx.level(), feet.above());
    }
}
