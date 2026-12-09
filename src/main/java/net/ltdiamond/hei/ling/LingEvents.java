package net.ltdiamond.hei.ling;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.resources.ResourceLocation;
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
