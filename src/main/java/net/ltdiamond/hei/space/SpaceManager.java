package net.ltdiamond.hei.space;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.ling.LingEvents;
import net.ltdiamond.hei.registry.ModBlocks;
import net.ltdiamond.hei.scatter.MasterlessSpaceData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/**
 * 进出灵质空间。
 *
 * <p>空间是**真实维度**里的一格：第一次进入时铺一块白色地板，
 * 之后玩家自己建造。离开时回到进入前的位置。</p>
 */
public final class SpaceManager {

    private SpaceManager() {
    }

    /** 进入自己的灵质空间。 */
    public static boolean enter(final ServerPlayer player) {
        final ServerLevel spaceLevel = SpiritSpace.level(player.server);
        if (spaceLevel == null) {
            player.displayClientMessage(Component.translatable("space.hei.unavailable"), true);
            return false;
        }

        final SpiritSpaceData data = SpiritSpaceData.get(player.server.overworld());
        final int slot = data.slotFor(player.getUUID());
        final BlockPos origin = SpiritSpace.originOf(slot);
        ensurePlatform(spaceLevel, origin, roomRadius(player), player.getUUID());

        data.setReturnPoint(player.getUUID(), player.level().dimension().location(), player.blockPosition());
        player.teleportTo(spaceLevel,
                origin.getX() + 0.5D,
                origin.getY() + 1.0D,
                origin.getZ() + 0.5D,
                player.getYRot(),
                player.getXRot());
        player.displayClientMessage(Component.translatable("space.hei.entered"), true);
        HeiMod.LOGGER.debug("[hei] {} 进入灵质空间 slot={}", player.getGameProfile().getName(), slot);
        return true;
    }

    /** 离开灵质空间，回到进入前的位置。 */
    public static boolean leave(final ServerPlayer player) {
        final SpiritSpaceData data = SpiritSpaceData.get(player.server.overworld());
        final SpiritSpaceData.ReturnPoint point = data.returnPoint(player.getUUID()).orElse(null);

        final ServerLevel target;
        final BlockPos pos;
        if (point == null) {
            target = player.server.overworld();
            pos = target.getSharedSpawnPos();
        } else {
            final ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, point.dimension());
            final ServerLevel resolved = player.server.getLevel(key);
            target = resolved == null ? player.server.overworld() : resolved;
            pos = point.pos();
        }

