package net.ltdiamond.hei.client;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.network.HeiNetwork;
import net.ltdiamond.hei.network.packet.CastWorkPacket;
import net.ltdiamond.hei.network.packet.PerceptionPulsePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端输入处理：把按键变成「意图」发给服务端。
 *
 * <ul>
 *     <li>{@code R}：施放当前选中的做功；</li>
 *     <li>{@code G}：感知脉冲；</li>
 *     <li>{@code V}：打开做功轮盘。</li>
 * </ul>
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
        ClientTicks.tick();
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        while (HeiKeyMappings.CAST_WORK.consumeClick()) {
            castSelected(minecraft);
        }
        while (HeiKeyMappings.PERCEPTION.consumeClick()) {
            HeiNetwork.CHANNEL.sendToServer(new PerceptionPulsePacket());
        }
        while (HeiKeyMappings.OPEN_WHEEL.consumeClick()) {
            if (minecraft.screen == null) {
                minecraft.setScreen(new WorkWheelScreen());
            }
        }
    }

    private static void castSelected(final Minecraft minecraft) {
        final String selected = ClientLingCache.selectedWork();
        if (selected == null || selected.isEmpty()) {
            minecraft.player.displayClientMessage(Component.translatable("hud.hei.no_work"), true);
            return;
        }
        final ResourceLocation id = ResourceLocation.tryParse(selected);
        if (id == null) {
            return;
        }
        HeiNetwork.CHANNEL.sendToServer(new CastWorkPacket(id));
    }
}
