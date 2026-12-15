package net.ltdiamond.hei.space;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 在灵质空间里应用空间主人的重力规则（方向 + 强度）。
 *
 * <p>玩家在 MC 里是「客户端权威移动」，服务端单纯改 {@code deltaMovement} 不会让玩家动。
 * 所以：</p>
 * <ul>
 *     <li><b>方向向下</b>：改 Forge 的 {@code forge:entity_gravity} 属性
 *         （0.5×=0.04、1×=0.08、2×=0.16）。这个属性会同步给客户端，原版/Forge 的
 *         移动物理直接读取它，手感平滑；</li>
 *     <li><b>零重力</b>：属性置 0 并 {@code setNoGravity(true)}；</li>
 *     <li><b>非向下</b>：{@code setNoGravity(true)} 取消原版重力，然后每 tick 给本人客户端
 *         发一个 {@link ClientboundSetEntityMotionPacket}，让客户端按方向匀速移动。</li>
 * </ul>
 *
 * <p>离开空间、离开维度或规则恢复时，把属性和 noGravity 复位（只复位我们改过的）。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpaceGravityHandler {

    /** 原版默认重力。 */
    private static final double DEFAULT_GRAVITY = 0.08D;

    /** 被我们设成无重力的玩家，离开时要复位。 */
    private static final Set<UUID> NO_GRAVITY = new HashSet<>();
    /** 被我们改过重力属性的玩家，离开时要复位。 */
    private static final Map<UUID, Boolean> GRAVITY_OVERRIDE = new HashMap<>();

    private SpaceGravityHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(final TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (!player.level().dimension().equals(SpiritSpace.DIMENSION)) {
            reset(player);
            return;
        }
        final int slot = SpiritSpace.slotAt(player.blockPosition());
        if (slot < 0) {
            reset(player);
            return;
        }
        final SpiritSpaceData data = SpiritSpaceData.get(player.server.overworld());
        final UUID owner = data.ownerOfSlot(slot).orElse(null);
        if (owner == null) {
            reset(player);
            return;
        }
        apply(player, data.gravityOf(owner), data.directionOf(owner));
    }

    private static void apply(final ServerPlayer player,
                              final SpaceGravity gravity,
                              final SpaceGravityDirection direction) {
        if (gravity == SpaceGravity.ZERO) {
            setGravity(player, 0.0D);
            setNoGravity(player, true);
            player.fallDistance = 0.0F;
            return;
        }
        if (direction == SpaceGravityDirection.DOWN) {
            // 向下：交给 Forge 的重力属性（客户端物理也会读它）
            setGravity(player, gravityBase(gravity));
            setNoGravity(player, false);
            return;
        }
        // 非向下：取消原版重力，每 tick 把速度包发给本人客户端
        setGravity(player, DEFAULT_GRAVITY);
        setNoGravity(player, true);
        player.fallDistance = 0.0F;
        final Vec3 velocity = direction.vector().scale(gravityBase(gravity));
        player.setDeltaMovement(velocity);
        if (player.connection != null) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
    }

    private static double gravityBase(final SpaceGravity gravity) {
        if (gravity == SpaceGravity.LOW) {
            return 0.04D;
        }
        if (gravity == SpaceGravity.HIGH) {
            return 0.16D;
        }
        return DEFAULT_GRAVITY;
    }

    private static void setGravity(final ServerPlayer player, final double value) {
        final AttributeInstance attribute = player.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        if (attribute == null) {
            return;
        }
        if (Math.abs(attribute.getBaseValue() - value) < 1.0E-6D) {
            return;
        }
        attribute.setBaseValue(value);
        GRAVITY_OVERRIDE.put(player.getUUID(), Boolean.TRUE);
    }

    private static void setNoGravity(final ServerPlayer player, final boolean value) {
        if (player.isNoGravity() == value) {
            return;
        }
        player.setNoGravity(value);
        if (value) {
            NO_GRAVITY.add(player.getUUID());
        } else {
            NO_GRAVITY.remove(player.getUUID());
        }
    }

    private static void reset(final ServerPlayer player) {
        if (NO_GRAVITY.remove(player.getUUID())) {
            player.setNoGravity(false);
        }
        if (GRAVITY_OVERRIDE.remove(player.getUUID()) != null) {
            final AttributeInstance attribute = player.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
            if (attribute != null) {
                attribute.setBaseValue(DEFAULT_GRAVITY);
            }
        }
    }
}
