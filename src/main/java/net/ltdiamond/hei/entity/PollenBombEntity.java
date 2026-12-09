package net.ltdiamond.hei.entity;

import net.ltdiamond.hei.registry.ModEntities;
import net.ltdiamond.hei.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;

/**
 * 花粉弹。
 *
 * <p>爆菊的花粉囊装成的弹丸：落地炸开一团花粉，范围内能呼吸的都会被呛到
 * （眩晕 + 反胃）。对亡灵无效——原作里花粉是"活物的刺激"，这里按同一逻辑处理。</p>
 *
 * <p>数值刻意压低：命中不造成伤害，只有软控制，符合"能影响战斗但不致命"的平衡线。</p>
 */
public class PollenBombEntity extends ThrowableItemProjectile {

    /** 花粉云半径（格）。 */
    public static final double RADIUS = 4.0D;
    /** 眩晕时长（tick）。 */
    public static final int CONFUSION_TICKS = 120;
    /** 反胃时长（tick）。 */
    public static final int NAUSEA_TICKS = 200;

    public PollenBombEntity(final EntityType<? extends PollenBombEntity> type, final Level level) {
        super(type, level);
    }

    public PollenBombEntity(final Level level, final LivingEntity thrower) {
        super(ModEntities.POLLEN_BOMB.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.POLLEN_BOMB.get();
    }

    @Override
    protected void onHit(final HitResult result) {
        super.onHit(result);
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        // 花粉云：粒子只是表现，效果由 AABB 判定
        level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,
                this.getX(), this.getY(), this.getZ(),
                60, RADIUS * 0.4D, RADIUS * 0.25D, RADIUS * 0.4D, 0.01D);
        level.sendParticles(ParticleTypes.CLOUD,
                this.getX(), this.getY(), this.getZ(),
                24, RADIUS * 0.35D, RADIUS * 0.15D, RADIUS * 0.35D, 0.02D);

        final AABB area = new AABB(
                this.getX() - RADIUS, this.getY() - RADIUS * 0.5D, this.getZ() - RADIUS,
                this.getX() + RADIUS, this.getY() + RADIUS * 0.5D, this.getZ() + RADIUS);

        for (final Entity entity : level.getEntities(this, area)) {
            if (!(entity instanceof LivingEntity living) || living == this.getOwner()) {
                continue;
            }
            // 亡灵没有呼吸，花粉对它们无效
            if (living.getMobType() == MobType.UNDEAD) {
                continue;
            }
            living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, CONFUSION_TICKS, 0));
            living.addEffect(new MobEffectInstance(MobEffects.HUNGER, NAUSEA_TICKS, 0));
        }
    }
}
