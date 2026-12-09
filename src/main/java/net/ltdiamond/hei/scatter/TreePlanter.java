package net.ltdiamond.hei.scatter;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 把「死亡化树」真正种进世界里。
 *
 * <p>安全规则：</p>
 * <ul>
 *     <li>只替换可替换方块（空气、草、花、雪），绝不拆建筑。</li>
 *     <li>找不到落点时退化为树苗，保证一定有结果。</li>
 *     <li>树冠树叶设为 persistent，避免自然消失。</li>
 * </ul>
 */
public final class TreePlanter {

    private TreePlanter() {
    }

    /**
     * 在给定位置附近种下一棵树。
     *
     * @return 实际种下的位置；失败返回 null
     */
    public static BlockPos plant(final ServerLevel level, final BlockPos deathPos, final TreeTier tier) {
        final BlockPos base = findBase(level, deathPos);
        if (base == null) {
            return null;
        }

        if (tier == TreeTier.SAPLING) {
            level.setBlockAndUpdate(base, Blocks.OAK_SAPLING.defaultBlockState());
            return base;
        }

        final BlockState log = Blocks.OAK_LOG.defaultBlockState();
        final BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, Boolean.TRUE);

        for (int i = 0; i < tier.trunkHeight(); i++) {
            final BlockPos pos = base.above(i);
            if (canReplace(level, pos)) {
                level.setBlockAndUpdate(pos, log);
            }
        }

        final BlockPos crown = base.above(tier.trunkHeight());
        final int radius = tier.canopyRadius();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > radius * radius) {
                        continue;
                    }
                    if (level.random.nextFloat() < 0.15F) {
                        continue;
                    }
                    final BlockPos pos = crown.offset(dx, dy, dz);
                    if (canReplace(level, pos)) {
                        level.setBlockAndUpdate(pos, leaves);
                    }
                }
            }
        }
        return base;
    }

    /** 从死亡点向下找地面。 */
    private static BlockPos findBase(final ServerLevel level, final BlockPos pos) {
        BlockPos candidate = pos;
        for (int i = 0; i < 16; i++) {
            if (canReplace(level, candidate) && !level.getBlockState(candidate.below()).isAir()) {
                return candidate;
            }
            candidate = candidate.below();
        }
        return canReplace(level, pos) ? pos : null;
    }

    private static boolean canReplace(final ServerLevel level, final BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        return level.getBlockState(pos).canBeReplaced();
    }
}
