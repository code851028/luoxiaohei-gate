package net.ltdiamond.hei.network.packet;

import net.ltdiamond.hei.client.ClientWorkList;
import net.ltdiamond.hei.work.LingWorkRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 服务端 → 客户端：当前可用的灵做功列表。
 *
 * <p>登录时发一次，轮盘 UI 用它渲染可选项；后续做功增删可再发。</p>
 */
public record WorkListPacket(List<ResourceLocation> works) {

    public static WorkListPacket current() {
        final List<ResourceLocation> ids = new ArrayList<>();
        for (final var work : LingWorkRegistry.all()) {
            final ResourceLocation id = LingWorkRegistry.idOf(work);
            if (id != null) {
                ids.add(id);
            }
        }
        return new WorkListPacket(ids);
    }

    public static void encode(final WorkListPacket packet, final FriendlyByteBuf buf) {
        buf.writeVarInt(packet.works.size());
        for (final ResourceLocation id : packet.works) {
            buf.writeResourceLocation(id);
        }
    }

    public static WorkListPacket decode(final FriendlyByteBuf buf) {
        final int size = buf.readVarInt();
        final List<ResourceLocation> ids = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            ids.add(buf.readResourceLocation());
        }
        return new WorkListPacket(ids);
    }

    public static void handle(final WorkListPacket packet, final Supplier<NetworkEvent.Context> supplier) {
        final NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientWorkList.apply(packet.works)));
        context.setPacketHandled(true);
    }
}
