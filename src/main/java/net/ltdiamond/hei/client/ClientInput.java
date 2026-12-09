package net.ltdiamond.hei.client;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.network.HeiNetwork;
import net.ltdiamond.hei.network.packet.CastWorkPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端输入处理：按下施法键时，把「要做哪个功」发给服务端。
 *
 * <p>客户端不计算目标、不扣灵力、不定伤害——这些全在服务端。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientInput {

    private ClientInput() {
    }

    @SubscribeEvent
    public static void onClientTick(final TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        while (HeiKeyMappings.CAST_WORK.consumeClick()) {
            castSelected();
        }
    }

    private static void castSelected() {
        final String selected = ClientLingCache.selectedWork();
        if (selected == null || selected.isEmpty()) {
            final Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(
                        net.minecraft.network.chat.Component.translatable("hud.hei.no_work"), true);
            }
            return;
        }
        final ResourceLocation id = ResourceLocation.tryParse(selected);
        if (id == null) {
            return;
        }
        HeiNetwork.CHANNEL.sendToServer(new CastWorkPacket(id));
    }
}
