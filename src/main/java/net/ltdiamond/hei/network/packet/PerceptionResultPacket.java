package net.ltdiamond.hei.network.packet;

import net.ltdiamond.hei.client.PerceptionClient;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 服务端 → 客户端：感知脉冲的结果（方块级高亮）。
 *
 * <p>{@code tier}：0 模糊 / 1 清晰 / 2 分辨。模糊档不发本包。
 * {@code categories} 与 {@code positions} 一一对应：0 = 灵植，1 = 灵脉。</p>
 */
public record PerceptionResultPacket(int tier, int durationTicks,
                                     List<BlockPos> positions, byte[] categories) {

    public static void encode(final PerceptionResultPacket packet, final FriendlyByteBuf buf) {
        buf.writeByte(packet.tier);
        buf.writeVarInt(packet.durationTicks);
        buf.writeVarInt(packet.positions.size());
        for (int i = 0; i < packet.positions.size(); i++) {
            buf.writeLong(packet.positions.get(i).asLong());
            buf.writeByte(packet.categories[i]);
        }
    }

    public static PerceptionResultPacket decode(final FriendlyByteBuf buf) {
        final int tier = buf.readByte();
        final int duration = buf.readVarInt();
        final int size = buf.readVarInt();
        final List<BlockPos> positions = new ArrayList<>(size);
        final byte[] categories = new byte[size];
        for (int i = 0; i < size; i++) {
            positions.add(BlockPos.of(buf.readLong()));
            categories[i] = buf.readByte();
        }
        return new PerceptionResultPacket(tier, duration, positions, categories);
    }

    public static void handle(final PerceptionResultPacket packet, final Supplier<NetworkEvent.Context> supplier) {
        final NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> PerceptionClient.apply(packet)));
        context.setPacketHandled(true);
    }
}
