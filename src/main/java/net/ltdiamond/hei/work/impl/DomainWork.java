package net.ltdiamond.hei.work.impl;

import net.ltdiamond.hei.space.DomainInstance;
import net.ltdiamond.hei.space.DomainManager;
import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.LingWorkContext;
import net.ltdiamond.hei.work.LingWorkResult;
import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.work.School;

/**
 * 领域（空间系）。
 *
 * <p>原作：领域即可外放的灵质空间，是最稀有的空间系能力之一。
 * 在领域内，主人相当于神明；领域入口关闭后，外部无法进入，内部也无法离开。</p>
 *
 * <p>数值：半径 {@code 6 + 1.5 × 强度}（约 8–12 格），持续 8 秒，冷却 3 分钟，耗灵 60。
 * 这是全模组最贵的做功之一，必须付得起、也必须用得值。</p>
 *
 * <p>领域不能叠加：同一玩家同时只能维持一个领域。</p>
 */
public final class DomainWork implements LingWork {

    private static final int DURATION_TICKS = 160;

    @Override
    public School school() {
        return School.KONGJIAN;
    }

    @Override
    public float baseCost() {
        return HeiConfig.COMMON.domain.costValue();
    }

    @Override
    public float basePower() {
        return HeiConfig.COMMON.domain.powerValue();
    }

    @Override
    public int cooldownTicks() {
        return HeiConfig.COMMON.domain.cooldownValue();
    }

    @Override
    public float load(final LingWorkContext ctx) {
        return 0.3F;
    }

    @Override
    public boolean canUse(final LingWorkContext ctx) {
        return !DomainManager.hasActiveDomain(ctx.player().getUUID());
    }

    @Override
    public LingWorkResult apply(final LingWorkContext ctx, final float power, final float cost) {
        final double radius = 4.0D + 1.2D * power;
        final long endTick = ctx.level().getGameTime() + DURATION_TICKS;

        DomainManager.add(new DomainInstance(
                ctx.level(),
                ctx.player().getUUID(),
                ctx.player().position(),
                radius,
                endTick
        ));
        return LingWorkResult.ok(cost);
    }
}
