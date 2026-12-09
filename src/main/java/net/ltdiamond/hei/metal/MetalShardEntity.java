package net.ltdiamond.hei.metal;

import net.ltdiamond.hei.registry.ModEntities;
import net.ltdiamond.hei.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 一片被金系操控的金属片。
 *
 * <p>原作里八块金属片缠在小臂上，可悬浮、加速、固定、追踪，
 * 这一版先把最核心的「悬浮 → 射出 → 回位」跑通：</p>
 *
 * <ul>
 *     <li>{@link #STATE_ORBIT} 悬浮：绕着主人缓慢运动，位置由主人与片序决定；</li>
 *     <li>{@link #STATE_FLYING} 射出：沿视线高速直线飞行，撞到活物造成伤害；</li>
 *     <li>{@link #STATE_RETURNING} 回位：命中或超时后飞回主人身边，重新进入悬浮。</li>
 * </ul>
 *
 * <p>金属片不是消耗品：飞出去的片会自己回来，损失的只是「同时操控的数量」，
 * 这也是原作里「八块金属片」的经济含义。</p>
 */
public class MetalShardEntity extends Projectile implements ItemSupplier {

    public static final int STATE_ORBIT = 0;
    public static final int STATE_FLYING = 1;
    public static final int STATE_RETURNING = 2;

    /** 悬浮半径（格）。 */
    public static final double ORBIT_RADIUS = 1.6D;
    /** 悬浮高度（格）。 */
    public static final double ORBIT_HEIGHT = 1.2D;
    /** 悬浮跟随强度（0–1，越大越贴身）。 */
    public static final double ORBIT_LERP = 0.5D;
    /** 射出初速（格/tick）。 */
    public static final double FLY_SPEED = 1.4D;
    /** 射出最长存活（tick）。 */
    public static final int FLY_TIMEOUT = 60;
    /** 回位最长存活（tick）。 */
    public static final int RETURN_TIMEOUT = 120;
    /** 回位判定距离（格）。 */
    public static final double RETURN_SNAP = 0.8D;

    private int state = STATE_ORBIT;
    private int orbitIndex;
    private int stateTicks;
    private float damage = 2.0F;

    public MetalShardEntity(final EntityType<? extends MetalShardEntity> type, final Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public MetalShardEntity(final Level level, final Player owner, final int orbitIndex) {
        this(ModEntities.METAL_SHARD.get(), level);
        this.setOwner(owner);
        this.orbitIndex = orbitIndex;
        this.setPos(owner.getX(), owner.getY() + ORBIT_HEIGHT, owner.getZ());
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(ModItems.METAL_SHARD.get());
    }

    @Override
    protected void defineSynchedData() {
        // 纯服务端状态，客户端只按同步的位置渲染
    }

    @Override
    protected void readAdditionalSaveData(final CompoundTag tag) {
        this.state = tag.getByte("HeiState");
        this.orbitIndex = tag.getInt("HeiOrbit");
        this.stateTicks = tag.getInt("HeiTicks");
        this.damage = tag.getFloat("HeiDamage");
    }

    @Override
    protected void addAdditionalSaveData(final CompoundTag tag) {
        tag.putByte("HeiState", (byte) this.state);
        tag.putInt("HeiOrbit", this.orbitIndex);
        tag.putInt("HeiTicks", this.stateTicks);
        tag.putFloat("HeiDamage", this.damage);
    }

    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(final double distance) {
        return distance < 4096.0D;
    }

    // ---- 状态 ----

    public int state() {
        return this.state;
    }

    public int orbitIndex() {
        return this.orbitIndex;
    }

    public void setOrbitIndex(final int index) {
        this.orbitIndex = index;
    }

    public float damage() {
        return this.damage;
    }

    public void setDamage(final float damage) {
        this.damage = damage;
    }

    /** 沿给定方向射出。 */
    public void launch(final Vec3 direction) {
        this.state = STATE_FLYING;
        this.stateTicks = 0;
        final Vec3 normal = direction.normalize().scale(FLY_SPEED);
        this.setDeltaMovement(normal);
    }

    /** 立即回位。 */
    public void recall() {
        if (this.state != STATE_ORBIT) {
            this.state = STATE_RETURNING;
            this.stateTicks = 0;
        }
    }

    // ---- 主循环 ----

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        this.stateTicks++;

        final Entity ownerEntity = this.getOwner();
        if (!(ownerEntity instanceof Player owner) || !owner.isAlive() || owner.level() != server) {
            this.dropAndDiscard();
            return;
        }

        switch (this.state) {
            case STATE_FLYING -> this.tickFlying(server, owner);
            case STATE_RETURNING -> this.tickReturning(owner);
            default -> this.tickOrbit(owner);
        }
    }

    private void tickOrbit(final Player owner) {
        final Vec3 target = orbitTarget(owner);
        final Vec3 delta = target.subtract(this.position());
        final Vec3 step = delta.scale(ORBIT_LERP);
        this.setDeltaMovement(step);
        this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
        // 片身沿切线方向微转，看起来是「绕着人转」
        this.setYRot((float) (owner.getYRot() + this.orbitIndex * 45.0F));
        this.setXRot(90.0F);
        // 悬浮时偶尔闪一下，提示「正在被操控」
        if (this.tickCount % 6 == 0 && this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.END_ROD,
                    this.getX(), this.getY(), this.getZ(), 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    private void tickFlying(final ServerLevel server, final Player owner) {
        Vec3 movement = this.getDeltaMovement();
        if (movement.lengthSqr() < 0.0001D) {
            movement = owner.getLookAngle().scale(FLY_SPEED);
        }
        final Vec3 from = this.position();
        final Vec3 to = from.add(movement);

        final EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                server, this, from, to,
                this.getBoundingBox().expandTowards(movement).inflate(0.6D),
                candidate -> candidate instanceof LivingEntity && candidate != owner && candidate.isAlive());
        if (entityHit != null) {
            this.hit(server, owner, entityHit.getEntity());
            return;
        }

        final BlockHitResult blockHit = server.clip(new ClipContext(
                from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) {
            this.spark(server, Vec3.atCenterOf(blockHit.getBlockPos()));
            this.state = STATE_RETURNING;
            this.stateTicks = 0;
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }

        this.setPos(to.x, to.y, to.z);
        this.setDeltaMovement(movement);
        this.setYRot((float) (Mth.atan2(movement.x, movement.z) * 180.0F / Math.PI));
        this.setXRot((float) (Mth.atan2(movement.y, movement.horizontalDistance()) * 180.0F / Math.PI));

        // 拖尾：飞行中留一串电火花，远处也看得见片往哪儿飞
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                this.getX(), this.getY(), this.getZ(), 2, 0.06D, 0.06D, 0.06D, 0.01D);

        if (this.stateTicks > FLY_TIMEOUT) {
            this.state = STATE_RETURNING;
            this.stateTicks = 0;
        }
    }

    private void hit(final ServerLevel server, final Player owner, final Entity target) {
        if (target instanceof LivingEntity living) {
            living.hurt(server.damageSources().thrown(this, owner), this.damage);
            this.spark(server, living.getEyePosition());
        }
        this.state = STATE_RETURNING;
        this.stateTicks = 0;
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void tickReturning(final Player owner) {
        final Vec3 target = orbitTarget(owner);
        final Vec3 delta = target.subtract(this.position());
        final double distance = delta.length();
        if (distance < RETURN_SNAP || this.stateTicks > RETURN_TIMEOUT) {
            this.state = STATE_ORBIT;
            this.stateTicks = 0;
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        final Vec3 step = delta.normalize().scale(Math.min(FLY_SPEED, distance));
        this.setDeltaMovement(step);
        this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
    }

    /** 悬浮点在主人身侧，按片序均分一圈。 */
    private Vec3 orbitTarget(final Player owner) {
        final double angle = Math.toRadians(owner.getYRot() + this.orbitIndex * (360.0D / MetalControl.MAX_SHARDS));
        final double x = owner.getX() + Math.cos(angle) * ORBIT_RADIUS;
        final double z = owner.getZ() + Math.sin(angle) * ORBIT_RADIUS;
        return new Vec3(x, owner.getY() + ORBIT_HEIGHT, z);
    }

    private void spark(final ServerLevel server, final Vec3 at) {
        server.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 12, 0.2D, 0.2D, 0.2D, 0.15D);
    }

    /** 主人不在同一维度 / 死亡：把金属片还给世界，不让它凭空消失。 */
    private void dropAndDiscard() {
        if (this.level() instanceof ServerLevel server) {
            final ItemEntity drop = new ItemEntity(server, this.getX(), this.getY(), this.getZ(),
                    new ItemStack(ModItems.METAL_SHARD.get()));
            drop.setPickUpDelay(0);
            server.addFreshEntity(drop);
        }
        this.discard();
    }
}
