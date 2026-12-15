package net.ltdiamond.hei.network.packet;

import net.ltdiamond.hei.space.SpaceRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 客户端 → 服务端：修改空间规则（强度 / 方向）。 */
public record SpaceRuleSetPacket(int strength, int direction) {

    public static void encode(final SpaceRuleSetPacket packet, final FriendlyByteBuf buf) {
        buf.writeVarInt(packet.strength);
        buf.writeVarInt(packet.direction);
    }

    public static SpaceRuleSetPacket decode(final FriendlyByteBuf buf) {
        return new SpaceRuleSetPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(final SpaceRuleSetPacket packet, final Supplier<NetworkEvent.Context> supplier) {
        final NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            final ServerPlayer player = context.getSender();
            if (player != null) {
                SpaceRules.set(player, packet.strength, packet.direction);
            }
        });
        context.setPacketHandled(true);
    }
}
