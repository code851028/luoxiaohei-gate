package net.ltdiamond.hei.work.impl;

import net.ltdiamond.hei.work.Element;
import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.LingWorkContext;
import net.ltdiamond.hei.work.LingWorkExecutor;
import net.ltdiamond.hei.work.LingWorkResult;
import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.work.School;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * 切割（御灵·金）。
 *
 * <p>对实体造成灵质伤害，或直接切开方块。切割的「锋利度」由强度决定：
 * 可切硬度上限约等于 {@code 3 × 强度}，因此新手切得动泥土与木头，
 * 熟练者才能切开铁与深板岩。</p>
 */
public final class CutWork implements LingWork {

    @Override
    public School school() {
        return School.YULING;
    }

    @Override
    public Element element() {
        return Element.METAL;
    }

    @Override
    public float baseCost() {
        return HeiConfig.COMMON.cut.costValue();
    }

    @Override
    public float basePower() {
        return HeiConfig.COMMON.cut.powerValue();
    }

    @Override
    public int cooldownTicks() {
        return HeiConfig.COMMON.cut.cooldownValue();
    }

    @Override
    public float load(final LingWorkContext ctx) {
        if (ctx.targetBlock() == null) {
            return 0.1F;
        }
        final float hardness = ctx.level().getBlockState(ctx.targetBlock())
                .getDestroySpeed(ctx.level(), ctx.targetBlock());
        return hardness <= 0.0F ? 0.0F : Math.min(1.0F, hardness / 6.0F);
    }

    @Override
    public LingWorkResult apply(final LingWorkContext ctx, final float power, final float cost) {
        final Entity target = LingWorkExecutor.entityInFront(ctx, 4.0D);
        if (target != null) {
            target.hurt(ctx.level().damageSources().playerAttack(ctx.player()), power * 2.0F);
            return LingWorkResult.ok(cost);
        }

        final BlockPos pos = ctx.targetBlock();
        if (pos == null) {
            return LingWorkResult.fail(failKey("target"));
        }
        final BlockState state = ctx.level().getBlockState(pos);
        final float hardness = state.getDestroySpeed(ctx.level(), pos);
        if (hardness < 0.0F) {
            return LingWorkResult.fail(failKey("immovable"));
        }
        if (hardness > power * 3.0F) {
            return LingWorkResult.fail(failKey("too_hard"));
        }

        final BlockEntity blockEntity = ctx.level().getBlockEntity(pos);
        final List<ItemStack> drops = Block.getDrops(
                state, ctx.level(), pos, blockEntity, ctx.player(), ctx.player().getMainHandItem());
        ctx.level().removeBlock(pos, false);
        for (final ItemStack stack : drops) {
            if (!ctx.player().getInventory().add(stack)) {
                Block.popResource(ctx.level(), pos, stack);
            }
        }
        return LingWorkResult.ok(cost);
    }
}
