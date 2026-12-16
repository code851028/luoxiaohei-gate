package net.ltdiamond.hei.metal;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.config.HeiTuning;
import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.ling.LingEvents;
import net.ltdiamond.hei.registry.ModEntities;
import net.ltdiamond.hei.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 一片被金系操控的金属片。
 *
 * <p>原作里八块金属片缠在小臂上，可悬浮、加速、固定、追踪。它是一个<b>有质量、有速度的实体</b>：</p>
 *
 * <ul>
 *     <li>{@link #STATE_ORBIT} 悬浮：绕着主人缓慢运动，位置由主人与片序决定；</li>
 *     <li>{@link #STATE_FLYING} 射出：沿视线高速飞行，撞击按动量结算（见 {@link MetalPhysics}）；</li>
 *     <li>{@link #STATE_RETURNING} 回位：命中/超时/切不动后飞回主人身边，重新进入悬浮；</li>
 *     <li>{@link #STATE_GUIDED} 引导：跟随准星所指的牵引点，也能轻割目标、会被方块挡住。</li>
 * </ul>
 *
 * <p>金属片不是消耗品：飞出去的片会自己回来，损失的只是「同时操控的数量」，
 * 这也是原作里「八块金属片」的经济含义。</p>
 */
public class MetalShardEntity extends Projectile implements ItemSupplier {

    public static final int STATE_ORBIT = 0;
    public static final int STATE_FLYING = 1;
    public static final int STATE_RETURNING = 2;
    public static final int STATE_GUIDED = 3;
    /** 自动索敌：自动扑向目标并持续攻击（撞击后有引导冷却）。 */
    public static final int STATE_AUTO = 4;

    /** 引导时的伤害系数（相对正常飞行）。 */
    private static final float GUIDE_DAMAGE_FACTOR = 0.5F;
    /** 引导/返航时同一目标再次受击的冷却（tick）。 */
    private static final int GUIDE_HIT_COOLDOWN = 12;
    /** 返航途中撞到生物的伤害系数（动量模型照常生效）。 */
    private static final float RETURN_HIT_FACTOR = 1.0F;
    /** 维持耗灵的结算间隔（tick）。 */
    private static final int UPKEEP_INTERVAL = 20;
    /** 每个玩家上一 tick 是否已经播过飞行风声（避免多片叠音）。 */
    private static final Map<Player, Integer> LAST_FLIGHT_SOUND = new WeakHashMap<>();

    /** 同步给客户端：当前形态（渲染形状与大小）。 */
    private static final EntityDataAccessor<Integer> DATA_MORPH =
            SynchedEntityData.defineId(MetalShardEntity.class, EntityDataSerializers.INT);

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
    /** 追踪/自动索敌目标实体 id（服务端，-1 = 无）。 */
    private int trackId = -1;
    /** 自动索敌撞击后的引导冷却（tick）。 */
    private int autoCooldown;
    /** 引导时上一次命中的目标与时间（单目标冷却，不存档）。 */
    private int lastHitEntityId = -1;
    private int lastHitTick = -100;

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
        // 自己控制的金属片带发光轮廓，远处也能看清片在哪
        this.setGlowingTag(true);
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(ModItems.METAL_SHARD.get());
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_MORPH, MetalState.MORPH_SWORD);
    }

    @Override
    protected void readAdditionalSaveData(final CompoundTag tag) {
        this.state = tag.getByte("HeiState");
        this.orbitIndex = tag.getInt("HeiOrbit");
        this.stateTicks = tag.getInt("HeiTicks");
        this.damage = tag.getFloat("HeiDamage");
        this.setMorph(tag.getInt("HeiMorph"));
        this.setGlowingTag(true);
    }

    @Override
    protected void addAdditionalSaveData(final CompoundTag tag) {
        tag.putByte("HeiState", (byte) this.state);
        tag.putInt("HeiOrbit", this.orbitIndex);
        tag.putInt("HeiTicks", this.stateTicks);
        tag.putFloat("HeiDamage", this.damage);
        tag.putInt("HeiMorph", this.morph());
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

    /** 当前形态（剑 / 镖 / 盘）。 */
    public int morph() {
        return this.entityData.get(DATA_MORPH);
    }

    public void setMorph(final int morph) {
        this.entityData.set(DATA_MORPH, Math.max(0, Math.min(MetalState.MORPH_COUNT - 1, morph)));
    }

    public int trackId() {
        return this.trackId;
    }

    public void setTrackId(final int trackId) {
        this.trackId = trackId;
    }

    /** 沿给定方向射出。满速由形态决定，初速即满速（动量 = 质量 × 初速）。 */
    public void launch(final Vec3 direction) {
        this.state = STATE_FLYING;
        this.stateTicks = 0;
        final double speed = MetalPhysics.nominalSpeed(this.morph());
        this.setDeltaMovement(direction.normalize().scale(speed));
    }

    /** 立即回位。 */
    public void recall() {
        if (this.state != STATE_ORBIT) {
            this.toReturning();
        }
    }

    /** 进入自由引导：跟随准星所指的位置。 */
    public void setGuided() {
        this.state = STATE_GUIDED;
        this.stateTicks = 0;
    }

    /** 松开自由引导：飞回环绕位。 */
    public void releaseGuided() {
        if (this.state == STATE_GUIDED) {
            this.toReturning();
        }
    }

    /** 自动索敌：进入自动攻击状态。 */
    public void startAuto() {
        if (this.state != STATE_AUTO) {
            this.state = STATE_AUTO;
            this.stateTicks = 0;
            this.autoCooldown = 0;
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    /** 脱出自动攻击（关闭模式、目标丢失、玩家死亡）。 */
    public void stopAuto() {
        if (this.state == STATE_AUTO) {
            this.toReturning();
        }
    }

    /** 自动索敌切换目标：清掉撞击冷却，马上扑向新目标。 */
    public void retargetAuto(final int entityId) {
        if (this.trackId != entityId) {
            this.trackId = entityId;
            this.autoCooldown = 0;
        }
    }

    private void toReturning() {
        this.state = STATE_RETURNING;
        this.stateTicks = 0;
        this.setDeltaMovement(Vec3.ZERO);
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

        // 控制金属片属于御灵做功：每片每秒维持都要扣灵力，不够就失控落地
        if (!this.chargeUpkeep(owner)) {
            return;
        }

        switch (this.state) {
            case STATE_FLYING -> this.tickFlying(server, owner);
            case STATE_RETURNING -> this.tickReturning(server, owner);
            case STATE_GUIDED -> this.tickGuided(server, owner);
            case STATE_AUTO -> this.tickAuto(server, owner);
            default -> this.tickOrbit(owner);
        }
        this.flightSound(server, owner);
    }

    /**
     * 连续飞行环境音：每玩家每 tick 最多一次的低音量风噪（原版鞘翅风声，1.0 音高）。
     * 只在有金属片真的在飞（本 tick 位移不为 0）时响；重写后不再使用短促的 RIPTIDE 高音。
     */
    private void flightSound(final ServerLevel server, final Player owner) {
        if (this.state != STATE_FLYING && this.state != STATE_GUIDED && this.state != STATE_AUTO
                && this.state != STATE_RETURNING) {
            return;
        }
        if (this.getDeltaMovement().lengthSqr() < 0.01D) {
            return;
        }
        final Integer last = LAST_FLIGHT_SOUND.get(owner);
        if (last != null && last == owner.tickCount) {
            return;
        }
        LAST_FLIGHT_SOUND.put(owner, owner.tickCount);
        server.playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.06F, 1.0F);
    }

    /**
     * 维持耗灵：每片每秒（20 tick）扣一次；飞行/引导/编阵按主动倍率。
     * 创造模式不扣；灵力不够时把灵力压到 0、提示玩家并让这片失控落地。
     */
    private boolean chargeUpkeep(final Player owner) {
        if ((this.tickCount + this.orbitIndex * 3) % UPKEEP_INTERVAL != 0) {
            return true;
        }
        final ILing ling = owner.getCapability(LingCapability.LING).orElse(null);
        if (ling == null) {
            return true;
        }
        final boolean active = this.state == STATE_FLYING || this.state == STATE_GUIDED
                || this.state == STATE_AUTO || MetalState.of(owner).formation;
        double cost = HeiTuning.d(HeiConfig.COMMON.metalUpkeepPerShardSecond, 0.2D);
        if (active) {
            cost *= HeiTuning.d(HeiConfig.COMMON.metalActiveUpkeepMultiplier, 1.5D);
        }
        if (ling.getLing() < cost) {
            ling.setLing(0.0F);
            if (owner instanceof ServerPlayer player) {
                LingEvents.syncTo(player);
                player.displayClientMessage(Component.translatable("metal.hei.out_of_ling"), true);
            }
            this.dropAndDiscard();
            return false;
        }
        ling.setLing(ling.getLing() - (float) cost);
        if (owner instanceof ServerPlayer player) {
            LingEvents.syncTo(player);
        }
        return true;
    }

    private void tickGuided(final ServerLevel server, final Player owner) {
        final Vec3 target = owner.getEyePosition().add(owner.getLookAngle().scale(MetalState.GUIDE_DISTANCE));
        final Vec3 delta = target.subtract(this.position());
        final double distance = delta.length();
        if (distance < 0.05D) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        final Vec3 step = delta.normalize().scale(Math.min(MetalState.GUIDE_SPEED, distance));
        final Vec3 from = this.position();
        final Vec3 to = from.add(step);

        // 引导时的轻割：同一目标有 12 tick 冷却，避免每 tick 都打一次
        final EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(server, this, from, to,
                this.getBoundingBox().expandTowards(step).inflate(0.15D),
                candidate -> candidate instanceof LivingEntity && candidate != owner && candidate.isAlive()
                        && !(candidate.getId() == this.lastHitEntityId
                        && this.tickCount - this.lastHitTick < GUIDE_HIT_COOLDOWN));
        if (entityHit != null) {
            final LivingEntity living = (LivingEntity) entityHit.getEntity();
            this.lastHitEntityId = living.getId();
            this.lastHitTick = this.tickCount;
            this.damageLiving(server, owner, living, step, GUIDE_DAMAGE_FACTOR);
        }

        // 引导也会被方块挡住：动量够就切穿薄脆方块，否则停在表面
        final BlockHitResult blockHit = server.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) {
            final BlockPos pos = blockHit.getBlockPos();
            final BlockState state = server.getBlockState(pos);
            final double momentum = MetalPhysics.momentum(this.morph(), step.length());
            if (MetalPhysics.ownerMayBreak(owner) && MetalPhysics.canCut(server, pos, state)
                    && momentum >= MetalPhysics.cutCost(server, pos, state)) {
                server.destroyBlock(pos, true, this);
                this.blockHitEffects(server, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
            } else {
                final Vec3 stop = blockHit.getLocation().subtract(step.normalize().scale(0.05D));
                this.setPos(stop.x, stop.y, stop.z);
                this.setDeltaMovement(Vec3.ZERO);
                return;
            }
        }

        this.setDeltaMovement(step);
        this.setPos(to.x, to.y, to.z);
        this.faceDirection(step);
        if (this.tickCount % 3 == 0) {
            server.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(),
                    1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    private void tickOrbit(final Player owner) {
        final MetalState.State state = MetalState.of(owner);
        final double radius = state.formation ? 0.9D : MetalState.orbitRadius(this.morph());
        final double height = state.formation ? 0.9D : ORBIT_HEIGHT;
        final Vec3 target = orbitTarget(owner, radius, height);
        final Vec3 delta = target.subtract(this.position());
        final Vec3 step = delta.scale(ORBIT_LERP);
        this.setDeltaMovement(step);
        this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);

        // 静止悬浮：片身长轴指向径向外侧，姿态固定，不自转（渲染器只在移动时叠加滚转）
        final float angle = owner.getYRot() + this.orbitIndex * (360.0F / MetalControl.MAX_SHARDS);
        this.setYRot(angle - 90.0F);
        this.setXRot(0.0F);

        // 悬浮时偶尔闪一下，提示「正在被操控」
        if (this.tickCount % 6 == 0 && this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.END_ROD,
                    this.getX(), this.getY(), this.getZ(), 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
        // 编阵：自动切割靠近的敌人
        if (state.formation && (this.tickCount + this.orbitIndex * 5) % 16 == 0
                && this.level() instanceof ServerLevel server) {
            this.formationAttack(server, owner);
        }
    }

    private void formationAttack(final ServerLevel server, final Player owner) {
        LivingEntity nearest = null;
        double best = MetalActions.FORMATION_RANGE * MetalActions.FORMATION_RANGE;
        for (final LivingEntity candidate : server.getEntitiesOfClass(LivingEntity.class,
                owner.getBoundingBox().inflate(MetalActions.FORMATION_RANGE),
                entity -> entity != owner && entity.isAlive()
                        && entity instanceof net.minecraft.world.entity.monster.Enemy)) {
            final double distance = candidate.distanceToSqr(owner);
            if (distance < best) {
                best = distance;
                nearest = candidate;
            }
        }
        if (nearest == null) {
            return;
        }
        // 编阵切割也耗灵（创造模式同样消耗）：不够就不切
        final ILing ling = owner.getCapability(LingCapability.LING).orElse(null);
        if (ling == null) {
            return;
        }
        final double cost = HeiTuning.d(HeiConfig.COMMON.metalFormationAttackCost, 0.3D);
        if (ling.getLing() < cost) {
            return;
        }
        ling.setLing(ling.getLing() - (float) cost);
        if (owner instanceof ServerPlayer player) {
            LingEvents.syncTo(player);
        }
        nearest.hurt(server.damageSources().thrown(this, owner),
                Math.max(0.5F, this.damage * MetalActions.FORMATION_DAMAGE));
        this.spark(server, nearest.getEyePosition());
        server.playSound(null, nearest.getX(), nearest.getY(), nearest.getZ(),
                SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.25F, 1.6F);
    }

    private void tickFlying(final ServerLevel server, final Player owner) {
        Vec3 movement = this.getDeltaMovement();
        if (movement.lengthSqr() < 0.0001D) {
            movement = owner.getLookAngle().scale(MetalPhysics.nominalSpeed(this.morph()));
        }
        // 追踪：朝目标缓慢拐弯，每一刻只修正 20% 的方向，避免瞬间甩尾
        if (this.trackId >= 0) {
            final Entity tracked = server.getEntity(this.trackId);
            if (tracked != null && tracked.isAlive() && tracked != owner) {
                final Vec3 desired = tracked.getBoundingBox().getCenter().subtract(this.position());
                if (desired.lengthSqr() > 1.0E-4D) {
                    final Vec3 current = movement.lengthSqr() > 1.0E-4D ? movement.normalize() : owner.getLookAngle();
                    final double speed = movement.length() > 0.05D
                            ? movement.length()
                            : MetalPhysics.nominalSpeed(this.morph());
                    movement = current.scale(0.8D).add(desired.normalize().scale(0.2D)).normalize().scale(speed);
                }
            } else {
                this.trackId = -1;
            }
            this.setDeltaMovement(movement);
        }
        final Vec3 from = this.position();
        final Vec3 to = from.add(movement);

        final EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                server, this, from, to,
                this.getBoundingBox().expandTowards(movement).inflate(0.6D),
                candidate -> candidate instanceof LivingEntity && candidate != owner && candidate.isAlive());
        if (entityHit != null) {
            this.hit(server, owner, entityHit.getEntity(), movement);
            return;
        }

        final BlockHitResult blockHit = server.clip(new ClipContext(
                from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) {
            final BlockPos pos = blockHit.getBlockPos();
            final BlockState state = server.getBlockState(pos);
            final double mass = MetalPhysics.mass(this.morph());
            double momentum = mass * movement.length();
            final double cost = MetalPhysics.cutCost(server, pos, state);
            if (MetalPhysics.ownerMayBreak(owner) && MetalPhysics.canCut(server, pos, state) && momentum >= cost) {
                // 切穿：消耗动量，继续飞；动量不够就回位
                momentum -= cost;
                server.destroyBlock(pos, true, this);
                this.blockHitEffects(server, blockHit.getLocation().x,
                        blockHit.getLocation().y, blockHit.getLocation().z);
                final double newSpeed = momentum / mass;
                if (newSpeed < MetalPhysics.minFlightMomentum()) {
                    this.toReturning();
                    return;
                }
                final Vec3 next = movement.normalize().scale(newSpeed);
                // 只跨出被切掉的这一格表面，避免一帧穿过多格
                this.setPos(blockHit.getLocation().x + next.x * 0.05D,
                        blockHit.getLocation().y + next.y * 0.05D,
                        blockHit.getLocation().z + next.z * 0.05D);
                this.setDeltaMovement(next);
                this.faceDirection(next);
                return;
            }
            // 切不动：弹回 + 火花 + 金属撞击声
            this.spark(server, blockHit.getLocation());
            server.playSound(null, pos, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 0.55F, 1.2F);
            this.toReturning();
            return;
        }

        this.setPos(to.x, to.y, to.z);
        this.setDeltaMovement(movement);
        this.faceDirection(movement);

        // 拖尾：飞行中留一串电火花，远处也看得见片往哪儿飞
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                this.getX(), this.getY(), this.getZ(), 2, 0.06D, 0.06D, 0.06D, 0.01D);

        if (this.stateTicks > FLY_TIMEOUT) {
            this.toReturning();
        }
    }

    /**
     * 自动索敌：持续扑向目标；撞击后悬停冷却，冷却结束继续攻击，直到目标死亡。
     * 冷却由熟练度缩短（见 {@link MetalActions#autoHitCooldown(Player)}）。
     */
    private void tickAuto(final ServerLevel server, final Player owner) {
        final Entity target = this.trackId >= 0 ? server.getEntity(this.trackId) : null;
        if (target == null || !target.isAlive() || target == owner) {
            this.toReturning();
            return;
        }
        final Vec3 aimPoint = target.getBoundingBox().getCenter();

        // 撞击后的引导冷却：悬停并面向目标
        if (this.autoCooldown > 0) {
            this.autoCooldown--;
            this.setDeltaMovement(Vec3.ZERO);
            this.faceDirection(aimPoint.subtract(this.position()));
            return;
        }

        final Vec3 delta = aimPoint.subtract(this.position());
        final double distance = delta.length();
        if (distance < 0.06D) {
            this.autoCooldown = MetalActions.autoHitCooldown(owner);
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        final double speed = MetalPhysics.nominalSpeed(this.morph());
        final Vec3 step = delta.normalize().scale(Math.min(speed, distance));
        final Vec3 from = this.position();
        final Vec3 to = from.add(step);

        final EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(server, this, from, to,
                this.getBoundingBox().expandTowards(step).inflate(0.4D),
                candidate -> candidate instanceof LivingEntity && candidate != owner && candidate.isAlive());
        if (entityHit != null) {
            if (entityHit.getEntity() instanceof LivingEntity living) {
                this.damageLiving(server, owner, living, step, 1.0F);
            }
            this.autoCooldown = MetalActions.autoHitCooldown(owner);
            this.setDeltaMovement(Vec3.ZERO);
            this.faceDirection(aimPoint.subtract(this.position()));
            return;
        }

        final BlockHitResult blockHit = server.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) {
            final BlockPos pos = blockHit.getBlockPos();
            final BlockState state = server.getBlockState(pos);
            final double mass = MetalPhysics.mass(this.morph());
            double momentum = mass * step.length();
            final double cost = MetalPhysics.cutCost(server, pos, state);
            if (MetalPhysics.ownerMayBreak(owner) && MetalPhysics.canCut(server, pos, state)
                    && momentum >= cost) {
                momentum -= cost;
                server.destroyBlock(pos, true, this);
                this.blockHitEffects(server, blockHit.getLocation().x,
                        blockHit.getLocation().y, blockHit.getLocation().z);
                final double newSpeed = momentum / mass;
                if (newSpeed >= MetalPhysics.minFlightMomentum()) {
                    final Vec3 next = step.normalize().scale(newSpeed);
                    this.setPos(blockHit.getLocation().x + next.x * 0.05D,
                            blockHit.getLocation().y + next.y * 0.05D,
                            blockHit.getLocation().z + next.z * 0.05D);
                    this.setDeltaMovement(next);
                    this.faceDirection(next);
                } else {
                    this.setDeltaMovement(Vec3.ZERO);
                    this.faceDirection(delta);
                }
                return;
            }
            // 被挡住：贴在方块表面停住（切不动就不穿墙）
            final Vec3 stop = blockHit.getLocation().subtract(step.normalize().scale(0.05D));
            this.setPos(stop.x, stop.y, stop.z);
            this.setDeltaMovement(Vec3.ZERO);
            this.faceDirection(delta);
            return;
        }

        this.setPos(to.x, to.y, to.z);
        this.setDeltaMovement(step);
        this.faceDirection(step);
        if (this.tickCount % 5 == 0) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    this.getX(), this.getY(), this.getZ(), 2, 0.06D, 0.06D, 0.06D, 0.01D);
        }
    }

    /** 命中生物：按动量结算伤害与击退（见 {@link MetalPhysics}），随后回位。 */
    private void hit(final ServerLevel server, final Player owner, final Entity target, final Vec3 velocity) {
        if (target instanceof LivingEntity living) {
            this.damageLiving(server, owner, living, velocity, 1.0F);
        }
        this.toReturning();
    }

    /** 对活物结算一次动量伤害/击退；返回是否真的造成了伤害。 */
    private boolean damageLiving(final ServerLevel server, final Player owner,
                                 final LivingEntity living, final Vec3 velocity, final float factor) {
        final double scale = MetalPhysics.damageScale(velocity.length(), this.morph());
        final float amount = (float) Math.max(0.5D, this.damage * factor * scale);
        final boolean hurt = living.hurt(server.damageSources().thrown(this, owner), amount);
        if (hurt) {
            MetalPhysics.applyKnockback(living, velocity, this.morph());
            this.spark(server, living.getEyePosition());
            server.playSound(null, living.blockPosition(), SoundEvents.TRIDENT_HIT,
                    SoundSource.PLAYERS, 0.55F, 1.35F);
        }
        return hurt;
    }

    /** 切穿方块时的火花 + 金属声（方块本身的破碎音效/粒子由 destroyBlock 处理）。 */
    private void blockHitEffects(final ServerLevel server, final double x, final double y, final double z) {
        // 切穿：挥斩声 + 电火花（方块本身破碎音效由 destroyBlock 负责）
        server.playSound(null, new BlockPos(Mth.floor(x), Mth.floor(y), Mth.floor(z)),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.35F, 1.6F);
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 8, 0.15D, 0.15D, 0.15D, 0.05D);
    }

    private void tickReturning(final ServerLevel server, final Player owner) {
        final MetalState.State state = MetalState.of(owner);
        final double radius = state.formation ? 0.9D : MetalState.orbitRadius(this.morph());
        final double height = state.formation ? 0.9D : ORBIT_HEIGHT;
        final Vec3 target = orbitTarget(owner, radius, height);
        final Vec3 delta = target.subtract(this.position());
        final double distance = delta.length();
        if (distance < RETURN_SNAP || this.stateTicks > RETURN_TIMEOUT) {
            this.state = STATE_ORBIT;
            this.stateTicks = 0;
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        final Vec3 step = delta.normalize().scale(Math.min(FLY_SPEED, distance));
        final Vec3 from = this.position();
        final Vec3 to = from.add(step);
        // 返航不再无视实体：撞到活物一样按动量造成伤害与击退（同一目标 12 tick 冷却）
        final EntityHitResult returnHit = ProjectileUtil.getEntityHitResult(server, this, from, to,
                this.getBoundingBox().expandTowards(step).inflate(0.35D),
                candidate -> candidate instanceof LivingEntity && candidate != owner && candidate.isAlive()
                        && !(candidate.getId() == this.lastHitEntityId
                        && this.tickCount - this.lastHitTick < GUIDE_HIT_COOLDOWN));
        if (returnHit != null) {
            final LivingEntity living = (LivingEntity) returnHit.getEntity();
            this.lastHitEntityId = living.getId();
            this.lastHitTick = this.tickCount;
            this.damageLiving(server, owner, living, step, RETURN_HIT_FACTOR);
        }
        this.setDeltaMovement(step);
        this.setPos(to.x, to.y, to.z);
        this.faceDirection(step);
    }

    /** 悬浮点在主人身侧，按片序均分一圈。 */
    private Vec3 orbitTarget(final Player owner, final double radius, final double height) {
        final double angle = Math.toRadians(owner.getYRot() + this.orbitIndex * (360.0D / MetalControl.MAX_SHARDS));
        final double x = owner.getX() + Math.cos(angle) * radius;
        final double z = owner.getZ() + Math.sin(angle) * radius;
        return new Vec3(x, owner.getY() + height, z);
    }

    /**
     * 让片身长轴朝向给定方向（只设姿态，不做自转；静止时姿态保持不变）。
     * Minecraft 实体朝向约定：yaw=0 朝 +Z，yaw 增大朝 -X；pitch 正值为俯视。
     */
    private void faceDirection(final Vec3 dir) {
        final double length = dir.length();
        if (length < 1.0E-6D) {
            return;
        }
        final double horizontal = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        this.setYRot((float) (Mth.atan2(-dir.x, dir.z) * 180.0F / Math.PI));
        this.setXRot((float) (-Mth.atan2(dir.y, horizontal) * 180.0F / Math.PI));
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
