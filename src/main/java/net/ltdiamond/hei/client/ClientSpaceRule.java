package net.ltdiamond.hei.client;

import net.ltdiamond.hei.network.packet.SpaceRuleSyncPacket;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 客户端缓存的空间规则（来自 {@link SpaceRuleSyncPacket}）。
 */
@OnlyIn(Dist.CLIENT)
public final class ClientSpaceRule {

    private static int strength;
    private static int direction;
    private static int radius;
    private static boolean editable;
    private static int version;

    private ClientSpaceRule() {
    }

    public static void apply(final SpaceRuleSyncPacket packet) {
        strength = packet.strength();
        direction = packet.direction();
        radius = packet.radius();
        editable = packet.editable();
        version++;
    }

    public static int strength() {
        return strength;
    }

    public static int direction() {
        return direction;
    }

    public static int radius() {
        return radius;
    }

    public static boolean editable() {
        return editable;
    }

    public static int version() {
        return version;
    }
}
