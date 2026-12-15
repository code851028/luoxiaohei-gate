package net.ltdiamond.hei.space;

import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.network.HeiNetwork;
import net.ltdiamond.hei.network.packet.SpaceRuleSyncPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

/**
 * 空间规则面板的服务端逻辑（issue：空境与规则面板）。
 *
 * <p>只有当前所在空间的主人能改：必须站在灵质空间维度里、且所在格子的主人是自己。
 * 解锁门槛（docs/01 5.4）：</p>
 * <ul>
 *     <li>方向（上/四向）：空间半径 ≥ 6；</li>
 *     <li>强度（低/高）：半径 ≥ 10；</li>
 *     <li>零重力：半径 ≥ 16。</li>
 * </ul>
 */
public final class SpaceRules {

    public static final int NEED_DIRECTION_RADIUS = 6;
    public static final int NEED_STRENGTH_RADIUS = 10;
    public static final int NEED_ZERO_RADIUS = 16;

    private SpaceRules() {
    }

    public static void request(final ServerPlayer player) {
        sync(player);
    }

    /** 当前所在空间的主人；不在灵质空间里返回 null。 */
    private static UUID currentOwner(final ServerPlayer player) {
        if (!player.level().dimension().equals(SpiritSpace.DIMENSION)) {
            return null;
        }
        final int slot = SpiritSpace.slotAt(player.blockPosition());
        if (slot < 0) {
            return null;
        }
        return SpiritSpaceData.get(player.server.overworld()).ownerOfSlot(slot).orElse(null);
    }

    public static boolean inOwnSpace(final ServerPlayer player) {
        final UUID owner = currentOwner(player);
        return owner != null && owner.equals(player.getUUID());
    }

    /** 客户端点了某个强度 / 方向。 */
    public static void set(final ServerPlayer player, final int strengthIndex, final int directionIndex) {
        final UUID owner = currentOwner(player);
        if (owner == null || !owner.equals(player.getUUID())) {
            player.displayClientMessage(Component.translatable("space.hei.rule.not_owner"), true);
            sync(player);
            return;
        }

        final SpaceGravity[] gravities = SpaceGravity.values();
        final SpaceGravityDirection[] directions = SpaceGravityDirection.values();
        final SpaceGravity gravity = gravities[Math.floorMod(strengthIndex, gravities.length)];
        final SpaceGravityDirection direction = directions[Math.floorMod(directionIndex, directions.length)];

        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        final int radius = ling == null ? 0 : ling.getRadius();

        if (direction != SpaceGravityDirection.DOWN && radius < NEED_DIRECTION_RADIUS) {
            player.displayClientMessage(
                    Component.translatable("space.hei.rule.locked_direction", NEED_DIRECTION_RADIUS), true);
            sync(player);
            return;
        }
        if ((gravity == SpaceGravity.LOW || gravity == SpaceGravity.HIGH) && radius < NEED_STRENGTH_RADIUS) {
            player.displayClientMessage(
                    Component.translatable("space.hei.rule.locked_strength", NEED_STRENGTH_RADIUS), true);
            sync(player);
            return;
        }
        if (gravity == SpaceGravity.ZERO && radius < NEED_ZERO_RADIUS) {
            player.displayClientMessage(
                    Component.translatable("space.hei.rule.locked_zero", NEED_ZERO_RADIUS), true);
            sync(player);
            return;
        }

        final SpiritSpaceData data = SpiritSpaceData.get(player.server.overworld());
        data.setGravity(player.getUUID(), gravity);
        data.setDirection(player.getUUID(), direction);
        player.displayClientMessage(Component.translatable("space.hei.rule.applied"), true);
        sync(player);
    }

    /** 把当前空间（或自己的空间）的规则发给客户端。 */
    public static void sync(final ServerPlayer player) {
        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        final int radius = ling == null ? 0 : ling.getRadius();
        final UUID owner = currentOwner(player);
        final boolean editable = owner != null && owner.equals(player.getUUID());
        final UUID source = owner == null ? player.getUUID() : owner;
        final SpiritSpaceData data = SpiritSpaceData.get(player.server.overworld());

        HeiNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SpaceRuleSyncPacket(
                        data.gravityOf(source).ordinal(),
                        data.directionOf(source).ordinal(),
                        radius,
                        editable
                ));
    }
}
