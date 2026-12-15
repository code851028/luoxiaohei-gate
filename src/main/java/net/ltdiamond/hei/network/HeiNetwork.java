package net.ltdiamond.hei.network;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.network.packet.CastWorkPacket;
import net.ltdiamond.hei.network.packet.PerceptionPulsePacket;
import net.ltdiamond.hei.network.packet.MetalModePacket;
import net.ltdiamond.hei.network.packet.PerceptionResultPacket;
import net.ltdiamond.hei.network.packet.PortalActionPacket;
import net.ltdiamond.hei.network.packet.SelectWorkPacket;
import net.ltdiamond.hei.network.packet.SpaceActionPacket;
import net.ltdiamond.hei.network.packet.SpaceRuleRequestPacket;
import net.ltdiamond.hei.network.packet.SpaceRuleSetPacket;
import net.ltdiamond.hei.network.packet.SpaceRuleSyncPacket;
import net.ltdiamond.hei.network.packet.SyncLingPacket;
import net.ltdiamond.hei.network.packet.WorkListPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * 网络通道。
 *
 * <p>约定：</p>
 * <ul>
 *     <li>频道 {@code hei:main}，协议版本随破坏性变更递增；</li>
 *     <li>客户端只发<b>意图</b>（做哪个功、感知脉冲、选哪项），坐标与伤害一律由服务端计算；</li>
 *     <li>新增包：在 {@link #register()} 里追加一行，id 保持递增。</li>
 * </ul>
 */
public final class HeiNetwork {

    /**
     * 协议版本：改动包结构时 +1。
     * v2 起 SyncLing 带灵气浓度；v3 起带空间亲和并新增 PortalActionPacket；v4 起新增 MetalModePacket；v5 起新增空间规则面板三个包；v6 起新增 SpaceActionPacket（进出空间按键）。
     */
    public static final String PROTOCOL = "6";

    /**
     * 是否允许没有本模组的客户端（vanilla / 缺少通道的 Forge 客户端）连入。
     *
     * <p>仅用于自动化测试（例如用无头客户端驱动服务端逻辑）：
     * 启动服务端时加 {@code -Dhei.acceptVanillaClients=true} 才会生效。
     * 默认关闭，因为缺少本模组的客户端缺少方块/物品注册，进来只会看到错乱的方块。</p>
     */
    private static final boolean ACCEPT_VANILLA = Boolean.getBoolean("hei.acceptVanillaClients");

    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HeiMod.MOD_ID, "main"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(ACCEPT_VANILLA
                    ? NetworkRegistry.acceptMissingOr(PROTOCOL::equals)
                    : PROTOCOL::equals)
            .serverAcceptedVersions(ACCEPT_VANILLA
                    ? NetworkRegistry.acceptMissingOr(PROTOCOL::equals)
                    : PROTOCOL::equals)
            .simpleChannel();

    private HeiNetwork() {
    }

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, CastWorkPacket.class,
                CastWorkPacket::encode, CastWorkPacket::decode, CastWorkPacket::handle);
        CHANNEL.registerMessage(id++, SyncLingPacket.class,
                SyncLingPacket::encode, SyncLingPacket::decode, SyncLingPacket::handle);
        CHANNEL.registerMessage(id++, SelectWorkPacket.class,
                SelectWorkPacket::encode, SelectWorkPacket::decode, SelectWorkPacket::handle);
        CHANNEL.registerMessage(id++, WorkListPacket.class,
                WorkListPacket::encode, WorkListPacket::decode, WorkListPacket::handle);
        CHANNEL.registerMessage(id++, PerceptionPulsePacket.class,
                PerceptionPulsePacket::encode, PerceptionPulsePacket::decode, PerceptionPulsePacket::handle);
        CHANNEL.registerMessage(id++, PerceptionResultPacket.class,
                PerceptionResultPacket::encode, PerceptionResultPacket::decode, PerceptionResultPacket::handle);
        CHANNEL.registerMessage(id++, PortalActionPacket.class,
                PortalActionPacket::encode, PortalActionPacket::decode, PortalActionPacket::handle);
        CHANNEL.registerMessage(id++, MetalModePacket.class,
                MetalModePacket::encode, MetalModePacket::decode, MetalModePacket::handle);
        CHANNEL.registerMessage(id++, SpaceRuleRequestPacket.class,
                SpaceRuleRequestPacket::encode, SpaceRuleRequestPacket::decode, SpaceRuleRequestPacket::handle);
        CHANNEL.registerMessage(id++, SpaceRuleSetPacket.class,
                SpaceRuleSetPacket::encode, SpaceRuleSetPacket::decode, SpaceRuleSetPacket::handle);
        CHANNEL.registerMessage(id++, SpaceRuleSyncPacket.class,
                SpaceRuleSyncPacket::encode, SpaceRuleSyncPacket::decode, SpaceRuleSyncPacket::handle);
        CHANNEL.registerMessage(id++, SpaceActionPacket.class,
                SpaceActionPacket::encode, SpaceActionPacket::decode, SpaceActionPacket::handle);
        HeiMod.LOGGER.debug("[hei] 网络通道已注册（协议 {}，{} 个包）", PROTOCOL, id);
    }
}
