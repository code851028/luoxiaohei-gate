package net.ltdiamond.hei.work.impl;

import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.LingWorkContext;
import net.ltdiamond.hei.work.LingWorkResult;
import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.work.School;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * 传送（空间系）。
 *
 * <p>原作：传送是空间系最基本的施展方法，在一定距离内从一个位置瞬间移动到另一个位置。
 * 本模组把「距离」交给熟练度决定：{@code 6 + 8 × 熟练度} 格，上限 14 格。</p>
 *
 * <p>因为传送是「开一道门」而非「飞行」，它<b>允许穿过薄墙</b>；
 * 但落点必须是可站立的空间，否则按步回退，避免卡墙与窒息。</p>
 */
public final class TeleportWork implements LingWork {

    private static final double BASE_DISTANCE = 6.0D;
    private static final double MASTERY_DISTANCE = 8.0D;
    private static final double MAX_DISTANCE = 14.0D;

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
        final Vec3 eye = ctx.originVec();
        final Vec3 look = ctx.look();

        Vec3 dest = null;
        for (double d = distance; d >= 1.0D; d -= 0.5D) {
            final Vec3 candidate = eye.add(look.scale(d));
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
        return LingWorkResult.ok(cost);
    }

    private static double distance(final LingWorkContext ctx) {
        return Math.min(MAX_DISTANCE, BASE_DISTANCE + MASTERY_DISTANCE * ctx.mastery01());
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
