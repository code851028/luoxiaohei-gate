package net.ltdiamond.hei.space;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * 进出灵质空间。
 *
 * <p>空间是**真实维度**里的一格：第一次进入时铺一块白色地板，
 * 之后玩家自己建造。离开时回到进入前的位置。</p>
 */
public final class SpaceManager {

    private static final int PLATFORM_RADIUS = 4;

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
        ensurePlatform(spaceLevel, origin);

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

    /** 第一次进入时铺地板；已有地板就跳过。 */
    private static void ensurePlatform(final ServerLevel level, final BlockPos origin) {
        final BlockPos floor = origin.below();
        if (!level.getBlockState(floor).isAir()) {
            return;
        }
        for (int dx = -PLATFORM_RADIUS; dx <= PLATFORM_RADIUS; dx++) {
            for (int dz = -PLATFORM_RADIUS; dz <= PLATFORM_RADIUS; dz++) {
                level.setBlockAndUpdate(floor.offset(dx, 0, dz), Blocks.WHITE_CONCRETE.defaultBlockState());
                for (int dy = 1; dy <= 3; dy++) {
                    level.setBlockAndUpdate(floor.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        // 入口标记：正中央一盏灯，方便找回原点
        level.setBlockAndUpdate(origin.above(3), Blocks.SEA_LANTERN.defaultBlockState());
    }
}
