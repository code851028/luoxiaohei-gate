package net.ltdiamond.hei.client;

import net.ltdiamond.hei.network.packet.PerceptionResultPacket;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

/**
 * 客户端保存的感知高亮数据。
 *
 * <p>只存位置、类别与到期时间；渲染在 {@link PerceptionRender} 里做。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class PerceptionClient {

    /** 一条高亮：位置 + 类别（0 灵植 / 1 灵脉）。 */
    public record Highlight(BlockPos pos, byte category) {
    }

    private static List<Highlight> highlights = List.of();
    private static int tier;
    private static long expireTick;

    private PerceptionClient() {
    }

    public static void apply(final PerceptionResultPacket packet) {
        final List<Highlight> list = new ArrayList<>(packet.positions().size());
        for (int i = 0; i < packet.positions().size(); i++) {
            list.add(new Highlight(packet.positions().get(i), packet.categories()[i]));
        }
        highlights = List.copyOf(list);
        tier = packet.tier();
        expireTick = ClientTicks.now() + packet.durationTicks();
    }

    public static boolean active() {
        return !highlights.isEmpty() && ClientTicks.now() < expireTick;
    }

    public static List<Highlight> highlights() {
        return highlights;
    }

    public static int tier() {
        return tier;
    }

    public static void clear() {
        highlights = List.of();
        expireTick = 0L;
    }
}
