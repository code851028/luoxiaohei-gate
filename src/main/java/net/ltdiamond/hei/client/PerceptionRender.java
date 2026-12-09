package net.ltdiamond.hei.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ltdiamond.hei.HeiMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 感知的方块级高亮渲染。
 *
 * <p>用线框盒子标出灵植与灵脉；精度越高颜色越分明：</p>
 * <ul>
 *     <li>清晰：统一青色；</li>
 *     <li>分辨：灵植绿、灵脉金。</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PerceptionRender {

    private static final float[] CLEAR_COLOR = {0.40F, 0.80F, 1.00F};
    private static final float[] PLANT_COLOR = {0.40F, 1.00F, 0.60F};
    private static final float[] VEIN_COLOR = {1.00F, 0.82F, 0.29F};

    private PerceptionRender() {
    }

    @SubscribeEvent
    public static void onRenderLevel(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        if (!PerceptionClient.active()) {
            return;
        }

        final Minecraft minecraft = Minecraft.getInstance();
        final PoseStack pose = event.getPoseStack();
        final Vec3 camera = event.getCamera().getPosition();

        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);

        final MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        final VertexConsumer lines = buffers.getBuffer(RenderType.lines());

        for (final PerceptionClient.Highlight highlight : PerceptionClient.highlights()) {
            final AABB box = new AABB(highlight.pos()).inflate(0.01D);
            final float[] color = colorOf(highlight.category(), PerceptionClient.tier());
            LevelRenderer.renderLineBox(pose, lines, box, color[0], color[1], color[2], 0.9F);
        }

        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }

    private static float[] colorOf(final byte category, final int tier) {
        if (tier < 2) {
            return CLEAR_COLOR;
        }
        return category == 1 ? VEIN_COLOR : PLANT_COLOR;
    }
}
