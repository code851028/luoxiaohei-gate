package net.ltdiamond.hei.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.metal.MetalShardEntity;
import net.ltdiamond.hei.metal.MetalState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 金属片的渲染器。
 *
 * <p>金属片是**长方形薄片**（剑：长条刃、镖：窄长条、盘：宽短矩形），不再是「一个转着的物品图标」：</p>
 * <ul>
 *     <li>自己用四边面 + 端面拼一个薄长方体，三视图都是矩形；</li>
 *     <li>长轴总是朝向飞行方向（姿态由实体 yaw/pitch 决定），静止悬浮时姿态固定；</li>
 *     <li><b>只有移动时才绕长轴滚转</b>：滚转角按「每 tick 位移 × 角度/格」累加，停下就停转；</li>
 *     <li>全亮度渲染，夜里也能看清「片在哪」。</li>
 * </ul>
 */
public class MetalShardRenderer extends EntityRenderer<MetalShardEntity> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HeiMod.MOD_ID, "textures/entity/metal_shard.png");

    /** 每移动 1 格累计的滚转角度（度）。飞行 1.4 格/tick 时约 77°/tick。 */
    private static final float ROLL_PER_BLOCK = 55.0F;
    /** 低于这个位移认为「没在动」，滚转角冻结（静止时无旋转效果）。 */
    private static final float SPIN_THRESHOLD = 0.06F;

    private static final Map<MetalShardEntity, Spin> SPINS = new WeakHashMap<>();

    public MetalShardRenderer(final EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(final MetalShardEntity entity, final float entityYaw, final float partialTick,
                       final PoseStack pose, final MultiBufferSource buffers, final int packedLight) {
        final int morph = entity.morph();
        final float length = lengthOf(morph);
        final float height = heightOf(morph);
        final float thickness = thicknessOf(morph);

        pose.pushPose();
        // 长轴 +Z 朝向实体所指方向（实体 yaw/pitch 由服务端按飞行方向设置）
        pose.mulPose(Axis.YP.rotationDegrees(-entityYaw));
        pose.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
        // 只在移动时滚转；静止时 roll 不变，等于没有旋转
        pose.mulPose(Axis.ZP.rotationDegrees(rollDegrees(entity)));

        final VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        renderPlate(consumer, pose.last().pose(), pose.last().normal(), thickness, height, length);

        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    /** 形态尺寸（格）：长（Z）/ 高（Y）/ 厚（X）。 */
    private static float lengthOf(final int morph) {
        if (morph == MetalState.MORPH_DART) {
            return 0.40F;
        }
        if (morph == MetalState.MORPH_DISK) {
            return 0.46F;
        }
        return 0.72F;
    }

    private static float heightOf(final int morph) {
        if (morph == MetalState.MORPH_DART) {
            return 0.15F;
        }
        if (morph == MetalState.MORPH_DISK) {
            return 0.34F;
        }
        return 0.24F;
    }

    private static float thicknessOf(final int morph) {
        return morph == MetalState.MORPH_DART ? 0.04F : 0.055F;
    }

    /**
     * 画一个薄长方体。大面（±X）贴满整张金属纹理；四周窄面取纹理边缘的暗色。
     * 使用 noCull 渲染类型，正反两面都能看见。
     */
    private static void renderPlate(final VertexConsumer vc, final Matrix4f matrix, final Matrix3f normal,
                                    final float thickness, final float height, final float length) {
        final float x = thickness * 0.5F;
        final float y = height * 0.5F;
        final float z = length * 0.5F;
        final float edgeU = 0.02F;
        final float edgeV = 0.5F;

        // +X 大面（u 沿长度 Z，v 沿高度 Y）
        quad(vc, matrix, normal, 1.0F, 0.0F, 0.0F,
                x, -y, -z, 0.0F, 1.0F,
                x, -y, z, 1.0F, 1.0F,
                x, y, z, 1.0F, 0.0F,
                x, y, -z, 0.0F, 0.0F);
        // -X 大面（镜像）
        quad(vc, matrix, normal, -1.0F, 0.0F, 0.0F,
                -x, -y, z, 0.0F, 1.0F,
                -x, -y, -z, 1.0F, 1.0F,
                -x, y, -z, 1.0F, 0.0F,
                -x, y, z, 0.0F, 0.0F);
        // ±Y 窄面（厚度 × 长度），取纹理边缘暗色
        quad(vc, matrix, normal, 0.0F, 1.0F, 0.0F,
                x, y, -z, edgeU, edgeV,
                x, y, z, edgeU, edgeV,
                -x, y, z, edgeU, edgeV,
                -x, y, -z, edgeU, edgeV);
        quad(vc, matrix, normal, 0.0F, -1.0F, 0.0F,
                -x, -y, -z, edgeU, edgeV,
                -x, -y, z, edgeU, edgeV,
                x, -y, z, edgeU, edgeV,
                x, -y, -z, edgeU, edgeV);
        // ±Z 端面（厚度 × 高度），取纹理暗色
        quad(vc, matrix, normal, 0.0F, 0.0F, 1.0F,
                -x, -y, z, edgeU, edgeV,
                x, -y, z, edgeU, edgeV,
                x, y, z, edgeU, edgeV,
                -x, y, z, edgeU, edgeV);
        quad(vc, matrix, normal, 0.0F, 0.0F, -1.0F,
                x, -y, -z, edgeU, edgeV,
                -x, -y, -z, edgeU, edgeV,
                -x, y, -z, edgeU, edgeV,
                x, y, -z, edgeU, edgeV);
    }

    private static void quad(final VertexConsumer vc, final Matrix4f matrix, final Matrix3f normal,
                             final float nx, final float ny, final float nz,
                             final float x1, final float y1, final float z1, final float u1, final float v1,
                             final float x2, final float y2, final float z2, final float u2, final float v2,
                             final float x3, final float y3, final float z3, final float u3, final float v3,
                             final float x4, final float y4, final float z4, final float u4, final float v4) {
        vertex(vc, matrix, normal, nx, ny, nz, x1, y1, z1, u1, v1);
        vertex(vc, matrix, normal, nx, ny, nz, x2, y2, z2, u2, v2);
        vertex(vc, matrix, normal, nx, ny, nz, x3, y3, z3, u3, v3);
        vertex(vc, matrix, normal, nx, ny, nz, x4, y4, z4, u4, v4);
    }

    private static void vertex(final VertexConsumer vc, final Matrix4f matrix, final Matrix3f normal,
                               final float nx, final float ny, final float nz,
                               final float x, final float y, final float z, final float u, final float v) {
        vc.vertex(matrix, x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(15728880)
                .normal(normal, nx, ny, nz)
                .endVertex();
    }

    /**
     * 绕长轴滚转：只在移动时累加，静止后保持当前滚转角（不再旋转）。
     * 位置每 tick 由服务端同步一次，所以用「这一 tick 走过的距离」近似速度。
     */
    private static float rollDegrees(final MetalShardEntity entity) {
        final Spin spin = SPINS.computeIfAbsent(entity, ignored -> new Spin());
        if (spin.tick != entity.tickCount) {
            final Vec3 pos = entity.position();
            if (spin.lastPos != null) {
                spin.speed = (float) pos.distanceTo(spin.lastPos);
            }
            spin.lastPos = pos;
            spin.tick = entity.tickCount;
            if (spin.speed > SPIN_THRESHOLD) {
                spin.roll = (spin.roll + spin.speed * ROLL_PER_BLOCK) % 360.0F;
            }
        }
        return spin.roll;
    }

    private static final class Spin {
        private int tick = -1;
        private Vec3 lastPos;
        private float roll;
        private float speed;
    }

    @Override
    public ResourceLocation getTextureLocation(final MetalShardEntity entity) {
        return TEXTURE;
    }
}
