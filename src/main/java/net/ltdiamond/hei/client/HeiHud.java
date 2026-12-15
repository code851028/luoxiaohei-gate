package net.ltdiamond.hei.client;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * HUD：灵力条 + 空间半径 + 当前做功。
 *
 * <p>画在快捷栏上方，只读客户端缓存；数据由服务端同步。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HeiHud {

    private static final int BAR_WIDTH = 76;
    private static final int BAR_HEIGHT = 3;
    /** 文字缩放：让 HUD 更紧凑（0.75 倍）。 */
    private static final float TEXT_SCALE = 0.75F;
    private static final int COLOR_BACKDROP = 0x80000000;
    private static final int COLOR_FILL = 0xFF3FA9F5;
    private static final int COLOR_TEXT = 0xFFFFFFFF;

    private HeiHud() {
    }

    @SubscribeEvent
    public static void onRegisterOverlays(final RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("ling", HeiHud::render);
    }

    private static void render(final ForgeGui gui, final GuiGraphics graphics,
                               final float partialTick, final int screenWidth, final int screenHeight) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui || !ClientLingCache.hasData()) {
            return;
        }

        final int x = (screenWidth - BAR_WIDTH) / 2;
        final int y = screenHeight - 46;

        final float max = Math.max(1.0F, ClientLingCache.maxLing());
        final float ratio = Math.min(1.0F, Math.max(0.0F, ClientLingCache.ling() / max));

        graphics.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, COLOR_BACKDROP);
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF1B1B1B);
        graphics.fill(x, y, x + (int) (BAR_WIDTH * ratio), y + BAR_HEIGHT, COLOR_FILL);

        final String work = shortName(ClientLingCache.selectedWork());
        final String text = String.format("灵力 %.0f/%.0f ｜ 半径 %d ｜ 灵气 %.2f ｜ %s",
                ClientLingCache.ling(), max, ClientLingCache.radius(), ClientLingCache.aura(), work);

        // 文字按 0.75 缩放并居中，整体比原来小一圈
        final float textWidth = minecraft.font.width(text) * TEXT_SCALE;
        graphics.pose().pushPose();
        graphics.pose().translate((screenWidth - textWidth) / 2.0F, y - 9.0F, 0.0F);
        graphics.pose().scale(TEXT_SCALE, TEXT_SCALE, 1.0F);
        graphics.drawString(minecraft.font, text, 0, 0, COLOR_TEXT, true);
        graphics.pose().popPose();
    }

    private static String shortName(final String id) {
        if (id == null || id.isEmpty()) {
            return "-";
        }
        final int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
