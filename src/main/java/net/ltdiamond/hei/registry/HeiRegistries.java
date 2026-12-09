package net.ltdiamond.hei.registry;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.work.LingWorkRegistry;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * 注册中心。
 *
 * <p>所有 {@code DeferredRegister} 都从这里统一挂到 mod 事件总线，
 * {@link net.ltdiamond.hei.HeiMod} 只调用一次 {@link #register(IEventBus)}。
 * 新增一类内容（方块、物品、音效、粒子、菜单……）时，建一个 {@code ModXxx} 并在
 * 这里加一行即可，不必再改主类。</p>
 */
public final class HeiRegistries {

    private HeiRegistries() {
    }

    public static void register(final IEventBus modBus) {
        ModItems.ITEMS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModCreativeTabs.TABS.register(modBus);

        // 自定义注册表：先建表，再登记条目（顺序由事件类型保证，与调用先后无关）
        modBus.addListener(LingWorkRegistry::newRegistry);
        LingWorkRegistry.WORKS.register(modBus);

        HeiMod.LOGGER.debug("[hei] 注册中心挂载完成");
    }
}
