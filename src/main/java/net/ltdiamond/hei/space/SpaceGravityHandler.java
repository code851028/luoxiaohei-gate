package net.ltdiamond.hei.space;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 在灵质空间里应用空间主人的重力规则。
 *
 * <p>两维规则：</p>
 * <ul>
 *     <li>强度 {@link SpaceGravity}：低 / 正常 / 高 / 零；</li>
 *     <li>方向 {@link SpaceGravityDirection}：下 / 上 / 四向。</li>
 * </ul>
 *
 * <p>方向不是向下（或零重力）时，用 {@code setNoGravity} 取消原版重力，
 * 再按方向逐 tick 施加拉力；离开维度时复位。当前作用于玩家。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpaceGravityHandler {

    /** 被我们设成无重力的玩家，离开时要复位。 */
    private static final Set<UUID> NO_GRAVITY = new HashSet<>();

    /** 非向下 / 非正常重力时沿方向施加的加速度（格/tick²）。 */
    private static final double PULL_LOW = 0.04D;
    private static final double PULL_NORMAL = 0.07D;
    private static final double PULL_HIGH = 0.11D;

    private SpaceGravityHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(final TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        final UUID id = player.getUUID();

        if (!player.level().dimension().equals(SpiritSpace.DIMENSION)) {
            if (NO_GRAVITY.remove(id)) {
                player.setNoGravity(false);
            }
            return;
        }

        final int slot = SpiritSpace.slotAt(player.blockPosition());
        if (slot < 0) {
            reset(player, id);
            return;
        }
        final SpiritSpaceData data = SpiritSpaceData.get(player.server.overworld());
        final UUID owner = data.ownerOfSlot(slot).orElse(null);
        if (owner == null) {
            reset(player, id);
            return;
        }

        final SpaceGravity gravity = data.gravityOf(owner);
        final SpaceGravityDirection direction = data.directionOf(owner);

        if (gravity == SpaceGravity.ZERO) {
            player.setNoGravity(true);
            NO_GRAVITY.add(id);
            player.fallDistance = 0.0F;
            return;
        }

        if (direction != SpaceGravityDirection.DOWN) {
            // 非向下：取消原版重力，沿方向拉
            player.setNoGravity(true);
            NO_GRAVITY.add(id);
            player.fallDistance = 0.0F;
            final Vec3 pull = direction.vector().scale(pullOf(gravity));
            player.push(pull.x, pull.y, pull.z);
            return;
        }

        // 方向向下：沿用原版重力，只调强度
        reset(player, id);
        switch (gravity) {
            case LOW -> {
                if (player.getDeltaMovement().y < 0.0D) {
                    player.push(0.0D, gravity.lift(), 0.0D);
                }
            }
            case HIGH -> {
                if (player.getDeltaMovement().y > -1.5D) {
                    player.push(0.0D, gravity.lift(), 0.0D);
                }
            }
            default -> {
                // 正常重力：什么都不用做
            }
        }
    }

    private static double pullOf(final SpaceGravity gravity) {
        if (gravity == SpaceGravity.LOW) {
            return PULL_LOW;
        }
        if (gravity == SpaceGravity.HIGH) {
            return PULL_HIGH;
        }
        return PULL_NORMAL;
    }

    private static void reset(final ServerPlayer player, final UUID id) {
        if (NO_GRAVITY.remove(id)) {
            player.setNoGravity(false);
        }
    }
}