        player.teleportTo(target, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                player.getYRot(), player.getXRot());
        data.clearReturnPoint(player.getUUID());
        player.displayClientMessage(Component.translatable("space.hei.left"), true);
        return true;
    }

    /** 以访客身份进入房主的空间（需要白名单）。 */
    public static boolean visit(final ServerPlayer visitor, final ServerPlayer owner) {
        final SpiritSpaceData data = SpiritSpaceData.get(visitor.server.overworld());
        // 访问自己的空间不需要进白名单
        if (owner.getUUID().equals(visitor.getUUID())) {
            return enter(visitor);
        }
        if (!data.isVisitor(owner.getUUID(), visitor.getUUID())) {
            visitor.displayClientMessage(Component.translatable("space.hei.not_invited"), true);
            return false;
        }
        final ServerLevel spaceLevel = SpiritSpace.level(visitor.server);
        if (spaceLevel == null) {
            visitor.displayClientMessage(Component.translatable("space.hei.unavailable"), true);
            return false;
        }
        final int slot = data.slotFor(owner.getUUID());
        final BlockPos origin = SpiritSpace.originOf(slot);
        ensurePlatform(spaceLevel, origin, roomRadius(owner), owner.getUUID());
        data.setReturnPoint(visitor.getUUID(), visitor.level().dimension().location(), visitor.blockPosition());
        visitor.teleportTo(spaceLevel,
                origin.getX() + 0.5D,
                origin.getY() + 1.0D,
                origin.getZ() + 0.5D,
                visitor.getYRot(),
                visitor.getXRot());
        visitor.displayClientMessage(Component.translatable("space.hei.visited",
                owner.getGameProfile().getName()), true);
        return true;
    }

    /** 认主：把附近的无主空间并入自己的灵质空间。 */
    public static boolean claim(final ServerPlayer player) {
        final MasterlessSpaceData data = MasterlessSpaceData.get(player.server.overworld());
        final MasterlessSpaceData.Entry entry = data.removeNearest(player.blockPosition(), 8.0D);
        if (entry == null) {
            player.displayClientMessage(Component.translatable("space.hei.no_masterless"), true);
            return false;
        }
        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        if (ling == null) {
            return false;
        }
        ling.setRadius(Math.max(ling.getRadius(), entry.spaceRadius()));
        LingEvents.syncTo(player);
        player.displayClientMessage(Component.translatable("space.hei.claimed", ling.getRadius()), true);
        return true;
    }

    /** 房间半径：至少 8 格，最多 24 格（再大会让一次铺块变得很卡）。 */
    private static int roomRadius(final ServerPlayer player) {
        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        final int radius = ling == null ? 8 : ling.getRadius();
        return Math.max(8, Math.min(24, radius));
    }

    /**
     * 第一次进入时搭出白色空间；已有房间则（仅旧格局）修补一次边缘。
     *
     * <p>形状（docs/01 5.3）：圆形、白色、空。几何（0.9.5 起）：</p>
     * <ul>
     *     <li>内部可视半径 R（R = clamp(空间半径, 8, 24)）；</li>
     *     <li>地面：半径 R+2 的空境平面圆盘，一直铺到墙下，不会在地板与墙之间留环形缺口；</li>
     *     <li>墙：R &lt; d ≤ R+2 的整圈空境方块（厚 2 格，斜向也不留缝），高 2R；</li>
     *     <li>天花板：半径 R+2 的空境方块；内部除地板外不放任何东西，玩家自己建。</li>
     * </ul>
     *
     * <p>旧存档（0.9.4 及以前）建的房间没有记录半径，会在第一次进入时自动修补：
     * 只补空气格，不覆盖玩家放置的方块。</p>
     */
    private static void ensurePlatform(final ServerLevel level, final BlockPos origin,
                                       final int requestedRadius, final UUID ownerId) {
        final BlockPos floor = origin.below();
        final int radius = Math.max(8, Math.min(24, requestedRadius));
        final SpiritSpaceData data = SpiritSpaceData.get(level.getServer().overworld());
        if (!level.getBlockState(floor).isAir()) {
            // 已有房间：有半径记录说明已经是新格局，不再改动；否则是旧格局，修补一次
            if (data.roomRadiusOf(ownerId).isPresent()) {
                return;
            }
            final int legacyRadius = inferLegacyRadius(level, origin, radius);
            buildShell(level, origin, legacyRadius, true);
            data.setRoomRadius(ownerId, legacyRadius);
            return;
        }
        buildShell(level, origin, radius, false);
        data.setRoomRadius(ownerId, radius);
        // 清掉旧版本可能残留的灯（以前入口上方放海晶灯）
        level.setBlock(origin.above(3), Blocks.AIR.defaultBlockState(), 2);
    }

    /**
     * 砌出房间外壳。
     *
     * @param onlyAir true = 只把空气格补成空境（修补旧房间），不覆盖玩家放的东西
     */
    private static void buildShell(final ServerLevel level, final BlockPos origin,
                                   final int radius, final boolean onlyAir) {
        final int floorY = origin.getY() - 1;
        final int topY = floorY + radius * 2;
        final int outer = radius + 2;
        final int innerSq = radius * radius;
        final int outerSq = outer * outer;
        final BlockState floorState = ModBlocks.VOID_FLOOR.get().defaultBlockState();
        final BlockState wallState = ModBlocks.VOID_BLOCK.get().defaultBlockState();

        for (int dx = -outer; dx <= outer; dx++) {
            for (int dz = -outer; dz <= outer; dz++) {
                final int distanceSq = dx * dx + dz * dz;
                if (distanceSq > outerSq) {
                    continue;
                }
                final int x = origin.getX() + dx;
                final int z = origin.getZ() + dz;
                // 地面：铺到墙下（d <= R+2），不再和墙之间留环形缺口
                place(level, new BlockPos(x, floorY, z), floorState, onlyAir);
                // 天花板：与墙同宽（d <= R+2）
                place(level, new BlockPos(x, topY, z), wallState, onlyAir);
                if (distanceSq > innerSq) {
                    // 墙：R < d <= R+2 整圈，厚 2 格，斜向不留缝
                    for (int y = floorY + 1; y <= topY; y++) {
                        place(level, new BlockPos(x, y, z), wallState, onlyAir);
                    }
                }
            }
        }
    }

    private static void place(final ServerLevel level, final BlockPos pos,
                              final BlockState state, final boolean onlyAir) {
        if (onlyAir && !level.getBlockState(pos).isAir()) {
            return;
        }
        level.setBlock(pos, state, 2);
    }

    /**
     * 推断旧房间（0.9.5 之前、没有半径记录）的内部半径 R：
     * 先看原点正上方 2R 处的天花板，再看地面空境平面最远的一格，最后退回当前空间半径。
     */
    private static int inferLegacyRadius(final ServerLevel level, final BlockPos origin, final int fallback) {
        final int floorY = origin.getY() - 1;
        final BlockState ceiling = ModBlocks.VOID_BLOCK.get().defaultBlockState();
        for (int y = floorY + 1; y <= floorY + 50; y++) {
            if (level.getBlockState(new BlockPos(origin.getX(), y, origin.getZ())).is(ceiling.getBlock())) {
                final int r = (y - floorY) / 2;
                if ((y - floorY) % 2 == 0 && r >= 8 && r <= 24) {
                    return r;
                }
            }
        }
        final BlockState floorState = ModBlocks.VOID_FLOOR.get().defaultBlockState();
        int best = 0;
        for (int dx = -24; dx <= 24; dx++) {
            for (int dz = -24; dz <= 24; dz++) {
                if (dx * dx + dz * dz <= 24 * 24
                        && level.getBlockState(new BlockPos(origin.getX() + dx, floorY, origin.getZ() + dz))
                        .is(floorState.getBlock())) {
                    best = Math.max(best, dx * dx + dz * dz);
                }
            }
        }
        if (best > 0) {
            final int r = (int) Math.round(Math.sqrt(best));
            if (r >= 8 && r <= 24) {
                return r;
            }
        }
        return fallback;
    }
}
