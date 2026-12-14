package net.ltdiamond.hei.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.ltdiamond.hei.HeiMod;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * 客户端按键。
 *
 * <p>M1 只有两个键：施法与查看感知（感知的客户端表现后续补）。
 * 金系的金属片模式键（V/R/X/F/G/H）在 M2 随实体一起接入。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HeiKeyMappings {

    /** 施放当前选中的灵做功。 */
    public static final KeyMapping CAST_WORK = new KeyMapping(
            "key.hei.cast",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.hei"
    );

    /** 感知脉冲。 */
    public static final KeyMapping PERCEPTION = new KeyMapping(
            "key.hei.perception",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.hei"
    );

    /** 打开做功轮盘。 */
    public static final KeyMapping OPEN_WHEEL = new KeyMapping(
            "key.hei.wheel",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.hei"
    );

    // ---- 传送门（issue #2）：Z/X/C 进入预览并选朝向，同键再按释放 ----
    public static final KeyMapping PORTAL_Z = new KeyMapping(
            "key.hei.portal_z",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            "key.categories.hei"
    );
    public static final KeyMapping PORTAL_X = new KeyMapping(
            "key.hei.portal_x",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_X,
            "key.categories.hei"
    );
    public static final KeyMapping PORTAL_C = new KeyMapping(
            "key.hei.portal_c",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            "key.categories.hei"
    );
    public static final KeyMapping PORTAL_CLOSE = new KeyMapping(
            "key.hei.portal_close",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories.hei"
    );

    private HeiKeyMappings() {
    }

    @SubscribeEvent
    public static void onRegister(final RegisterKeyMappingsEvent event) {
        event.register(CAST_WORK);
        event.register(PERCEPTION);
        event.register(OPEN_WHEEL);
        event.register(PORTAL_Z);
        event.register(PORTAL_X);
        event.register(PORTAL_C);
        event.register(PORTAL_CLOSE);
    }
}
