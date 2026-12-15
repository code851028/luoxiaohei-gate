package net.ltdiamond.hei.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.ltdiamond.hei.network.HeiNetwork;
import net.ltdiamond.hei.network.packet.SelectWorkPacket;
import net.ltdiamond.hei.work.Element;
import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.LingWorkRegistry;
import net.ltdiamond.hei.work.School;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.util.List;

/**
 * 术法轮盘（环形布局）。
 *
 * <p>所有已学做功沿圆环排列，鼠标指向哪个扇区就高亮哪个；点击即选中并关闭。
 * 环心显示当前指向（或当前已选）的做功名称。</p>
 *
 * <p>环的起点在正上方，顺时针排列；扇区与鼠标角度一一对应，不需要记住键位。</p>
 */
public class WorkWheelScreen extends Screen {

    /** 内圈半径。 */
    private static final float INNER = 44.0F;
    /** 外圈半径。 */
    private static final float OUTER = 108.0F;
    /** 每个扇区的细分数（越大越圆）。 */
    private static final int SEGMENTS = 20;

    private static final int COLOR_BASE = 0xCC20242E;
    private static final int COLOR_HOVER = 0xE05A7FD0;
    private static final int COLOR_SELECTED = 0xE0D8B45A;
    private static final int COLOR_LOCKED = 0x66191A1E;
    private static final int COLOR_HOVER_LOCKED = 0x883A3C42;
    private static final int COLOR_LOCKED_TEXT = 0xFF666A72;
    private static final int COLOR_TEXT = 0xFFE8E8F0;
    private static final int COLOR_DIM = 0xFF9AA0B0;

    private int hovered = -1;

