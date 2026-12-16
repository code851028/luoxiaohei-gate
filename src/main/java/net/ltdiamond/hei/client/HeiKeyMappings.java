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

    // ---- 金系模式键（学习解锁：熟练度不足时服务端只回「尚未领悟」） ----
    public static final KeyMapping METAL_LAUNCH = new KeyMapping(
            "key.hei.metal_launch", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.hei");
    public static final KeyMapping METAL_RECALL = new KeyMapping(
            "key.hei.metal_recall", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_L, "key.categories.hei");
    public static final KeyMapping METAL_GUIDE = new KeyMapping(
            "key.hei.metal_guide", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.hei");
    public static final KeyMapping METAL_FORMATION = new KeyMapping(
            "key.hei.metal_formation", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.hei");
    public static final KeyMapping METAL_MORPH = new KeyMapping(
            "key.hei.metal_morph", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.categories.hei");
    public static final KeyMapping METAL_TRACK = new KeyMapping(
            "key.hei.metal_track", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_U, "key.categories.hei");
    /** 自动索敌开关（./> 键）。 */
    public static final KeyMapping METAL_AUTO_TARGET = new KeyMapping(
            "key.hei.metal_auto_target", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_PERIOD, "key.categories.hei");

    /** 灵质空间规则面板（仅在灵质空间维度里可打开）。 */
    public static final KeyMapping SPACE_RULES = new KeyMapping(
            "key.hei.space_rules", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P, "key.categories.hei");

    /** 进入 / 离开灵质空间（自己空间；离开则回到进入前的位置）。 */
    public static final KeyMapping SPACE_TOGGLE = new KeyMapping(
            "key.hei.space_toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.hei");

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
        event.register(METAL_LAUNCH);
        event.register(METAL_RECALL);
        event.register(METAL_GUIDE);
        event.register(METAL_FORMATION);
        event.register(METAL_MORPH);
        event.register(METAL_TRACK);
        event.register(METAL_AUTO_TARGET);
        event.register(SPACE_RULES);
        event.register(SPACE_TOGGLE);
    }
}
