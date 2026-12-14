package net.ltdiamond.hei.client;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.registry.ModEntities;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端渲染注册。
 *
 * <p>只登记"用什么画"，不参与逻辑；所有内容都在 {@link Dist#CLIENT} 下加载，
 * 服务端不会碰到这些类。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientRenderers {

    private ClientRenderers() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        // 花粉弹画成它自己的物品贴图，全亮度以便在夜里也看得见
        event.registerEntityRenderer(ModEntities.POLLEN_BOMB.get(),
                context -> new ThrownItemRenderer<>(context, 1.0F, true));
        // 金属片：自己的渲染器，立起来自转 + 全亮度，夜间也能看清
        event.registerEntityRenderer(ModEntities.METAL_SHARD.get(), MetalShardRenderer::new);
        // 传送门：空渲染器，表现交给服务端粒子
        event.registerEntityRenderer(ModEntities.PORTAL.get(), PortalRenderer::new);
    }
}
