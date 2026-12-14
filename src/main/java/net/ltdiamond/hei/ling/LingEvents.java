package net.ltdiamond.hei.ling;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.network.HeiNetwork;
import net.ltdiamond.hei.network.packet.SyncLingPacket;
import net.ltdiamond.hei.network.packet.WorkListPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 灵数据的挂载与生命周期。
 *
 * <p>规则：灵跟随本体，不随背包。死亡不清空灵数据（世界观：灵是身体的一部分）。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LingEvents {

    private static final ResourceLocation KEY = new ResourceLocation(HeiMod.MOD_ID, "ling");

    private LingEvents() {
    }

    @SubscribeEvent
    public static void onAttachCapabilities(final AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(KEY, new LingCapability.Provider());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(final TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % 20 == 0) {
            syncTo(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(final PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncTo(player);
            HeiNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), WorkListPacket.current());
        }
    }

    /** 把灵数据同步给客户端（HUD 用）。 */
    public static void syncTo(final ServerPlayer player) {
        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        if (ling == null) {
            return;
        }
        // 御灵属性不在 ILing 上：只有御灵灵才有，其它灵同步空串
        final String elementId = ling instanceof YulingLing yuling && yuling.getElement() != null
                ? yuling.getElement().id().toString()
                : "";
        HeiNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SyncLingPacket(
                        ling.getLing(),
                        ling.getMaxLing(),
                        ling.getRadius(),
                        ling.getRadiusCap(),
                        AuraHelper.auraAt(player.serverLevel(), player.blockPosition()),
                        elementId,
                        ling.getSelectedWork(),
                        ling instanceof SpaceLing space && space.hasSpaceAffinity()
                ));
    }

    @SubscribeEvent
    public static void onPlayerClone(final PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        final ILing oldData = event.getOriginal().getCapability(LingCapability.LING).orElse(null);
        final ILing newData = event.getEntity().getCapability(LingCapability.LING).orElse(null);
        if (oldData != null && newData != null) {
            newData.load(oldData.save());
        }
        event.getOriginal().invalidateCaps();
    }
}
