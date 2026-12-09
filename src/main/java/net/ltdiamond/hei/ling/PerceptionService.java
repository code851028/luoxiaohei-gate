package net.ltdiamond.hei.ling;

import net.ltdiamond.hei.work.WorkCooldowns;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/**
 * 感知的主动脉冲。
 *
 * <p>基础感知是「体质」，一直生效；主动脉冲是把感知范围短时间内撑开，
 * 并把范围内的含灵之物「点亮」——用原版的发光效果表现轮廓，
 * 这样不需要自定义渲染，也不会破坏光影兼容。</p>
 *
 * <p>代价：少量灵力 + 冷却。精度越高，点亮的持续时间越长。</p>
 */
public final class PerceptionService {

    /** 冷却用的键。 */
    public static final ResourceLocation PULSE_KEY = new ResourceLocation("hei", "perception_pulse");
    /** 灵力消耗。 */
    public static final float COST = 3.0F;
    /** 冷却（tick）。 */
    public static final int COOLDOWN = 40;

    private PerceptionService() {
    }

    public static boolean pulse(final ServerPlayer player) {
        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        if (ling == null) {
            return false;
        }
        if (WorkCooldowns.isCooling(player, PULSE_KEY)) {
            player.displayClientMessage(Component.translatable("perception.hei.cooling"), true);
            return false;
        }
        if (ling.getLing() < COST) {
            player.displayClientMessage(Component.translatable("perception.hei.noling"), true);
            return false;
        }

        ling.setLing(ling.getLing() - COST);
        WorkCooldowns.set(player, PULSE_KEY, COOLDOWN);

        final float radius = Perception.radius(ling);
        final Perception.Tier tier = Perception.tier(Perception.precision(ling));
        final int duration = switch (tier) {
            case VAGUE -> 40;
            case CLEAR -> 80;
            case RESOLVED -> 120;
        };

        final AABB area = player.getBoundingBox().inflate(radius);
        for (final Entity entity : player.level().getEntities(player, area, Entity::isAlive)) {
            if (entity == player || !(entity instanceof LivingEntity living)) {
                continue;
            }
            living.addEffect(new MobEffectInstance(MobEffects.GLOWING, duration, 0, false, false));
        }

        player.displayClientMessage(
                Component.translatable("perception.hei.pulse", (int) radius, tier.name()),
                true);
        return true;
    }
}
