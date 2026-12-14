package net.ltdiamond.hei.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ltdiamond.hei.space.PortalEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * 传送门实体的渲染器：什么都不画。
 *
 * <p>传送门的视觉完全由服务端发的粒子构成（门面上一圈旋转的紫色灵尘 + 中心末地烛），
 * 这样客户端不需要同步门的状态，也不用新建贴图与模型。这里只提供一个空渲染器，
 * 免得实体因为「没有渲染器」在渲染阶段报错。</p>
 */
public class PortalRenderer extends EntityRenderer<PortalEntity> {

    public PortalRenderer(final EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(final PortalEntity entity, final float entityYaw, final float partialTick,
                       final PoseStack pose, final MultiBufferSource buffers, final int packedLight) {
        // 空实现：表现交给粒子
    }

    @Override
    public ResourceLocation getTextureLocation(final PortalEntity entity) {
        return net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS;
    }
}
