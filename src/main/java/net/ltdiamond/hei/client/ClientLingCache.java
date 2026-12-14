package net.ltdiamond.hei.client;

import net.ltdiamond.hei.network.packet.SyncLingPacket;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 客户端缓存的灵数据。
 *
 * <p>只用于显示；任何玩法判定都以服务端为准。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class ClientLingCache {

    private static boolean dataPresent;
    private static float ling;
    private static float maxLing;
    private static int radius = 4;
    private static int radiusCap = 16;
    private static float aura = 1.0F;
    private static String element = "hei:metal";
    private static String selectedWork = "";
    private static boolean spaceAffinity;

    private ClientLingCache() {
    }

    public static void apply(final SyncLingPacket packet) {
        dataPresent = true;
        ling = packet.ling();
        maxLing = packet.maxLing();
        radius = packet.radius();
        radiusCap = packet.radiusCap();
        aura = packet.aura();
        element = packet.element();
        selectedWork = packet.selectedWork();
        spaceAffinity = packet.spaceAffinity();
    }

    public static boolean hasData() {
        return dataPresent;
    }

    public static float ling() {
        return ling;
    }

    public static float maxLing() {
        return maxLing;
    }

    public static int radius() {
        return radius;
    }

    public static int radiusCap() {
        return radiusCap;
    }

    public static float aura() {
        return aura;
    }

    public static String element() {
        return element;
    }

    public static String selectedWork() {
        return selectedWork;
    }

    public static boolean spaceAffinity() {
        return spaceAffinity;
    }
}
