package net.ltdiamond.hei.work.impl;

import net.ltdiamond.hei.work.Element;
import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.LingWorkContext;
import net.ltdiamond.hei.work.LingWorkResult;
import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.work.School;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 木·生（御灵·木）。
 *
 * <p>原作：木系与「生成」相关——风息、若竹、木落仙人都是让植物长出来，而不是发射木箭。
 * 因此木系的核心不是投射物，而是<b>在世界里生成木制方块</b>。</p>
 *
 * <p>强度决定能长出多高的一段树干；熟练者还能在顶端带出树冠。
 * 生成物是真实方块，可被火烧、可被破坏，这是木系天然的弱点。</p>
 */
public final class GrowWoodWork implements LingWork {

    private static final int MAX_HEIGHT = 6;

    @Override
    public School school() {
        return School.YULING;
    }

    @Override
    public Element element() {
        return Element.WOOD;
    }

    @Override
    public float baseCost() {
        return HeiConfig.COMMON.growWood.costValue();
    }

    @Override
    public float basePower() {
        return HeiConfig.COMMON.growWood.powerValue();
    }

    @Override
    public int cooldownTicks() {
        return HeiConfig.COMMON.growWood.cooldownValue();
    }

    @Override
    public float load(final LingWorkContext ctx) {
        return 0.25F;
    }

    @Override
    public LingWorkResult apply(final LingWorkContext ctx, final float power, final float cost) {
        final BlockPos base = findBase(ctx);
        if (base == null) {
            return LingWorkResult.fail(failKey("space"));
        }

        final int height = Math.max(1, Math.min(MAX_HEIGHT, Math.round(power)));
        final BlockState log = Blocks.OAK_LOG.defaultBlockState();
        int placed = 0;
        for (int i = 0; i < height; i++) {
            final BlockPos pos = base.above(i);
            if (canReplace(ctx, pos)) {
                ctx.level().setBlockAndUpdate(pos, log);
                placed++;
            }
        }
        if (placed == 0) {
            return LingWorkResult.fail(failKey("space"));
        }

        if (power >= 4.5F) {
            final BlockPos crown = base.above(placed);
            final BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState()
                    .setValue(LeavesBlock.PERSISTENT, Boolean.TRUE);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (canReplace(ctx, crown.offset(dx, 0, dz))) {
                        ctx.level().setBlockAndUpdate(crown.offset(dx, 0, dz), leaves);
                    }
                }
            }
        }
        return LingWorkResult.ok(cost);
    }

    private static BlockPos findBase(final LingWorkContext ctx) {
        if (ctx.targetBlock() != null) {
            final BlockPos above = ctx.targetBlock().above();
            if (canReplace(ctx, above)) {
                return above;
            }
            return null;
        }
        final BlockPos front = BlockPos.containing(ctx.ahead(2.0D));
        return canReplace(ctx, front) ? front : null;
    }

    private static boolean canReplace(final LingWorkContext ctx, final BlockPos pos) {
        return ctx.level().isLoaded(pos) && ctx.level().getBlockState(pos).canBeReplaced();
    }
}
