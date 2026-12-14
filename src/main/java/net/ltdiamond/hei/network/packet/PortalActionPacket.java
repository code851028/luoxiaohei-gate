package net.ltdiamond.hei.network.packet;

import net.ltdiamond.hei.space.PortalManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 客户端 → 服务端：传送门操作（issue #2）。
 *
 * <p>客户端只发操作意图，位置、朝向、合法性全部由服务端重新计算。</p>
 */
public record PortalActionPacket(int action, int orientation) {

    /** 预览状态下按 G：脚下生成单向起点。 */
    public static final int ACTION_START_FEET = 1;
    /** 预览状态下按 V：面向的方块表面生成门。 */
    public static final int ACTION_END_FACE = 2;
    /** 预览状态下再按 Z/X/C：在准星处释放一扇门。 */
    public static final int ACTION_RELEASE = 3;
    /** 按 K：关闭自己的传送门。 */
    public static final int ACTION_CLOSE = 4;

    public static void encode(final PortalActionPacket packet, final FriendlyByteBuf buf) {
        buf.writeVarInt(packet.action);
        buf.writeVarInt(packet.orientation);
    }

    public static PortalActionPacket decode(final FriendlyByteBuf buf) {
        return new PortalActionPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(final PortalActionPacket packet, final Supplier<NetworkEvent.Context> supplier) {
        final NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            final ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            switch (packet.action) {
                case ACTION_START_FEET -> PortalManager.startAtFeet(player);
                case ACTION_END_FACE -> PortalManager.endAtFace(player);
                case ACTION_RELEASE -> PortalManager.release(player, packet.orientation);
                case ACTION_CLOSE -> PortalManager.close(player);
                default -> {
                    // 未知动作：忽略，向前兼容
                }
            }
        });
        context.setPacketHandled(true);
    }
}
