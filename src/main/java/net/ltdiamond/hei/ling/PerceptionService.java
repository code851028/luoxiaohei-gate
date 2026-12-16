package net.ltdiamond.hei.ling;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.config.HeiTuning;
import net.ltdiamond.hei.effect.WorkVisuals;
import net.ltdiamond.hei.network.HeiNetwork;
import net.ltdiamond.hei.network.packet.PerceptionResultPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 感知的展开 / 收起。
 *
 * <p>基础感知是「体质」，一直生效；按 G 把感知范围「展开」后保持展开状态，
 * 持续把范围内的含灵之物点亮（生物带发光效果、灵植/灵脉发线框），再按一次 G 收起。</p>
 *
 * <p>代价：展开时一次性扣 {@link #COST} 点灵力，展开期间每秒扣
 * {@code perception.upkeepPerSecond}（默认 0.5）；灵力不够会中断。创造模式同样消耗。</p>
 */
public final class PerceptionService {

    /** 展开时一次性消耗的灵力。 */
    public static final float COST = 3.0F;

    /** 展开状态：(玩家 UUID → 上次刷新 tick)。 */
    private static final Map<UUID, Integer> ACTIVE = new HashMap<>();
    /** 刷新间隔（tick）。 */
    private static final int REFRESH_INTERVAL = 10;
    /** 每次刷新的发光/线框持续（tick），比刷新间隔长，避免闪烁。 */
    private static final int HIGHLIGHT_DURATION = 26;

    /** 方块扫描半径：清晰 8 格，分辨 12 格；模糊档不扫。 */
    private static final int CLEAR_SCAN = 8;
    private static final int RESOLVED_SCAN = 12;
    /** 单次最多高亮多少格，防止大范围扫描拖慢服务端。 */
    private static final int MAX_HIGHLIGHTS = 96;

    private PerceptionService() {
    }

    /** 扫描附近的灵植与灵脉，把结果发给客户端做线框高亮。 */
    private static void sendBlockHighlights(final ServerPlayer player, final Perception.Tier tier, final int duration) {
        if (tier == Perception.Tier.VAGUE) {
            return;
        }
        final int radius = tier == Perception.Tier.CLEAR ? CLEAR_SCAN : RESOLVED_SCAN;
        final BlockPos center = player.blockPosition();
        final List<BlockPos> positions = new ArrayList<>();
        final List<Byte> categories = new ArrayList<>();

        for (final BlockPos pos : BlockPos.betweenClosed(
                center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            if (positions.size() >= MAX_HIGHLIGHTS) {
                break;
            }
            if (pos.distSqr(center) > (double) radius * radius) {
                continue;
            }
            final BlockState state = player.serverLevel().getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            if (state.is(PerceptionTags.LING_PLANTS)) {
                positions.add(pos.immutable());
                categories.add((byte) 0);
            } else if (state.is(PerceptionTags.SPIRIT_VEINS)) {
                positions.add(pos.immutable());
                categories.add((byte) 1);
            }
        }

        if (positions.isEmpty()) {
            return;
        }
        final byte[] cats = new byte[categories.size()];
        for (int i = 0; i < cats.length; i++) {
            cats[i] = categories.get(i);
        }
        HeiNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new PerceptionResultPacket(tier.ordinal(), duration, positions, cats));
    }

    /** 按 G：切换展开 / 收起。 */
    public static boolean toggle(final ServerPlayer player) {
        if (ACTIVE.containsKey(player.getUUID())) {
            deactivate(player);
            player.displayClientMessage(Component.translatable("perception.hei.cancelled"), true);
            return false;
        }
        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        if (ling == null) {
            return false;
        }
        if (ling.getLing() < COST) {
            player.displayClientMessage(Component.translatable("perception.hei.noling"), true);
            return false;
        }

        ling.setLing(ling.getLing() - COST);
        LingEvents.syncTo(player);
        ACTIVE.put(player.getUUID(), player.tickCount);
        refresh(player, ling);

        final float radius = Perception.radius(ling, player);
        if (player.level() instanceof ServerLevel level) {
            WorkVisuals.perceptionPulse(level, player.position(), radius);
        }
        player.displayClientMessage(
                Component.translatable("perception.hei.pulse",
                        (int) radius,
                        Perception.tier(Perception.precision(ling, player)).name()),
                true);
        return true;
    }

    /** 每 tick 由 {@code LingEvents} 驱动：每秒扣维持灵力，定期刷新发光/线框。 */
    public static void tick(final ServerPlayer player) {
        if (!ACTIVE.containsKey(player.getUUID())) {
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            deactivate(player);
            return;
        }
        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        if (ling == null) {
            deactivate(player);
            return;
        }
        if (player.tickCount % 20 == 0) {
            final double upkeep = HeiTuning.d(HeiConfig.COMMON.perceptionUpkeepPerSecond, 0.5D);
            if (ling.getLing() < upkeep) {
                ling.setLing(0.0F);
                LingEvents.syncTo(player);
                player.displayClientMessage(Component.translatable("perception.hei.out_of_ling"), true);
                deactivate(player);
                return;
            }
            ling.setLing(ling.getLing() - (float) upkeep);
            LingEvents.syncTo(player);
        }
        if (player.tickCount % REFRESH_INTERVAL == 0) {
            refresh(player, ling);
        }
    }

    /** 刷新一次：范围内活物挂发光效果 + 扫描灵植/灵脉并让客户端续期。 */
    private static void refresh(final ServerPlayer player, final ILing ling) {
        final float radius = Perception.radius(ling, player);
        final Perception.Tier tier = Perception.tier(Perception.precision(ling, player));
        final AABB area = player.getBoundingBox().inflate(radius);
        for (final Entity entity : player.level().getEntities(player, area, Entity::isAlive)) {
            if (entity == player || !(entity instanceof LivingEntity living)) {
                continue;
            }
            living.addEffect(new MobEffectInstance(MobEffects.GLOWING, HIGHLIGHT_DURATION, 0, false, false));
        }
        sendBlockHighlights(player, tier, HIGHLIGHT_DURATION);
    }

    /** 收起感知：通知客户端清掉方块线框；实体发光会在 26 tick 内自然消退。 */
    public static void deactivate(final ServerPlayer player) {
        if (ACTIVE.remove(player.getUUID()) == null) {
            return;
        }
        HeiNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new PerceptionResultPacket(0, 0, List.of(), new byte[0]));
    }

    /** 退出时直接清状态（无需发包）。 */
    public static void forget(final UUID playerId) {
        ACTIVE.remove(playerId);
    }
}
