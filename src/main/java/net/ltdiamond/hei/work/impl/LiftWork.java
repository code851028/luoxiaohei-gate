package net.ltdiamond.hei.work.impl;

import net.ltdiamond.hei.work.Element;
import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.LingWorkContext;
import net.ltdiamond.hei.work.LingWorkResult;
import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.work.School;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 托物（御灵系）。
 *
 * <p>把视线所指的方块托起到它上方的空气处。负载取方块硬度，
 * 可搬运的最大硬度约等于结算强度——所以「搬石头」是新手的门槛，
 * 「搬黑曜石」是熟练者的特权。</p>
 *
 * <p>不做方块实体（箱子、熔炉），避免复制漏洞。</p>
 */
public final class LiftWork implements LingWork {

    @Override
    public School school() {
        return School.YULING;
    }

    @Override
    public float baseCost() {
        return HeiConfig.COMMON.lift.costValue();
    }

    @Override
    public float basePower() {
        return HeiConfig.COMMON.lift.powerValue();
    }

    @Override
    public int cooldownTicks() {
        return HeiConfig.COMMON.lift.cooldownValue();
    }

    @Override
    public float load(final LingWorkContext ctx) {
        if (ctx.targetBlock() == null) {
            return 0.0F;
        }
        final float hardness = ctx.level().getBlockState(ctx.targetBlock())
                .getDestroySpeed(ctx.level(), ctx.targetBlock());
        return hardness <= 0.0F ? 0.0F : Math.min(1.0F, hardness / 10.0F);
    }

    @Override
    public boolean canUse(final LingWorkContext ctx) {
        return ctx.targetBlock() != null;
    }

    @Override
    public LingWorkResult apply(final LingWorkContext ctx, final float power, final float cost) {
        final BlockPos pos = ctx.targetBlock();
        if (pos == null) {
            return LingWorkResult.fail(failKey("target"));
        }
        final BlockState state = ctx.level().getBlockState(pos);
        if (state.isAir()) {
            return LingWorkResult.fail(failKey("target"));
        }
        final float hardness = state.getDestroySpeed(ctx.level(), pos);
        if (hardness < 0.0F) {
            return LingWorkResult.fail(failKey("immovable"));
        }
        if (hardness > power) {
            return LingWorkResult.fail(failKey("heavy"));
        }
        if (ctx.level().getBlockEntity(pos) != null) {
            return LingWorkResult.fail(failKey("complex"));
        }

        BlockPos dest = pos.above();
        for (int i = 0; i < 3 && !ctx.level().getBlockState(dest).isAir(); i++) {
            dest = dest.above();
        }
        if (!ctx.level().getBlockState(dest).isAir()) {
            return LingWorkResult.fail(failKey("blocked"));
        }

        ctx.level().setBlockAndUpdate(dest, state);
        ctx.level().removeBlock(pos, false);
        return LingWorkResult.ok(cost);
    }
}
