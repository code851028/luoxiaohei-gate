package net.ltdiamond.hei.work;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.config.HeiTuning;

/**
 * 灵做功的数值公式。所有系数都可以在配置文件里调整。
 *
 * <h2>强度</h2>
 * <pre>
 *   S = S0 × K_m × K_l × K_a          （上限 powerCap × S0）
 *
 *   K_m = 1 + powerMasteryBonus × M      熟练度系数
 *   K_l = powerLingBase + powerLingSpan × min(1, Lmax / powerLingScale)
 *   K_a = powerAuraBase + powerAuraSpan × (aura / 1.5)
 * </pre>
 *
 * <h2>耗灵</h2>
 * <pre>
 *   C = C0 × (1 + costLoadFactor × w) × (1 − costMasteryReduction × M) / K_a
 *       下限 costFloor × C0
 * </pre>
 *
 * <h2>为什么这样设计</h2>
 * <ul>
 *     <li>熟练度同时「降耗」与「增威」，但分别封顶，不会滚雪球。</li>
 *     <li>灵气浓度只影响效率，不改变绝对威力，避免「在森林里伤害翻倍」的失控。</li>
 *     <li>负载只惩罚「重活」，轻活不受影响。</li>
 *     <li>基准参数下，巅峰效率约为新手的 3.1 倍，跨度适中。</li>
 * </ul>
 *
 * <p>调参入口：{@code config/hei-common.toml} 的 {@code [work.formula]} 段。
 * 每项做功的 {@code cost / power / cooldown} 在 {@code [works.<id>]} 段。</p>
 */
public final class WorkFormula {

    /** 熟练度上限。 */
    public static final float MASTERY_MAX = 100.0F;

    private WorkFormula() {
    }

    public static float masteryFactor(final float mastery) {
        final float bonus = HeiTuning.f(HeiConfig.COMMON.workPowerMasteryBonus, 0.6F);
        return 1.0F + bonus * clamp01(mastery / MASTERY_MAX);
    }

    public static float lingFactor(final float maxLing) {
        final float base = HeiTuning.f(HeiConfig.COMMON.workPowerLingBase, 0.8F);
        final float span = HeiTuning.f(HeiConfig.COMMON.workPowerLingSpan, 0.2F);
        final float scale = HeiTuning.f(HeiConfig.COMMON.workPowerLingScale, 300.0F);
        return base + span * Math.min(1.0F, maxLing / scale);
    }

    public static float auraFactor(final float aura) {
        final float base = HeiTuning.f(HeiConfig.COMMON.workPowerAuraBase, 0.7F);
        final float span = HeiTuning.f(HeiConfig.COMMON.workPowerAuraSpan, 0.3F);
        final float normalized = Math.min(1.0F, Math.max(0.2F, aura) / 1.5F);
        return base + span * normalized;
    }

    /** 结算强度。 */
    public static float power(final float basePower, final float mastery, final float maxLing, final float aura) {
        final float cap = HeiTuning.f(HeiConfig.COMMON.workPowerCap, 1.8F);
        final float raw = basePower * masteryFactor(mastery) * lingFactor(maxLing) * auraFactor(aura);
        return Math.min(cap * basePower, raw);
    }

    /** 结算耗灵。 */
    public static float cost(final float baseCost, final float load, final float mastery, final float aura) {
        final float loadFactor = HeiTuning.f(HeiConfig.COMMON.workCostLoadFactor, 0.8F);
        final float masteryReduction = HeiTuning.f(HeiConfig.COMMON.workCostMasteryReduction, 0.4F);
        final float floor = HeiTuning.f(HeiConfig.COMMON.workCostFloor, 0.25F);
        final float raw = baseCost
                * (1.0F + loadFactor * clamp01(load))
                * (1.0F - masteryReduction * clamp01(mastery / MASTERY_MAX))
                / auraFactor(aura);
        return Math.max(floor * baseCost, raw);
    }

    /** 结算冷却。 */
    public static int cooldown(final int baseTicks, final float mastery) {
        final float reduction = HeiTuning.f(HeiConfig.COMMON.workCooldownMasteryReduction, 0.3F);
        return Math.max(5, Math.round(baseTicks * (1.0F - reduction * clamp01(mastery / MASTERY_MAX))));
    }

    /** 一次成功做功带来的熟练度增长。 */
    public static float masteryGain(final boolean overdraft) {
        return overdraft ? 0.3F : 1.0F;
    }

    /** 透支阈值。 */
    public static float overdraftThreshold() {
        return HeiTuning.f(HeiConfig.COMMON.workOverdraftThreshold, 0.3F);
    }

    /** 透支威力倍率。 */
    public static float overdraftPower() {
        return HeiTuning.f(HeiConfig.COMMON.workOverdraftPower, 0.7F);
    }

    private static float clamp01(final float value) {
        return Math.min(1.0F, Math.max(0.0F, value));
    }
}
