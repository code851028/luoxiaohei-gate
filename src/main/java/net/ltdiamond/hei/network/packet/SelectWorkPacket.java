package net.ltdiamond.hei.network.packet;

import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.ling.LingEvents;
import net.ltdiamond.hei.work.LingWorkRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 客户端 → 服务端：选择当前要施放的灵做功。 */
public record SelectWorkPacket(ResourceLocation workId) {

    public static void encode(final SelectWorkPacket packet, final FriendlyByteBuf buf) {
        buf.writeResourceLocation(packet.workId);
    }

    public static SelectWorkPacket decode(final FriendlyByteBuf buf) {
        return new SelectWorkPacket(buf.readResourceLocation());
    }

    public static void handle(final SelectWorkPacket packet, final Supplier<NetworkEvent.Context> supplier) {
        final NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            final ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            if (LingWorkRegistry.byId(packet.workId).isEmpty()) {
                return;
            }
            final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
            if (ling == null) {
                return;
            }
            ling.setSelectedWork(packet.workId.toString());
            LingEvents.syncTo(player);
        });
        context.setPacketHandled(true);
    }
}
