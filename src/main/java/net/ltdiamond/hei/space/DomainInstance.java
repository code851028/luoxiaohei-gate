package net.ltdiamond.hei.space;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 一次「领域」的运行时实例。
 *
 * <p>原作：领域是灵质空间的外放，主人相当于领域内的神，拥有两项权限——
 * 控制领域内的物质（包括组成生命的物质），以及改变空间的规则。
 * 领域入口关闭后，外部无法进入，内部也无法离开。</p>
 *
 * <p>当前实现（M1）：</p>
 * <ul>
 *     <li>领域内非主人：持续减速与虚弱（轻量「规则压制」）。</li>
 *     <li>已进入领域者无法离开：越过边界即被拉回（对应「入口关闭」）。</li>
 *     <li>边界粒子。</li>
 * </ul>
 * <p>重力改写、物质控制等权限放在 M2，避免一次性引入过多物理改动。</p>
 */
public final class DomainInstance {

    private final ServerLevel level;
    private final UUID ownerId;
    private final Vec3 center;
    private final double radius;
    private final long endTick;
    private final Set<UUID> trapped = new HashSet<>();
    private int age;

    public DomainInstance(final ServerLevel level, final UUID ownerId, final Vec3 center,
                          final double radius, final long endTick) {
        this.level = level;
        this.ownerId = ownerId;
        this.center = center;
        this.radius = radius;
        this.endTick = endTick;
    }

    public ServerLevel level() {
        return this.level;
    }

    public UUID ownerId() {
        return this.ownerId;
    }

    public long endTick() {
        return this.endTick;
    }

    public boolean isFinished(final long now) {
        return now >= this.endTick;
    }

    public boolean contains(final Vec3 point) {
        return point.distanceToSqr(this.center) <= this.radius * this.radius;
    }

    /** 每 tick 调用。 */
    public void tick(final long now) {
        this.age++;

        final AABB box = new AABB(
                this.center.x - this.radius, this.center.y - this.radius, this.center.z - this.radius,
                this.center.x + this.radius, this.center.y + this.radius, this.center.z + this.radius);

        for (final Entity entity : this.level.getEntitiesOfClass(Entity.class, box, Entity::isAlive)) {
            if (entity.getUUID().equals(this.ownerId)) {
                continue;
            }
            final boolean inside = contains(entity.position());
            if (inside) {
                this.trapped.add(entity.getUUID());
                if (entity instanceof LivingEntity living && this.age % 20 == 0) {
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false));
                    living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false));
                }
            } else if (this.trapped.contains(entity.getUUID())) {
                pullBack(entity);
            }
        }

        if (this.age % 4 == 0) {
            spawnShell();
        }
    }

    private void pullBack(final Entity entity) {
        final Vec3 delta = entity.position().subtract(this.center);
        if (delta.lengthSqr() < 1.0E-4D) {
            return;
        }
        final Vec3 clamped = this.center.add(delta.normalize().scale(this.radius - 0.5D));
        if (entity instanceof ServerPlayer player) {
            player.teleportTo(clamped.x, clamped.y, clamped.z);
        } else {
            entity.teleportTo(clamped.x, clamped.y, clamped.z);
        }
        entity.hurtMarked = true;
    }

    private void spawnShell() {
        final int points = 24;
        for (int i = 0; i < points; i++) {
            final double angle = 2.0D * Math.PI * i / points + this.age * 0.02D;
            final double x = this.center.x + Math.cos(angle) * this.radius;
            final double z = this.center.z + Math.sin(angle) * this.radius;
            this.level.sendParticles(ParticleTypes.END_ROD, x, this.center.y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }
}
