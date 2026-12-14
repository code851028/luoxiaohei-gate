package net.ltdiamond.hei.network.packet;

import net.ltdiamond.hei.client.ClientLingCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 服务端 → 客户端：同步灵数据，供 HUD 显示。
 *
 * <p>只在数值变化或定期刷新时发送，避免每 tick 发包。</p>
 */
public record SyncLingPacket(float ling, float maxLing, int radius, int radiusCap,
                             float aura, String element, String selectedWork, boolean spaceAffinity) {

    public static void encode(final SyncLingPacket packet, final FriendlyByteBuf buf) {
        buf.writeFloat(packet.ling);
        buf.writeFloat(packet.maxLing);
        buf.writeVarInt(packet.radius);
        buf.writeVarInt(packet.radiusCap);
        buf.writeFloat(packet.aura);
        buf.writeUtf(packet.element, 32);
        buf.writeUtf(packet.selectedWork, 128);
        buf.writeBoolean(packet.spaceAffinity);
    }

    public static SyncLingPacket decode(final FriendlyByteBuf buf) {
        return new SyncLingPacket(
                buf.readFloat(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readFloat(),
                buf.readUtf(32),
                buf.readUtf(128),
                buf.readBoolean()
        );
    }

    public static void handle(final SyncLingPacket packet, final Supplier<NetworkEvent.Context> supplier) {
        final NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientLingCache.apply(packet)));
        context.setPacketHandled(true);
    }
}
