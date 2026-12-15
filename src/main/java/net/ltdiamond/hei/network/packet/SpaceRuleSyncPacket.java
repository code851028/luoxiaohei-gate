package net.ltdiamond.hei.network.packet;

import net.ltdiamond.hei.client.ClientSpaceRule;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 服务端 → 客户端：当前空间的重力强度、方向、半径与是否可编辑。 */
public record SpaceRuleSyncPacket(int strength, int direction, int radius, boolean editable) {

    public static void encode(final SpaceRuleSyncPacket packet, final FriendlyByteBuf buf) {
        buf.writeVarInt(packet.strength);
        buf.writeVarInt(packet.direction);
        buf.writeVarInt(packet.radius);
        buf.writeBoolean(packet.editable);
    }

    public static SpaceRuleSyncPacket decode(final FriendlyByteBuf buf) {
        return new SpaceRuleSyncPacket(
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(final SpaceRuleSyncPacket packet, final Supplier<NetworkEvent.Context> supplier) {
        final NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientSpaceRule.apply(packet)));
        context.setPacketHandled(true);
    }
}
