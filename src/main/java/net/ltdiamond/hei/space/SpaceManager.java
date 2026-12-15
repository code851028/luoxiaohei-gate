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
        ensurePlatform(spaceLevel, origin, roomRadius(player));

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
        ensurePlatform(spaceLevel, origin, roomRadius(owner));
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
     * 第一次进入时把白色空间搭出来；已有地面就跳过。
     *
     * <p>形状（docs/01 5.3）：圆形、白色、空。</p>
     * <ul>
     *     <li>地面：半径为 R 的空境平面圆盘；</li>
     *     <li>墙壁与天花板：纯白色不透明的空境方块，高度 2R（贴合原著「白的、空的」）；</li>
     *     <li>内部除入口地板外不放任何东西，玩家自己建。</li>
     * </ul>
     */
    private static void ensurePlatform(final ServerLevel level, final BlockPos origin, final int requestedRadius) {
        final BlockPos floor = origin.below();
        if (!level.getBlockState(floor).isAir()) {
            return;
        }
        final int radius = Math.max(8, Math.min(24, requestedRadius));
        final int floorY = floor.getY();
        final int topY = floorY + radius * 2;

        final BlockState floorState = ModBlocks.VOID_FLOOR.get().defaultBlockState();
        final BlockState wallState = ModBlocks.VOID_BLOCK.get().defaultBlockState();

        // 地面圆盘
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius) {
                    level.setBlock(floor.offset(dx, 0, dz), floorState, 2);
                }
            }
        }
        // 外墙（圆柱）与天花板
        final int wallRadius = radius + 1;
        for (int y = floorY + 1; y <= topY; y++) {
            for (int dx = -wallRadius - 1; dx <= wallRadius + 1; dx++) {
                for (int dz = -wallRadius - 1; dz <= wallRadius + 1; dz++) {
                    final double distance = Math.sqrt(dx * dx + dz * dz);
                    if (Math.abs(distance - wallRadius) <= 0.5D) {
                        level.setBlock(new BlockPos(origin.getX() + dx, y, origin.getZ() + dz), wallState, 2);
                    }
                }
            }
        }
        for (int dx = -wallRadius; dx <= wallRadius; dx++) {
            for (int dz = -wallRadius; dz <= wallRadius; dz++) {
                if (dx * dx + dz * dz <= wallRadius * wallRadius) {
                    level.setBlock(new BlockPos(origin.getX() + dx, topY, origin.getZ() + dz), wallState, 2);
                }
            }
        }
        // 清掉旧版本可能残留的灯（以前入口上方放海晶灯）
        level.setBlock(origin.above(3), Blocks.AIR.defaultBlockState(), 2);
    }
}
