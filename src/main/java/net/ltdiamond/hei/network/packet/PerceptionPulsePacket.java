package net.ltdiamond.hei.network.packet;

import net.ltdiamond.hei.ling.PerceptionService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 客户端 → 服务端：切换感知展开/收起（按 G）。 */
public record PerceptionPulsePacket() {

    public static void encode(final PerceptionPulsePacket packet, final FriendlyByteBuf buf) {
        // 无字段
    }

    public static PerceptionPulsePacket decode(final FriendlyByteBuf buf) {
        return new PerceptionPulsePacket();
    }

    public static void handle(final PerceptionPulsePacket packet, final Supplier<NetworkEvent.Context> supplier) {
        final NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            final ServerPlayer player = context.getSender();
            if (player != null) {
                PerceptionService.toggle(player);
            }
        });
        context.setPacketHandled(true);
    }
}
