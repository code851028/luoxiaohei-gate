package net.ltdiamond.hei.network.packet;

import net.ltdiamond.hei.space.SpaceRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 客户端 → 服务端：请求打开空间规则面板（拿当前重力/方向）。 */
public record SpaceRuleRequestPacket() {

    public static void encode(final SpaceRuleRequestPacket packet, final FriendlyByteBuf buf) {
        // 无字段
    }

    public static SpaceRuleRequestPacket decode(final FriendlyByteBuf buf) {
        return new SpaceRuleRequestPacket();
    }

    public static void handle(final SpaceRuleRequestPacket packet, final Supplier<NetworkEvent.Context> supplier) {
        final NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            final ServerPlayer player = context.getSender();
            if (player != null) {
                SpaceRules.request(player);
            }
        });
        context.setPacketHandled(true);
    }
}
