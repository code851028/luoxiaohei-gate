package net.ltdiamond.hei.work.impl;

import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.LingWorkContext;
import net.ltdiamond.hei.work.LingWorkResult;
import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.work.School;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * 吞噬（空间系）。
 *
 * <p>原作：无限的空间系特性为吞噬，能对附近的物体进行形状为圆形的空间吞噬；
 * 吞噬为瞬时，相当于瞬间让附近圆形范围内的物体进入自己的灵质空间，可以多次发动。
 * <b>弱点是无法吞噬生灵</b>（所以虚淮那种纯物质灵构成的身体才被吞掉手臂）。</p>
 *
 * <p>本模组严格保留这条限制：只吞方块与掉落的物品，绝不作用于任何活着的实体。
 * 吞入的方块直接化为掉落物进入背包；「存入灵质空间」的仓储化留到 M2。</p>
 *
 * <p>半径由熟练度决定（1–3 格），单次可吞的上限由强度决定，
 * 因此「越熟练，一次吞得越多、越大」。耗灵按候选方块数量折算负载。</p>
 */
public final class DevourWork implements LingWork {

    private static final double MIN_RADIUS = 1.0D;
    private static final double MAX_RADIUS = 3.0D;
    private static final int MAX_BLOCKS = 48;

    @Override
    public School school() {
        return School.KONGJIAN;
    }

    @Override
    public float baseCost() {
        return HeiConfig.COMMON.devour.costValue();
    }

    @Override
    public float basePower() {
        return HeiConfig.COMMON.devour.powerValue();
    }

    @Override
    public int cooldownTicks() {
        return HeiConfig.COMMON.devour.cooldownValue();
    }

    @Override
    public float load(final LingWorkContext ctx) {
        return Math.min(1.0F, countCandidates(ctx, radiusOf(ctx)) / 24.0F);
    }

    @Override
    public LingWorkResult apply(final LingWorkContext ctx, final float power, final float cost) {
        final double radius = radiusOf(ctx);
        final int limit = Math.min(MAX_BLOCKS, 8 + Math.round(power * 6.0F));
        final List<BlockPos> targets = collect(ctx, radius, limit, power * 2.0F);
        if (targets.isEmpty()) {
            return LingWorkResult.fail(failKey("target"));
        }

        final ServerPlayer player = ctx.player();
        int count = 0;
        for (final BlockPos pos : targets) {
            final BlockState state = ctx.level().getBlockState(pos);
            final BlockEntity blockEntity = ctx.level().getBlockEntity(pos);
            final List<ItemStack> drops = Block.getDrops(state, ctx.level(), pos, blockEntity, player,
                    player.getMainHandItem());
            ctx.level().removeBlock(pos, false);
            for (final ItemStack stack : drops) {
                if (!player.getInventory().add(stack)) {
                    Block.popResource(ctx.level(), pos, stack);
                }
            }
            count++;
        }

        return LingWorkResult.ok(cost, Component.translatable("work.hei.devour.done", count));
    }

    private static double radiusOf(final LingWorkContext ctx) {
        return MIN_RADIUS + (MAX_RADIUS - MIN_RADIUS) * ctx.mastery01();
    }

    private static int countCandidates(final LingWorkContext ctx, final double radius) {
        return scan(ctx, radius, 24, Float.MAX_VALUE).size();
    }

    private static List<BlockPos> collect(final LingWorkContext ctx, final double radius,
                                          final int limit, final float maxHardness) {
        return scan(ctx, radius, limit, maxHardness);
    }

    private static List<BlockPos> scan(final LingWorkContext ctx, final double radius, final int limit,
                                       final float maxHardness) {
        final BlockPos center = ctx.targetBlock() != null ? ctx.targetBlock() : ctx.origin();
        final int r = (int) Math.ceil(radius);
        final double r2 = radius * radius;
        final List<BlockPos> list = new ArrayList<>();

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy + dz * dz > r2) {
                        continue;
                    }
                    final BlockPos pos = center.offset(dx, dy, dz);
                    if (!ctx.level().isLoaded(pos)) {
                        continue;
                    }
                    final BlockState state = ctx.level().getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    if (state.getDestroySpeed(ctx.level(), pos) < 0.0F) {
                        continue;
                    }
                    list.add(pos);
                    if (list.size() >= limit) {
                        return list;
                    }
                }
            }
        }
        return list;
    }
}
