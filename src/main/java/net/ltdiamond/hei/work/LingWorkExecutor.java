package net.ltdiamond.hei.work;

import net.ltdiamond.hei.config.HeiSettings;
import net.ltdiamond.hei.effect.WorkVisuals;
import net.ltdiamond.hei.ling.AuraHelper;
import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.ling.SpaceLing;
import net.ltdiamond.hei.ling.YulingLing;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 灵做功的统一结算入口。
 *
 * <p>职责：取数据 → 校验冷却/条件 → 套公式 → 扣灵 → 调 {@link LingWork#apply} →
 * 记熟练度与冷却。所有做功都从这里走，保证规则一致。</p>
 *
 * <p><b>服务端权威</b>：目标由服务端射线检测得出，客户端只发「我要做哪个功」。</p>
 */
public final class LingWorkExecutor {

    /** 方块交互距离。 */
    public static final double REACH = 6.0D;
    /** 透支后的反噬持续时间（tick）。 */
    public static final int OVERDRAFT_WEAKNESS_TICKS = 300;

    private LingWorkExecutor() {
    }

    /**
     * 执行一次做功。
     *
     * @param work   做功定义
     * @param player 执行者
     * @return 结果；失败时不扣灵、不记冷却
     */
    public static LingWorkResult execute(final LingWork work, final ServerPlayer player) {
        final ResourceLocation id = LingWorkRegistry.idOf(work);
        if (id == null) {
            return LingWorkResult.fail(Component.translatable("work.hei.fail.unregistered"));
        }

        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        if (ling == null) {
            return LingWorkResult.fail(Component.translatable("work.hei.fail.nodata"));
        }

        // 天赋检查：空间系能力需要空间亲和；御灵分支需要对应主属性
        if (work.school() == School.KONGJIAN
                && !(ling instanceof SpaceLing space && space.hasSpaceAffinity())) {
            return LingWorkResult.fail(Component.translatable("work.hei.fail.space_affinity"));
        }
        if (work.school() == School.YULING && work.element() != null) {
            if (!(ling instanceof YulingLing yuling) || yuling.getElement() != work.element()) {
                return LingWorkResult.fail(Component.translatable("work.hei.fail.affinity"));
            }
        }

        if (WorkCooldowns.isCooling(player, id)) {
            return LingWorkResult.fail(Component.translatable("work.hei.fail.cooldown"));
        }

        final ServerLevel level = (ServerLevel) player.level();
        final Vec3 eye = player.getEyePosition();
        final Vec3 look = player.getLookAngle();
        final BlockPos origin = player.blockPosition();

        final HitResult hit = player.pick(REACH, 0.0F, false);
        final BlockPos targetBlock = hit.getType() == HitResult.Type.BLOCK
                ? ((BlockHitResult) hit).getBlockPos()
                : null;

        final float aura = AuraHelper.auraAt(level, origin);
        final float mastery = ling.getMastery(id);

        final LingWorkContext ctx = new LingWorkContext(
                level, player, origin, eye, look, targetBlock, null, aura, mastery);

        if (!work.canUse(ctx)) {
            return LingWorkResult.fail(Component.translatable("work.hei.fail.condition"));
        }

        final float load = work.load(ctx);
        final float cost = WorkFormula.cost(work.baseCost(), load, mastery, aura)
                * HeiSettings.workCostScale(level);

        final float current = ling.getLing();
        final boolean overdraft;
        if (current + 1.0E-3F < cost) {
            if (current >= cost * WorkFormula.overdraftThreshold()) {
                overdraft = true;
            } else {
                return LingWorkResult.fail(Component.translatable("work.hei.fail.ling"));
            }
        } else {
            overdraft = false;
        }

        float power = WorkFormula.power(work.basePower(), mastery, ling.getMaxLing(), aura)
                * HeiSettings.workPowerScale(level);
        if (overdraft) {
            power *= WorkFormula.overdraftPower();
        }

        final float actualCost = overdraft ? current : cost;
        final LingWorkResult result = work.apply(ctx, power, actualCost);
        if (!result.success()) {
            return result;
        }

        if (overdraft) {
            ling.setLing(0.0F);
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, OVERDRAFT_WEAKNESS_TICKS, 0));
        } else {
            ling.setLing(current - actualCost);
        }

        ling.addMastery(id, WorkFormula.masteryGain(overdraft));
        WorkCooldowns.set(player, id, WorkFormula.cooldown(work.cooldownTicks(), mastery));

        // 视觉层：按大系/五行上色的一团灵尘，位置在视线前方
        WorkVisuals.cast(level, eye, look, work);

        if (result.message() != null) {
            player.displayClientMessage(result.message(), true);
        }
        return result;
    }

    /** 视线前方的实体（简易命中：近处锥形）。 */
    @Nullable
    public static net.minecraft.world.entity.Entity entityInFront(final LingWorkContext ctx, final double range) {
        final Vec3 eye = ctx.originVec();
        final Vec3 look = ctx.look();
        net.minecraft.world.entity.Entity best = null;
        double bestScore = Double.MAX_VALUE;

        for (final net.minecraft.world.entity.Entity entity : ctx.level().getEntities(ctx.player(),
                ctx.player().getBoundingBox().inflate(range))) {
            if (entity == ctx.player() || !entity.isAlive()) {
                continue;
            }
            final Vec3 delta = entity.getBoundingBox().getCenter().subtract(eye);
            final double distance = delta.length();
            if (distance > range || distance < 1.0E-4D) {
                continue;
            }
            final double cos = delta.normalize().dot(look);
            if (cos < 0.7D) {
                continue;
            }
            final double score = distance * (2.0D - cos);
            if (score < bestScore) {
                bestScore = score;
                best = entity;
            }
        }
        return best;
    }
}
