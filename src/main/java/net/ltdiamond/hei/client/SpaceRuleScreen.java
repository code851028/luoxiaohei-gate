package net.ltdiamond.hei.client;

import net.ltdiamond.hei.network.HeiNetwork;
import net.ltdiamond.hei.network.packet.SpaceRuleSetPacket;
import net.ltdiamond.hei.space.SpaceGravity;
import net.ltdiamond.hei.space.SpaceGravityDirection;
import net.ltdiamond.hei.space.SpaceRules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * 灵质空间规则面板（重力强度 / 方向）。
 *
 * <p>打开时向服务端要一次当前规则；服务端回包后重建按钮。
 * 按钮是否可点由本地缓存的空间半径与「是否主人」决定；服务端仍会再校验一次。</p>
 */
public class SpaceRuleScreen extends Screen {

    private static final int BUTTON_HEIGHT = 20;
    private static final int GAP = 6;

    private int seenVersion = -1;
    private int strength;
    private int direction;
    private int radius;
    private boolean editable;

    public SpaceRuleScreen() {
        super(Component.translatable("screen.hei.space_rules"));
    }

    @Override
    protected void init() {
        this.seenVersion = ClientSpaceRule.version();
        this.strength = ClientSpaceRule.strength();
        this.direction = ClientSpaceRule.direction();
        this.radius = ClientSpaceRule.radius();
        this.editable = ClientSpaceRule.editable();

        final int centerY = this.height / 2;
        final SpaceGravity[] gravities = SpaceGravity.values();
        final SpaceGravityDirection[] directions = SpaceGravityDirection.values();

        // ---- 重力强度一行 ----
        final int strengthWidth = 62;
        final int strengthTotal = gravities.length * strengthWidth + (gravities.length - 1) * GAP;
        final int strengthX = this.width / 2 - strengthTotal / 2;
        final int strengthY = centerY - 22;
        for (int index = 0; index < gravities.length; index++) {
            final SpaceGravity gravity = gravities[index];
            final int value = index;
            final Component label = Component.literal(index == this.strength ? "▶ " : "  ")
                    .append(Component.translatable(gravity.key()));
            final Button button = Button.builder(label, b -> this.send(value, this.direction))
                    .bounds(strengthX + index * (strengthWidth + GAP), strengthY, strengthWidth, BUTTON_HEIGHT)
                    .build();
            button.active = this.editable && this.strengthUnlocked(gravity);
            this.addRenderableWidget(button);
        }

        // ---- 重力方向一行 ----
        final int directionWidth = 52;
        final int directionTotal = directions.length * directionWidth + (directions.length - 1) * GAP;
        final int directionX = this.width / 2 - directionTotal / 2;
        final int directionY = centerY + 14;
        for (int index = 0; index < directions.length; index++) {
            final SpaceGravityDirection dir = directions[index];
            final int value = index;
            final Component label = Component.literal(index == this.direction ? "▶ " : "  ")
                    .append(Component.translatable(dir.key()));
            final Button button = Button.builder(label,
                            b -> this.send(this.strength, value))
                    .bounds(directionX + index * (directionWidth + GAP), directionY, directionWidth, BUTTON_HEIGHT)
                    .build();
            button.active = this.editable && this.directionUnlocked(dir);
            this.addRenderableWidget(button);
        }

        // 关闭
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> this.onClose())
                .bounds(this.width / 2 - 40, centerY + 40, 80, BUTTON_HEIGHT)
                .build());
    }

    @Override
    public void tick() {
        if (ClientSpaceRule.version() != this.seenVersion) {
            this.rebuild();
        }
    }

    private void rebuild() {
        this.clearWidgets();
        this.init();
    }

    private void send(final int strengthIndex, final int directionIndex) {
        HeiNetwork.CHANNEL.sendToServer(new SpaceRuleSetPacket(strengthIndex, directionIndex));
    }

    private boolean strengthUnlocked(final SpaceGravity gravity) {
        if (gravity == SpaceGravity.LOW || gravity == SpaceGravity.HIGH) {
            return this.radius >= SpaceRules.NEED_STRENGTH_RADIUS;
        }
        if (gravity == SpaceGravity.ZERO) {
            return this.radius >= SpaceRules.NEED_ZERO_RADIUS;
        }
        return true;
    }

    private boolean directionUnlocked(final SpaceGravityDirection dir) {
        if (dir == SpaceGravityDirection.DOWN) {
            return true;
        }
        return this.radius >= SpaceRules.NEED_DIRECTION_RADIUS;
    }


    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
        this.renderBackground(graphics);
        final int centerX = this.width / 2;
        final int centerY = this.height / 2;

        graphics.drawCenteredString(this.font, this.title, centerX, centerY - 78, 0xFFFFFF);

        final SpaceGravity gravity = SpaceGravity.values()
                [Math.floorMod(this.strength, SpaceGravity.values().length)];
        final SpaceGravityDirection dir = SpaceGravityDirection.values()
                [Math.floorMod(this.direction, SpaceGravityDirection.values().length)];

        graphics.drawCenteredString(this.font,
                Component.translatable("screen.hei.space_rules.info",
                        this.radius,
                        Component.translatable(gravity.key()),
                        Component.translatable(dir.key())),
                centerX, centerY - 56, 0xBBCCEE);

        if (!this.editable) {
            graphics.drawCenteredString(this.font,
                    Component.translatable("screen.hei.space_rules.readonly"),
                    centerX, centerY - 44, 0xFFAA66);
        }

        // 两行之间的标签
        graphics.drawCenteredString(this.font,
                Component.translatable("screen.hei.space_rules.strength"),
                centerX, centerY - 38, 0xAAAAAA);
        graphics.drawCenteredString(this.font,
                Component.translatable("screen.hei.space_rules.direction"),
                centerX, centerY - 2, 0xAAAAAA);

        graphics.drawCenteredString(this.font,
                Component.translatable("screen.hei.space_rules.locked",
                        SpaceRules.NEED_DIRECTION_RADIUS,
                        SpaceRules.NEED_STRENGTH_RADIUS,
                        SpaceRules.NEED_ZERO_RADIUS),
                centerX, centerY + 72, 0x8899AA);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
