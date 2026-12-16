package net.ltdiamond.hei.client;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.network.HeiNetwork;
import net.ltdiamond.hei.metal.MetalControlMode;
import net.ltdiamond.hei.network.packet.MetalModePacket;
import net.ltdiamond.hei.network.packet.SpaceActionPacket;
import net.ltdiamond.hei.network.packet.SpaceRuleRequestPacket;
import net.ltdiamond.hei.space.PortalManager;
import net.ltdiamond.hei.space.SpiritSpace;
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
        // 传送门预览进行中时，G / V 让位给「脚下起点 / 面前方块终点」，
        // 退出预览后恢复「感知 / 轮盘」的原功能。
        while (HeiKeyMappings.PERCEPTION.consumeClick()) {
            if (PortalClient.selecting()) {
                PortalClient.confirmStart();
            } else {
                HeiNetwork.CHANNEL.sendToServer(new PerceptionPulsePacket());
            }
        }
        while (HeiKeyMappings.OPEN_WHEEL.consumeClick()) {
            if (PortalClient.selecting()) {
                PortalClient.confirmEnd();
            } else if (minecraft.screen == null) {
                minecraft.setScreen(new WorkWheelScreen());
            }
        }
        while (HeiKeyMappings.PORTAL_Z.consumeClick()) {
            PortalClient.pressOrientation(PortalManager.PORTAL_Z);
        }
        while (HeiKeyMappings.PORTAL_X.consumeClick()) {
            PortalClient.pressOrientation(PortalManager.PORTAL_X);
        }
        while (HeiKeyMappings.PORTAL_C.consumeClick()) {
            PortalClient.pressOrientation(PortalManager.PORTAL_C);
        }
        while (HeiKeyMappings.PORTAL_CLOSE.consumeClick()) {
            PortalClient.close();
        }
        PortalClient.tick(minecraft);

        // 金系模式键：J 发射、L 召回、H 按住引导、B 编阵、N 变形、U 追踪
        while (HeiKeyMappings.METAL_LAUNCH.consumeClick()) {
            sendMetalMode(MetalControlMode.LAUNCH.ordinal(), true);
        }
        while (HeiKeyMappings.METAL_RECALL.consumeClick()) {
            sendMetalMode(MetalControlMode.RECALL.ordinal(), true);
        }
        while (HeiKeyMappings.METAL_FORMATION.consumeClick()) {
            sendMetalMode(MetalControlMode.FORMATION.ordinal(), true);
        }
        while (HeiKeyMappings.METAL_MORPH.consumeClick()) {
            sendMetalMode(MetalControlMode.MORPH.ordinal(), true);
        }
        while (HeiKeyMappings.METAL_TRACK.consumeClick()) {
            sendMetalMode(MetalControlMode.TRACK.ordinal(), true);
        }
        while (HeiKeyMappings.METAL_AUTO_TARGET.consumeClick()) {
            sendMetalMode(MetalControlMode.AUTO_TARGET.ordinal(), true);
        }
        final boolean guideDown = HeiKeyMappings.METAL_GUIDE.isDown();
        if (guideDown != guideHeld) {
            guideHeld = guideDown;
            sendMetalMode(MetalControlMode.GUIDE.ordinal(), guideDown);
        }

        // 进入 / 离开自己的灵质空间（O 键）
        while (HeiKeyMappings.SPACE_TOGGLE.consumeClick()) {
            final boolean inSpace = minecraft.level != null
                    && minecraft.level.dimension().equals(SpiritSpace.DIMENSION);
            HeiNetwork.CHANNEL.sendToServer(new SpaceActionPacket(!inSpace));
        }

        // 空间规则面板：只在灵质空间里可打开
        while (HeiKeyMappings.SPACE_RULES.consumeClick()) {
            if (minecraft.level != null && minecraft.level.dimension().equals(SpiritSpace.DIMENSION)) {
                HeiNetwork.CHANNEL.sendToServer(new SpaceRuleRequestPacket());
                PortalClient.cancel();
                minecraft.setScreen(new SpaceRuleScreen());
            } else {
                minecraft.player.displayClientMessage(
                        Component.translatable("space.hei.rule.not_in_space"), true);
            }
        }
    }

    private static boolean guideHeld;

    private static void sendMetalMode(final int mode, final boolean active) {
        HeiNetwork.CHANNEL.sendToServer(new MetalModePacket(mode, active));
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
