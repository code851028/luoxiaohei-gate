package net.ltdiamond.hei.ling;

import net.ltdiamond.hei.effect.WorkVisuals;
import net.ltdiamond.hei.network.HeiNetwork;
import net.ltdiamond.hei.network.packet.PerceptionResultPacket;
import net.ltdiamond.hei.work.WorkCooldowns;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.PacketDistributor;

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
        final java.util.List<BlockPos> positions = new java.util.ArrayList<>();
        final java.util.List<Byte> categories = new java.util.ArrayList<>();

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

        sendBlockHighlights(player, tier, duration);

        if (player.level() instanceof ServerLevel level) {
            WorkVisuals.perceptionPulse(level, player.position(), radius);
        }

        player.displayClientMessage(
                Component.translatable("perception.hei.pulse", (int) radius, tier.name()),
                true);
        return true;
    }
}
