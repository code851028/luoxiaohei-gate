package net.ltdiamond.hei.work;

import net.minecraft.network.chat.Component;

/**
 * 「灵做功」——灵作用于物质实体的一次具体运用。
 *
 * <p>原作设定中，「灵做功」是引起灵波动的两种行为之一（另一种是生物运用灵）。
 * 本模组把「做功」抽象成可注册的一等公民：御灵系的搬、切、推，空间系的传送、吞噬、领域，
 * 乃至锁御、造物，都实现同一个接口，共享同一套消耗与威力公式。</p>
 *
 * <h2>一次做功的生命周期</h2>
 * <ol>
 *     <li>{@link #canUse(LingWorkContext)}：世界条件校验（目标存在、可作用、非生灵等）。</li>
 *     <li>{@link #load(LingWorkContext)}：估算负载，供公式计算耗灵。</li>
 *     <li>{@link LingWorkExecutor}：按 {@link WorkFormula} 结算耗灵、强度、冷却、熟练度。</li>
 *     <li>{@link #apply(LingWorkContext, float, float)}：真正改变世界。</li>
 * </ol>
 *
 * <p>约束：{@link #apply} 只能被服务端调用，且必须自行防御空目标。</p>
 */
public interface LingWork {

    /** 所属大系。 */
    School school();

    /** 御灵系分支；非御灵系返回 null。 */
    default Element element() {
        return null;
    }

    /** 基础耗灵（灵力不足时的参照量）。 */
    float baseCost();

    /** 基础强度，用于换算威力、范围、可搬运的硬度等。 */
    float basePower();

    /** 基础冷却（tick）。熟练度会缩短它。 */
    int cooldownTicks();

    /** 负载 0–1：世界一侧的「阻力」。越大越费灵。 */
    float load(LingWorkContext ctx);

    /** 世界条件是否满足。默认只要玩家存在即可。 */
    default boolean canUse(final LingWorkContext ctx) {
        return true;
    }

    /**
     * 执行做功。
     *
     * @param ctx   上下文
     * @param power 结算后的强度（已含熟练度、灵压、灵气修正）
     * @param cost  实际扣除的灵力
     * @return 结果；失败时不应改变世界
     */
    LingWorkResult apply(LingWorkContext ctx, float power, float cost);

    /** 便捷构造本地化失败信息。 */
    default Component failKey(final String suffix) {
        return Component.translatable("work.hei.fail." + suffix);
    }
}
