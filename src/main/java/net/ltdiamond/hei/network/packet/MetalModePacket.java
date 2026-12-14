package net.ltdiamond.hei.network.packet;

import net.ltdiamond.hei.metal.MetalActions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 客户端 → 服务端：金系模式键（issue：键位学习解锁）。
 *
 * <p>{@code mode} 是 {@code MetalControlMode} 的序号；{@code active} 对自由引导表示
 * 「按住 / 松开」，对其余模式表示「按了一下」。</p>
 */
public record MetalModePacket(int mode, boolean active) {

    public static void encode(final MetalModePacket packet, final FriendlyByteBuf buf) {
        buf.writeVarInt(packet.mode);
        buf.writeBoolean(packet.active);
    }

    public static MetalModePacket decode(final FriendlyByteBuf buf) {
        return new MetalModePacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(final MetalModePacket packet, final Supplier<NetworkEvent.Context> supplier) {
        final NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            final ServerPlayer player = context.getSender();
            if (player != null) {
                MetalActions.handle(player, packet.mode, packet.active);
            }
        });
        context.setPacketHandled(true);
    }
}
