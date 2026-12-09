package net.ltdiamond.hei.client;

import net.ltdiamond.hei.network.HeiNetwork;
import net.ltdiamond.hei.network.packet.SelectWorkPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * 做功轮盘。
 *
 * <p>M1 用列表式布局（两列按钮），先保证能用；
 * M2 再换成环形轮盘（鼠标角度选择）。</p>
 */
public class WorkWheelScreen extends Screen {

    private static final int BUTTON_WIDTH = 104;
    private static final int BUTTON_HEIGHT = 20;
    private static final int GAP = 6;

    public WorkWheelScreen() {
        super(Component.translatable("screen.hei.wheel"));
    }

    @Override
    protected void init() {
        final var works = ClientWorkList.works();
        final int columns = 2;
        final int rows = Math.max(1, (works.size() + columns - 1) / columns);
        final int startX = this.width / 2 - (columns * BUTTON_WIDTH + (columns - 1) * GAP) / 2;
        final int startY = this.height / 2 - (rows * (BUTTON_HEIGHT + GAP)) / 2;

        for (int i = 0; i < works.size(); i++) {
            final ResourceLocation id = works.get(i);
            final int column = i % columns;
            final int row = i / columns;
            final int x = startX + column * (BUTTON_WIDTH + GAP);
            final int y = startY + row * (BUTTON_HEIGHT + GAP);
            this.addRenderableWidget(Button.builder(
                            Component.literal(id.getPath()),
                            button -> {
                                HeiNetwork.CHANNEL.sendToServer(new SelectWorkPacket(id));
                                this.onClose();
                            })
                    .bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT)
                    .build());
        }
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 70, 0xFFFFFF);
        graphics.drawCenteredString(this.font,
                Component.translatable("screen.hei.current", ClientLingCache.selectedWork()),
                this.width / 2, this.height / 2 + 80, 0xAAAAAA);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
