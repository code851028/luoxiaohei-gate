package net.ltdiamond.hei.network.packet;

import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.LingWorkExecutor;
import net.ltdiamond.hei.work.LingWorkResult;
import net.ltdiamond.hei.work.LingWorkRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 客户端 → 服务端：请求施展一项灵做功。
 *
 * <p>只携带做功 id；目标、消耗、冷却全部由服务端重新计算，
 * 客户端无法通过伪造坐标或数值作弊。</p>
 */
public record CastWorkPacket(ResourceLocation workId) {

    public static void encode(final CastWorkPacket packet, final FriendlyByteBuf buf) {
        buf.writeResourceLocation(packet.workId);
    }

    public static CastWorkPacket decode(final FriendlyByteBuf buf) {
        return new CastWorkPacket(buf.readResourceLocation());
    }

    public static void handle(final CastWorkPacket packet, final Supplier<NetworkEvent.Context> supplier) {
        final NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            final ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            final LingWork work = LingWorkRegistry.byId(packet.workId).orElse(null);
            if (work == null) {
                return;
            }
            final LingWorkResult result = LingWorkExecutor.execute(work, player);
            if (!result.success() && result.message() != null) {
                player.displayClientMessage(result.message(), true);
            }
        });
        context.setPacketHandled(true);
    }
}
