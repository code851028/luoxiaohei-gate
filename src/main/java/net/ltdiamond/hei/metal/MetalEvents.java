package net.ltdiamond.hei.metal;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 金系运行时状态的清理。
 *
 * <p>引导 / 编阵 / 形态 / 追踪目标都是「当下意图」，退出与重生后全部归零，
 * 避免出现「人走了，状态还在」的幽灵操控。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MetalEvents {

    private MetalEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(final TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        final MetalState.State state = MetalState.peek(player);
        if (state == null || !state.autoTarget) {
            return;
        }
        MetalActions.tickAutoTarget(player);
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MetalActions.clearAutoTarget(player);
            MetalState.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onRespawn(final PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MetalActions.clearAutoTarget(player);
            MetalState.remove(player.getUUID());
        }
    }
}
