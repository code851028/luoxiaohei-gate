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
 * 传送门预览高亮（issue #2）。
 *
 * <p>只画给自己：绿色 = 可放，红色 = 放不下。别人看不到这块轮廓，也看不到预览本身。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PortalGhostRender {

    private static final float[] OK_COLOR = {0.35F, 1.00F, 0.50F};
    private static final float[] BAD_COLOR = {1.00F, 0.25F, 0.25F};
    /** 预览半径，与 PortalClient 的本地判定一致。 */
    private static final double RADIUS = 1.2D;

    private PortalGhostRender() {
    }

    @SubscribeEvent
    public static void onRenderLevel(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        if (!PortalClient.selecting()) {
            return;
        }
        final Vec3 pos = PortalClient.ghostPos();
        if (pos == null) {
            return;
        }

        final Vec3 normal = PortalClient.ghostNormal();
        final float[] color = PortalClient.ghostValid() ? OK_COLOR : BAD_COLOR;

        // 用一个压扁的线框盒子近似门面：按法向量主轴压扁，其余方向取半径
        double tx = RADIUS;
        double ty = RADIUS;
        double tz = RADIUS;
        if (Math.abs(normal.x) > 0.7D) {
            tx = 0.06D;
        } else if (Math.abs(normal.y) > 0.7D) {
            ty = 0.06D;
        } else if (Math.abs(normal.z) > 0.7D) {
            tz = 0.06D;
        }
        final AABB box = new AABB(pos.x - tx, pos.y - ty, pos.z - tz, pos.x + tx, pos.y + ty, pos.z + tz).inflate(0.01D);

        final Minecraft minecraft = Minecraft.getInstance();
        final PoseStack pose = event.getPoseStack();
        final Vec3 camera = event.getCamera().getPosition();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);

        final MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        final VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        LevelRenderer.renderLineBox(pose, lines, box, color[0], color[1], color[2], 0.95F);
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }
}
