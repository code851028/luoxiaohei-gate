package net.ltdiamond.hei.network.packet;

import net.ltdiamond.hei.space.SpaceManager;
import net.ltdiamond.hei.space.SpiritSpace;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 客户端 → 服务端：进入 / 离开灵质空间（「进入灵质空间」按键 O）。
 *
 * @param enter true = 进入自己的空间；false = 离开回到进入前的位置
 */
public record SpaceActionPacket(boolean enter) {

    public static void encode(final SpaceActionPacket packet, final FriendlyByteBuf buf) {
        buf.writeBoolean(packet.enter);
    }

    public static SpaceActionPacket decode(final FriendlyByteBuf buf) {
        return new SpaceActionPacket(buf.readBoolean());
    }

    public static void handle(final SpaceActionPacket packet, final Supplier<NetworkEvent.Context> supplier) {
        final NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            final ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            final boolean inSpace = player.level().dimension().equals(SpiritSpace.DIMENSION);
            if (packet.enter) {
                if (!inSpace) {
                    SpaceManager.enter(player);
                }
            } else if (inSpace) {
                SpaceManager.leave(player);
            }
        });
        context.setPacketHandled(true);
    }
}
