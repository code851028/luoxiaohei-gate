package net.ltdiamond.hei;

import net.ltdiamond.hei.config.HeiGameRules;
import net.ltdiamond.hei.network.HeiNetwork;
import net.ltdiamond.hei.registry.HeiRegistries;
import net.ltdiamond.hei.work.LingWorkRegistry;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 罗小黑战记：众生之门 —— 主入口。
 *
 * <p>主类只做三件事：注册内容、注册配置、初始化完成后的收尾。
 * 具体内容都委托给 {@link HeiRegistries}，避免主类随内容增长而膨胀。</p>
 */
@Mod(HeiMod.MOD_ID)
public final class HeiMod {

    public static final String MOD_ID = "hei";
    public static final Logger LOGGER = LoggerFactory.getLogger("hei");

    public HeiMod() {
        final IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        // 世界规则必须在世界加载前注册
        HeiGameRules.bootstrap();

        // 所有 DeferredRegister 统一挂载
        HeiRegistries.register(modBus);

        // 网络通道
        HeiNetwork.register();

        modBus.addListener(this::commonSetup);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, HeiConfig.SPEC);

        LOGGER.info("[hei] 众生之门 正在加载（side={}）", FMLEnvironment.dist);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            LingWorkRegistry.bake();
        });
        LOGGER.info("[hei] 世界地基已就绪：灵、灵气、灵质空间、灵做功、散灵");
    }
}