    public WorkWheelScreen() {
        super(Component.translatable("screen.hei.wheel"));
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
        this.renderBackground(graphics);
        final float cx = this.width / 2.0F;
        final float cy = this.height / 2.0F;

        final List<ResourceLocation> works = ClientWorkList.works();
        final int count = works.size();

        if (count == 0) {
            graphics.drawCenteredString(this.font,
                    Component.translatable("screen.hei.no_works"),
                    this.width / 2, this.height / 2, COLOR_DIM);
            return;
        }

        this.hovered = hoveredIndex(mouseX, mouseY, cx, cy, count);

        final double step = Math.PI * 2.0D / count;
        for (int index = 0; index < count; index++) {
            final double start = -Math.PI / 2.0D + index * step;
            final double end = start + step;
            final boolean locked = !available(works.get(index));
            int color = locked ? COLOR_LOCKED : COLOR_BASE;
            if (index == this.hovered) {
                color = locked ? COLOR_HOVER_LOCKED : COLOR_HOVER;
            } else if (isSelected(works.get(index))) {
                color = COLOR_SELECTED;
            }
            drawRing(graphics, cx, cy, INNER, OUTER, start, end, color);

            // 扇区标签放在中径上
            final double mid = start + step / 2.0D;
            final float labelRadius = (INNER + OUTER) / 2.0F;
            final float lx = cx + (float) Math.cos(mid) * labelRadius;
            final float ly = cy + (float) Math.sin(mid) * labelRadius;
            final String label = Component.translatable("work.hei." + works.get(index).getPath()).getString();
            final int textWidth = this.font.width(label);
            graphics.drawString(this.font, label,
                    Math.round(lx - textWidth / 2.0F),
                    Math.round(ly - 4.0F),
                    locked ? COLOR_LOCKED_TEXT : (index == this.hovered ? 0xFFFFFFFF : COLOR_TEXT),
                    false);
        }

        // 环心：指向 / 当前的做功名
        graphics.fill((int) cx - 34, (int) cy - 14, (int) cx + 34, (int) cy + 14, 0xCC14161A);
        final Component centerText;
        if (this.hovered >= 0) {
            final Component name = Component.translatable("work.hei." + works.get(this.hovered).getPath());
            centerText = available(works.get(this.hovered))
                    ? name
                    : name.copy().append(Component.translatable("screen.hei.locked"));
        } else if (!ClientLingCache.selectedWork().isEmpty()) {
            final ResourceLocation selected = ResourceLocation.tryParse(ClientLingCache.selectedWork());
            centerText = selected == null
                    ? Component.translatable("screen.hei.no_works")
                    : Component.translatable("work.hei." + selected.getPath());
        } else {
            centerText = Component.translatable("screen.hei.no_works");
        }
        graphics.drawCenteredString(this.font, centerText,
                (int) cx, (int) cy - 4, this.hovered >= 0 ? 0xFFFFFFFF : COLOR_DIM);

        graphics.drawCenteredString(this.font,
                Component.translatable("screen.hei.wheel_hint"),
                this.width / 2, this.height - 28, COLOR_DIM);
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        // 重新算一次，避免鼠标瞬移后点旧扇区
        final List<ResourceLocation> works = ClientWorkList.works();
        if (this.hovered >= 0 && this.hovered < works.size()) {
            if (!available(works.get(this.hovered))) {
                return true;
            }
            HeiNetwork.CHANNEL.sendToServer(new SelectWorkPacket(works.get(this.hovered)));
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private boolean isSelected(final ResourceLocation id) {
        return id.toString().equals(ClientLingCache.selectedWork());
    }

    /** 玩家是否具备施放这项做功的天赋：御灵分支看主属性，空间系看空间亲和。 */
    private static boolean available(final ResourceLocation id) {
        final LingWork work = LingWorkRegistry.byId(id).orElse(null);
        if (work == null) {
            return false;
        }
        if (work.school() == School.KONGJIAN) {
            return ClientLingCache.spaceAffinity();
        }
        if (work.school() == School.YULING) {
            final Element element = work.element();
            if (element == null) {
                return true;
            }
            return element.id().toString().equals(ClientLingCache.element());
        }
        // 其它系的天赋数据尚未同步到客户端：先统一视为未解锁（标灰）
        return false;
    }

    /** 鼠标在哪个扇区；不在环上返回 -1。 */
    private int hoveredIndex(final int mouseX, final int mouseY, final float cx, final float cy, final int count) {
        final double dx = mouseX - cx;
        final double dy = mouseY - cy;
        final double distance = Math.sqrt(dx * dx + dy * dy);
        if (distance < INNER || distance > OUTER) {
            return -1;
        }
        double angle = Math.atan2(dy, dx) + Math.PI / 2.0D;
        while (angle < 0.0D) {
            angle += Math.PI * 2.0D;
        }
        final double step = Math.PI * 2.0D / count;
        return ((int) (angle / step)) % count;
    }

    /** 画一段圆环（三角带）。 */
    private static void drawRing(final GuiGraphics graphics, final float cx, final float cy,
                                 final float inner, final float outer,
                                 final double startAngle, final double endAngle, final int argb) {
        final int red = (argb >> 16) & 0xFF;
        final int green = (argb >> 8) & 0xFF;
        final int blue = argb & 0xFF;
        final int alpha = (argb >> 24) & 0xFF;
        final Matrix4f matrix = graphics.pose().last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        final Tesselator tesselator = Tesselator.getInstance();
        final BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int s = 0; s <= SEGMENTS; s++) {
            final double angle = startAngle + (endAngle - startAngle) * s / SEGMENTS;
            final float cos = (float) Math.cos(angle);
            final float sin = (float) Math.sin(angle);
            buffer.vertex(matrix, cx + cos * inner, cy + sin * inner, 0.0F)
                    .color(red, green, blue, alpha).endVertex();
            buffer.vertex(matrix, cx + cos * outer, cy + sin * outer, 0.0F)
                    .color(red, green, blue, alpha).endVertex();
        }
        tesselator.end();
        RenderSystem.disableBlend();
    }
}
