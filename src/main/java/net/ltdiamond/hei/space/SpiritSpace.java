package net.ltdiamond.hei.space;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * 灵质空间的维度常量与坐标换算。
 *
 * <p>所有玩家的灵质空间都在同一个维度 {@code hei:lingzhi_space} 里，
 * 按 1024×1024 的格子划分；这样比「每人一个动态维度」稳定得多，
 * 服务器重启、区块卸载都不会出问题。</p>
 */
public final class SpiritSpace {

    /** 维度 key。 */
    public static final ResourceKey<Level> DIMENSION =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation(HeiMod.MOD_ID, "lingzhi_space"));

    /** 每个格子的边长（格）。 */
    public static final int CELL_SIZE = 1024;
    /** 每行的格子数。 */
    public static final int CELLS_PER_ROW = 64;
    /** 空间地面的基准高度。 */
    public static final int BASE_Y = 64;

    private SpiritSpace() {
    }

    /** 取灵质空间维度；维度未加载时返回 null。 */
    public static ServerLevel level(final net.minecraft.server.MinecraftServer server) {
        return server.getLevel(DIMENSION);
    }

    /** 槽位 → 原点。 */
    public static BlockPos originOf(final int slot) {
        final int cellX = Math.floorMod(slot, CELLS_PER_ROW);
        final int cellZ = Math.floorDiv(slot, CELLS_PER_ROW);
        return new BlockPos(cellX * CELL_SIZE, BASE_Y, cellZ * CELL_SIZE);
    }

    /** 坐标 → 槽位；不在任何格子里返回 -1。 */
    public static int slotAt(final BlockPos pos) {
        final int cellX = Math.floorDiv(pos.getX(), CELL_SIZE);
        final int cellZ = Math.floorDiv(pos.getZ(), CELL_SIZE);
        if (cellX < 0 || cellX >= CELLS_PER_ROW || cellZ < 0) {
            return -1;
        }
        return cellZ * CELLS_PER_ROW + cellX;
    }

    /** 是否属于某个格子的可建造范围（格子中心 ±256）。 */
    public static boolean inBuildableArea(final BlockPos pos) {
        final int cellX = Math.floorDiv(pos.getX(), CELL_SIZE);
        final int cellZ = Math.floorDiv(pos.getZ(), CELL_SIZE);
        final int localX = pos.getX() - cellX * CELL_SIZE;
        final int localZ = pos.getZ() - cellZ * CELL_SIZE;
        return localX >= 256 && localX < CELL_SIZE - 256
                && localZ >= 256 && localZ < CELL_SIZE - 256;
    }
}
