package net.ltdiamond.hei.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 配置值的「安全读取」。
 *
 * <p>Forge 的 {@code ConfigValue#get()} 在配置尚未加载时会抛异常。
 * 模组的静态初始化（如 {@code ILing#getMaxLing} 被调用）可能早于配置加载，
 * 因此统一走这里：读不到就返回代码默认值，保证任何时刻都有可用数值。</p>
 * ##--可用 Optional 类统一正规化
 */
public final class HeiTuning {

    private HeiTuning() {
    }

    public static float f(final ForgeConfigSpec.DoubleValue value, final float fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return value.get().floatValue();
        } catch (final RuntimeException exception) {
            return fallback;
        }
    }

    public static double d(final ForgeConfigSpec.DoubleValue value, final double fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return value.get();
        } catch (final RuntimeException exception) {
            return fallback;
        }
    }

    public static int i(final ForgeConfigSpec.IntValue value, final int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return value.get();
        } catch (final RuntimeException exception) {
            return fallback;
        }
    }

    public static boolean b(final ForgeConfigSpec.BooleanValue value, final boolean fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return value.get();
        } catch (final RuntimeException exception) {
            return fallback;
        }
    }
}
