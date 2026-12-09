package net.ltdiamond.hei.scatter;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.config.HeiSettings;
import net.ltdiamond.hei.config.HeiTuning;
import net.ltdiamond.hei.work.Element;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 散灵时对世界产生的影响。
 *
 * <p>原作里妖精散灵不是「消失」，而是把自身的属性还给天地：
 * 木系化作树，水系降雪，其余各系也各有现象。</p>
 *
 * <p>所有效果都遵守同一条安全规则：<b>只替换自然方块，不破坏建筑</b>，
 * 半径有上限，且可在配置里逐项关闭。</p>
 */
public final class ScatterEffects {

    /** 环境效果的最大半径（格）。避免一次散灵拖垮服务器。 */
    public static final int MAX_RADIUS = 64;

    private ScatterEffects() {
    }

    /**
     * 由空间半径换算散灵影响半径。
     *
     * <p>叙事上写作「方圆 n 里」，游戏内 1 里 = 16 格：
     * {@code n = max(1, 半径 / 8)}。</p>
     */
    public static int radiusOf(final int spaceRadius) {
        final int li = Math.max(1, spaceRadius / 8);
        return Math.min(MAX_RADIUS, li * 16);
    }

    /** 水系散灵：降雪、水面结冰。 */
    public static void snow(final ServerLevel level, final BlockPos center, final int radius) {
        if (!HeiSettings.scatterElement(level, Element.WATER)) {
            return;
        }
        final BlockState snow = Blocks.SNOW.defaultBlockState();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                final int x = center.getX() + dx;
                final int z = center.getZ() + dz;
                if (!level.isLoaded(new BlockPos(x, center.getY(), z))) {
                    continue;
                }
                final int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                final BlockPos surface = new BlockPos(x, y, z);
                final BlockPos below = surface.below();
                final BlockState belowState = level.getBlockState(below);

                if (belowState.is(Blocks.WATER)) {
                    level.setBlockAndUpdate(below, Blocks.ICE.defaultBlockState());
                    continue;
                }
                if (level.getBlockState(surface).canBeReplaced()) {
                    level.setBlockAndUpdate(surface, snow);
                }
            }
        }
    }

    /** 火系散灵：草木枯萎、余烬不散。 */
    public static void scorch(final ServerLevel level, final BlockPos center, final int radius) {
        if (!HeiSettings.scatterElement(level, Element.FIRE)) {
            return;
        }
        forEachSurface(level, center, radius, (pos, state) -> {
            if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)) {
                level.setBlockAndUpdate(pos, Blocks.COARSE_DIRT.defaultBlockState());
            } else if (state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN)) {
                level.removeBlock(pos, false);
            }
        });
    }

    /** 金系散灵：金属被抽出，散落成片。 */
    public static void metal(final ServerLevel level, final BlockPos center, final int radius) {
        if (!HeiSettings.scatterElement(level, Element.METAL)) {
            return;
        }
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                for (int dy = -8; dy <= 8; dy++) {
                    final BlockPos pos = center.offset(dx, dy, dz);
                    if (!level.isLoaded(pos)) {
                        continue;
                    }
                    final BlockState state = level.getBlockState(pos);
                    if (state.is(Blocks.IRON_ORE) || state.is(Blocks.DEEPSLATE_IRON_ORE)) {
                        level.removeBlock(pos, false);
                        Block.popResource(level, pos, new ItemStack(Items.IRON_NUGGET, 2));
                    }
                }
            }
        }
    }

    /** 土系散灵：地表龟裂、土石松动。 */
    public static void earth(final ServerLevel level, final BlockPos center, final int radius) {
        if (!HeiSettings.scatterElement(level, Element.EARTH)) {
            return;
        }
        forEachSurface(level, center, radius, (pos, state) -> {
            if (state.is(Blocks.GRASS_BLOCK)) {
                level.setBlockAndUpdate(pos, Blocks.COARSE_DIRT.defaultBlockState());
            } else if (state.is(Blocks.STONE) && level.random.nextFloat() < 0.15F) {
                level.setBlockAndUpdate(pos, Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
            }
        });
    }

    /** 逐列处理地表方块，统一做边界与可替换判断。 */
    private static void forEachSurface(final ServerLevel level, final BlockPos center, final int radius,
                                       final SurfaceAction action) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                final int x = center.getX() + dx;
                final int z = center.getZ() + dz;
                final int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                final BlockPos pos = new BlockPos(x, y - 1, z);
                if (!level.isLoaded(pos)) {
                    continue;
                }
                action.apply(pos, level.getBlockState(pos));
            }
        }
    }

    @FunctionalInterface
    private interface SurfaceAction {
        void apply(BlockPos pos, BlockState state);
    }

    /** 读取散灵总开关（供外部判断是否还需要做后续处理）。 */
    public static boolean enabled(final ServerLevel level) {
        return HeiSettings.scatterEnabled(level);
    }

    /** 供命令/调试读取配置里的半径上限。 */
    public static int configuredCap() {
        return (int) HeiTuning.f(HeiConfig.COMMON.scatterRadiusCap, MAX_RADIUS);
    }
}
