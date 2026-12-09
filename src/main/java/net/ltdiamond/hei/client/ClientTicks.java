package net.ltdiamond.hei.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 客户端 tick 计数，用于高亮的到期判断。
 */
@OnlyIn(Dist.CLIENT)
public final class ClientTicks {

    private static long ticks;

    private ClientTicks() {
    }

    public static void tick() {
        ticks++;
    }

    public static long now() {
        return ticks;
    }
}
