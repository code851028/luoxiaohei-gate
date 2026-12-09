package net.ltdiamond.hei.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.ltdiamond.hei.metal.MetalShardEntity;
import net.ltdiamond.hei.registry.ModItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * 金属片的渲染器。
 *
 * <p>没用 {@code ThrownItemRenderer}：那是「抛出去的物品」，只会平躺着微微浮动；
 * 金属片被操控时应该是<b>立着旋转</b>的。这里自己画：</p>
 *
 * <ul>
 *     <li>绕竖直轴匀速自转，转速随状态变化（悬浮慢、飞行快）；</li>
 *     <li>全亮度渲染，夜里也能看清「片在哪」；</li>
 *     <li>飞行时额外拉长一点，形成速度感。</li>
 * </ul>
 */
public class MetalShardRenderer extends EntityRenderer<MetalShardEntity> {

    /** 悬浮时的自转角速度（度/tick）。 */
    private static final float ORBIT_SPIN = 9.0F;
    /** 飞行时的自转角速度。 */
    private static final float FLY_SPIN = 42.0F;

    private final net.minecraft.client.renderer.entity.ItemRenderer itemRenderer;

    public MetalShardRenderer(final EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = net.minecraft.client.Minecraft.getInstance().getItemRenderer();
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(final MetalShardEntity entity, final float entityYaw, final float partialTick,
                       final PoseStack pose, final MultiBufferSource buffers, final int packedLight) {
        final ItemStack stack = new ItemStack(ModItems.METAL_SHARD.get());
        if (stack.isEmpty()) {
            return;
        }

        final float spin = (entity.tickCount + partialTick)
                * (entity.state() == MetalShardEntity.STATE_FLYING ? FLY_SPIN : ORBIT_SPIN);

        pose.pushPose();
        pose.translate(0.0D, 0.28D, 0.0D);
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        // 稍微倾斜，能看出厚度
        pose.mulPose(Axis.XP.rotationDegrees(18.0F));
        final float scale = entity.state() == MetalShardEntity.STATE_FLYING ? 1.15F : 1.0F;
        pose.scale(scale, scale, scale);

        this.itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND,
                15728880, OverlayTexture.NO_OVERLAY, pose, buffers,
                entity.level(), entity.getId());

        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(final MetalShardEntity entity) {
        return net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS;
    }
}
