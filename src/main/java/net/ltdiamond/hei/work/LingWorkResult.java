package net.ltdiamond.hei.work;

import net.minecraft.network.chat.Component;

/**
 * 灵做功的执行结果。
 *
 * @param success 是否成功
 * @param cost    实际消耗的灵力（失败时为 0）
 * @param message 反馈文本，可为 null
 */
public record LingWorkResult(boolean success, float cost, Component message) {

    public static LingWorkResult ok(final float cost) {
        return new LingWorkResult(true, cost, null);
    }

    public static LingWorkResult ok(final float cost, final Component message) {
        return new LingWorkResult(true, cost, message);
    }

    public static LingWorkResult fail(final Component message) {
        return new LingWorkResult(false, 0.0F, message);
    }
}
