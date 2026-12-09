package net.ltdiamond.hei.work;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 做功冷却表（服务端内存，不持久化）。
 *
 * <p>冷却按「玩家 + 做功 id」记录，登出时清理，避免离线玩家堆积。</p>
 */
public final class WorkCooldowns {

    private static final Map<UUID, Map<ResourceLocation, Long>> READY_AT = new HashMap<>();

    private WorkCooldowns() {
    }

    public static boolean isCooling(final ServerPlayer player, final ResourceLocation id) {
        final Map<ResourceLocation, Long> map = READY_AT.get(player.getUUID());
        if (map == null) {
            return false;
        }
        final Long readyAt = map.get(id);
        return readyAt != null && player.level().getGameTime() < readyAt;
    }

    public static int remainingTicks(final ServerPlayer player, final ResourceLocation id) {
        final Map<ResourceLocation, Long> map = READY_AT.get(player.getUUID());
        if (map == null) {
            return 0;
        }
        final Long readyAt = map.get(id);
        if (readyAt == null) {
            return 0;
        }
        return (int) Math.max(0L, readyAt - player.level().getGameTime());
    }

    public static void set(final ServerPlayer player, final ResourceLocation id, final int ticks) {
        READY_AT.computeIfAbsent(player.getUUID(), key -> new HashMap<>())
                .put(id, player.level().getGameTime() + ticks);
    }

    public static void clear(final UUID playerId) {
        READY_AT.remove(playerId);
    }
}
