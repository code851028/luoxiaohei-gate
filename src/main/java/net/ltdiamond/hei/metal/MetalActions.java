package net.ltdiamond.hei.metal;

import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.ling.YulingLing;
import net.ltdiamond.hei.work.Element;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
        }
    }

    /** 发射全部金属片（会带上当前形态与追踪目标）。 */
    public static void launchAll(final ServerPlayer player, final ILing ling) {
        final List<MetalShardEntity> shards = MetalShards.ownedBy(player);
        if (shards.isEmpty()) {
            message(player, "metal.hei.no_shard");
            return;
        }
        final MetalState.State state = MetalState.of(player);
        final float damage = MetalShards.damageFor(ling) * MetalState.damageMultiplier(state.morph);
        final Vec3 direction = player.getLookAngle();
        for (final MetalShardEntity shard : shards) {
            shard.setDamage(damage);
            shard.setMorph(state.morph);
            shard.setTrackId(state.trackId);
            shard.launch(direction);
        }
        ling.addMastery(MetalControl.MASTERY_KEY, 0.15F);
    }

    /** 召回所有在外的金属片。 */
    public static void recallAll(final ServerPlayer player) {
        for (final MetalShardEntity shard : MetalShards.ownedBy(player)) {
            shard.recall();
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
