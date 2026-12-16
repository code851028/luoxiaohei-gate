package net.ltdiamond.hei.metal;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.config.HeiTuning;
import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.ling.LingEvents;
import net.ltdiamond.hei.ling.YulingLing;
import net.ltdiamond.hei.work.Element;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 金系键位对应的服务端动作。
 *
 * <p>所有键位都是<b>学习解锁式</b>：按 {@link MetalControlMode#unlocked(ILing)} 判断熟练度，
 * 未达到时只提示「尚未领悟」。客户端只发「按了哪个模式、按下还是松开」，
 * 一切校验与执行都在这里。</p>
 */
public final class MetalActions {

    /** 追踪的最大距离（格）。 */
    public static final double TRACK_RANGE = 24.0D;
    /** 追踪的视野锥阈值（越大越严格）。 */
    public static final double TRACK_CONE = 0.9D;
    /** 编阵自动攻击的半径（格）。 */
    public static final double FORMATION_RANGE = 3.0D;
    /** 编阵自动攻击的伤害系数。 */
    public static final float FORMATION_DAMAGE = 0.6F;

    private MetalActions() {
    }

    /** 客户端按键入口。 */
    public static void handle(final ServerPlayer player, final int modeIndex, final boolean active) {
        final MetalControlMode[] modes = MetalControlMode.values();
        if (modeIndex < 0 || modeIndex >= modes.length) {
            return;
        }
        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        if (!(ling instanceof YulingLing yuling) || yuling.getElement() != Element.METAL) {
            message(player, "metal.hei.not_metal");
            return;
        }
        final MetalControlMode mode = modes[modeIndex];
        if (!mode.unlocked(ling)) {
            player.displayClientMessage(
                    Component.translatable("metal.hei.locked", (int) mode.masteryRequired()), true);
            return;
        }
        switch (mode) {
            case LAUNCH -> launchAll(player, ling);
            case RECALL -> recallAll(player);
            case GUIDE -> setGuiding(player, active);
            case FORMATION -> {
                if (active) {
                    toggleFormation(player);
                }
            }
            case MORPH -> {
                if (active) {
                    cycleMorph(player);
                }
            }
            case TRACK -> {
                if (active) {
                    lockTrack(player);
                }
            }
            case AUTO_TARGET -> {
                if (active) {
                    toggleAutoTarget(player);
                }
            }
        }
    }

    /** 发射全部金属片（会带上当前形态与追踪目标；消耗灵力并播放射出音效）。 */
    public static void launchAll(final ServerPlayer player, final ILing ling) {
        final List<MetalShardEntity> shards = MetalShards.ownedBy(player);
        if (shards.isEmpty()) {
            message(player, "metal.hei.no_shard");
            return;
        }
        // 控制金属片属于御灵做功：发射每片都要耗灵（创造模式同样消耗）
        final double cost = HeiTuning.d(HeiConfig.COMMON.metalLaunchCostPerShard, 0.8D) * shards.size();
        if (ling.getLing() < cost) {
            player.displayClientMessage(Component.translatable("metal.hei.no_ling",
                    String.format("%.1f", cost)), true);
            return;
        }
        ling.setLing(ling.getLing() - (float) cost);
        LingEvents.syncTo(player);
        final MetalState.State state = MetalState.of(player);
        final float damage = MetalShards.damageFor(ling) * MetalState.damageMultiplier(state.morph);
        final Vec3 direction = player.getLookAngle();
        final int targetId = state.trackId;
        for (final MetalShardEntity shard : shards) {
            shard.setDamage(damage);
            shard.setMorph(state.morph);
            shard.setTrackId(targetId);
            shard.launch(direction);
        }
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.45F, 1.5F);
        ling.addMastery(MetalControl.MASTERY_KEY, 0.15F);
    }

    /** 召回所有在外的金属片。 */
    public static void recallAll(final ServerPlayer player) {
        boolean any = false;
        for (final MetalShardEntity shard : MetalShards.ownedBy(player)) {
            if (shard.state() != MetalShardEntity.STATE_ORBIT) {
                any = true;
            }
            shard.recall();
        }
        if (any) {
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.4F, 1.4F);
        }
    }

    /** 按住 / 松开自由引导。 */
    public static void setGuiding(final ServerPlayer player, final boolean active) {
        final MetalState.State state = MetalState.of(player);
        if (state.guiding == active) {
            return;
        }
        state.guiding = active;
        for (final MetalShardEntity shard : MetalShards.ownedBy(player)) {
            if (active) {
                shard.setGuided();
            } else {
                shard.releaseGuided();
            }
        }
        message(player, active ? "metal.hei.guide_on" : "metal.hei.guide_off");
    }

    /** 编阵开关。 */
    public static void toggleFormation(final ServerPlayer player) {
        final MetalState.State state = MetalState.of(player);
        state.formation = !state.formation;
        message(player, state.formation ? "metal.hei.formation_on" : "metal.hei.formation_off");
    }

    /** 形态循环：剑 → 镖 → 盘。 */
    public static void cycleMorph(final ServerPlayer player) {
        final MetalState.State state = MetalState.of(player);
        state.morph = (state.morph + 1) % MetalState.MORPH_COUNT;
        for (final MetalShardEntity shard : MetalShards.ownedBy(player)) {
            shard.setMorph(state.morph);
        }
        message(player, MetalState.morphKey(state.morph));
    }

    /** 自动索敌开关：开启后指向的实体高亮，所有金属片自动扑上去直到目标死亡。 */
    public static void toggleAutoTarget(final ServerPlayer player) {
        final MetalState.State state = MetalState.of(player);
        state.autoTarget = !state.autoTarget;
        if (!state.autoTarget) {
            releaseAutoHighlight(player, state);
            for (final MetalShardEntity shard : MetalShards.ownedBy(player)) {
                shard.stopAuto();
            }
        }
        message(player, state.autoTarget ? "metal.hei.auto_on" : "metal.hei.auto_off");
    }

    /**
     * 每 tick 由 {@code MetalEvents} 调用：维护自动索敌目标、高亮，并指挥金属片持续攻击。
     *
     * <p>目标选择优先级：准星指向的活物（可随时换目标）→ 当前锁定目标（仍存活）→ 最近的敌人。</p>
     */
    public static void tickAutoTarget(final ServerPlayer player) {
        final MetalState.State state = MetalState.of(player);
        if (!state.autoTarget) {
            return;
        }
        if (!player.isAlive()) {
            stopAutoAttack(player, state);
            return;
        }
        Entity target = findPointedTarget(player);
        if (target == null && state.autoTargetId >= 0) {
            final Entity locked = player.level().getEntity(state.autoTargetId);
            if (locked != null && locked.isAlive() && locked.level() == player.level()) {
                target = locked;
            }
        }
        if (target == null) {
            target = findAutoTarget(player);
        }
        if (target == null) {
            stopAutoAttack(player, state);
            return;
        }
        final int newId = target.getId();
        if (newId != state.autoTargetId) {
            releaseAutoHighlight(player, state);
            state.autoTargetWasGlowing = target.hasGlowingTag();
            state.autoTargetId = newId;
            if (!state.autoTargetWasGlowing) {
                target.setGlowingTag(true);
            }
        }
        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        final float damage = ling == null ? 0.0F
                : MetalShards.damageFor(ling) * MetalState.damageMultiplier(state.morph);
        for (final MetalShardEntity shard : MetalShards.ownedBy(player)) {
            if (shard.state() == MetalShardEntity.STATE_GUIDED) {
                continue; // 玩家按住自由引导时让出手动控制
            }
            shard.startAuto();
            shard.retargetAuto(newId);
            shard.setMorph(state.morph);
            shard.setDamage(damage);
        }
    }

    /** 关掉自动攻击：清除高亮并让在外的片回位。 */
    private static void stopAutoAttack(final ServerPlayer player, final MetalState.State state) {
        releaseAutoHighlight(player, state);
        for (final MetalShardEntity shard : MetalShards.ownedBy(player)) {
            shard.stopAuto();
        }
    }

    /** 准星指向的活物（不限于 Enemy：指着的铁傀儡/动物也能锁定；排除创造/旁观玩家）。 */
    public static Entity findPointedTarget(final Player player) {
        final double range = HeiTuning.d(HeiConfig.COMMON.metalAutoTargetRange, 24.0D);
        final Vec3 eye = player.getEyePosition();
        final Vec3 end = eye.add(player.getLookAngle().scale(range));
        final AABB box = player.getBoundingBox().expandTowards(player.getLookAngle().scale(range)).inflate(1.0D);
        final EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end, box,
                entity -> entity instanceof LivingEntity && entity != player && entity.isAlive()
                        && !(entity instanceof Player other && (other.isCreative() || other.isSpectator())));
        return hit != null ? hit.getEntity() : null;
    }

    /** 清掉高亮（跨维度时到所有维度找一遍），并复位锁定状态。 */
    private static void releaseAutoHighlight(final ServerPlayer player, final MetalState.State state) {
        if (state.autoTargetId >= 0 && !state.autoTargetWasGlowing) {
            for (final ServerLevel level : player.server.getAllLevels()) {
                final Entity old = level.getEntity(state.autoTargetId);
                if (old != null) {
                    old.setGlowingTag(false);
                    break;
                }
            }
        }
        state.autoTargetId = -1;
        state.autoTargetWasGlowing = false;
    }

    /** 清理自动索敌高亮（退出、重生、关模式时调用）。 */
    public static void clearAutoTarget(final ServerPlayer player) {
        final MetalState.State state = MetalState.peek(player);
        if (state != null) {
            releaseAutoHighlight(player, state);
        }
    }

    /** 撞击后的引导冷却：基础 tick × (1 − 减免 × 熟练度/100)，最低 2 tick。 */
    public static int autoHitCooldown(final Player player) {
        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        final float mastery = ling == null ? 0.0F : ling.getMastery(MetalControl.MASTERY_KEY);
        final double base = HeiTuning.d(HeiConfig.COMMON.metalAutoHitCooldownTicks, 20.0D);
        final double reduction = HeiTuning.d(HeiConfig.COMMON.metalAutoHitCooldownMasteryReduction, 0.6D);
        final double factor = Math.max(0.1D,
                1.0D - reduction * Math.min(100.0F, Math.max(0.0F, mastery)) / 100.0D);
        return (int) Math.max(2.0D, Math.round(base * factor));
    }

    /**
     * 自动索敌兜底：先在搜索半径内找最近的敌对生物（{@code Enemy}），
     * 没有敌人时退而找最近的其他玩家（PvP）；不打被动动物。
     * 玩家准星指向的实体由 {@link #findPointedTarget} 优先决定。
     */
    public static Entity findAutoTarget(final Player player) {
        final double range = HeiTuning.d(HeiConfig.COMMON.metalAutoTargetRange, 24.0D);
        final double rangeSqr = range * range;
        LivingEntity bestEnemy = null;
        double bestEnemySqr = Double.MAX_VALUE;
        LivingEntity bestPlayer = null;
        double bestPlayerSqr = Double.MAX_VALUE;
        for (final LivingEntity candidate : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(range),
                entity -> entity != player && entity.isAlive()
                        && !(entity instanceof Player other && (other.isCreative() || other.isSpectator())))) {
            final double distanceSqr = candidate.distanceToSqr(player);
            if (distanceSqr > rangeSqr) {
                continue;
            }
            if (candidate instanceof net.minecraft.world.entity.monster.Enemy) {
                if (distanceSqr < bestEnemySqr) {
                    bestEnemySqr = distanceSqr;
                    bestEnemy = candidate;
                }
            } else if (candidate instanceof Player) {
                if (distanceSqr < bestPlayerSqr) {
                    bestPlayerSqr = distanceSqr;
                    bestPlayer = candidate;
                }
            }
        }
        return bestEnemy != null ? bestEnemy : bestPlayer;
    }

    /** 锁定准星前方的活物。 */
    public static void lockTrack(final ServerPlayer player) {
        final Entity target = findTrackTarget(player);
        if (target == null) {
            message(player, "metal.hei.no_target");
            return;
        }
        final MetalState.State state = MetalState.of(player);
        state.trackId = target.getId();
        message(player, "metal.hei.track_locked");
    }

    private static Entity findTrackTarget(final ServerPlayer player) {
        final Vec3 eye = player.getEyePosition();
        final Vec3 look = player.getLookAngle();
        final Entity[] best = {null};
        final double[] bestScore = {TRACK_RANGE};

        for (final Entity entity : player.level().getEntities(player,
                player.getBoundingBox().inflate(TRACK_RANGE))) {
            if (entity == player || !(entity instanceof LivingEntity) || !entity.isAlive()) {
                continue;
            }
            final Vec3 delta = entity.getBoundingBox().getCenter().subtract(eye);
            final double distance = delta.length();
            if (distance > TRACK_RANGE || distance < 1.0E-4D) {
                continue;
            }
            final double dot = delta.normalize().dot(look);
            if (dot < TRACK_CONE) {
                continue;
            }
            final double score = distance * (2.0D - dot);
            if (score < bestScore[0]) {
                bestScore[0] = score;
                best[0] = entity;
            }
        }
        return best[0];
    }

    private static void message(final ServerPlayer player, final String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }
}
