package net.ltdiamond.hei.space;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * 领域管理器：持有所有活跃领域，并在服务端 tick 时推进它们。
 *
 * <p>领域数量天然很少（同一玩家同时只能有一个，冷却 3 分钟），
 * 因此用简单的列表即可，不需要空间索引。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DomainManager {

    private static final List<DomainInstance> DOMAINS = new ArrayList<>();

    private DomainManager() {
    }

    public static void add(final DomainInstance domain) {
        DOMAINS.add(domain);
    }

    public static boolean hasActiveDomain(final UUID ownerId) {
        for (final DomainInstance domain : DOMAINS) {
            if (domain.ownerId().equals(ownerId)) {
                return true;
            }
        }
        return false;
    }

    public static int activeCount() {
        return DOMAINS.size();
    }

    @SubscribeEvent
    public static void onServerTick(final TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        final MinecraftServer server = event.getServer();
        for (final ServerLevel level : server.getAllLevels()) {
            tickLevel(level);
        }
    }

    private static void tickLevel(final ServerLevel level) {
        final long now = level.getGameTime();
        final Iterator<DomainInstance> iterator = DOMAINS.iterator();
        while (iterator.hasNext()) {
            final DomainInstance domain = iterator.next();
            if (domain.level() != level) {
                continue;
            }
            if (domain.isFinished(now)) {
                iterator.remove();
                continue;
            }
            domain.tick(now);
        }
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        final UUID id = event.getEntity().getUUID();
        DOMAINS.removeIf(domain -> domain.ownerId().equals(id));
    }
}
