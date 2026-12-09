package net.ltdiamond.hei.work.impl;

import net.ltdiamond.hei.work.Element;
import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.LingWorkContext;
import net.ltdiamond.hei.work.LingWorkResult;
import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.work.School;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * 推物（御灵·水）。
 *
 * <p>水柔和多变，推而不割。把视线前方的目标沿视线方向推开，
 * 推力与强度成正比，与目标体量成反比。</p>
 */
public final class PushWork implements LingWork {

    private static final double RANGE = 6.0D;

    @Override
    public School school() {
        return School.YULING;
    }

    @Override
    public Element element() {
        return Element.WATER;
    }

    @Override
    public float baseCost() {
        return HeiConfig.COMMON.push.costValue();
    }

    @Override
    public float basePower() {
        return HeiConfig.COMMON.push.powerValue();
    }

    @Override
    public int cooldownTicks() {
        return HeiConfig.COMMON.push.cooldownValue();
    }

    @Override
    public float load(final LingWorkContext ctx) {
        final Entity target = findTarget(ctx);
        if (target == null) {
            return 0.0F;
        }
        return Math.min(1.0F, (float) (target.getBbWidth() * target.getBbHeight() * 1.5D));
    }

    @Override
    public LingWorkResult apply(final LingWorkContext ctx, final float power, final float cost) {
        final Entity target = findTarget(ctx);
        if (target == null) {
            return LingWorkResult.fail(failKey("target"));
        }
        final Vec3 look = ctx.look();
        final double mass = Math.max(0.2D, target.getBbWidth() * target.getBbHeight() * 1.5D);
        final double force = power * 0.18D / mass;
        target.push(look.x * force, 0.15D + Math.min(0.25D, force * 0.2D), look.z * force);
        target.hurtMarked = true;
        return LingWorkResult.ok(cost);
    }

    private static Entity findTarget(final LingWorkContext ctx) {
        return net.ltdiamond.hei.work.LingWorkExecutor.entityInFront(ctx, RANGE);
    }
}
