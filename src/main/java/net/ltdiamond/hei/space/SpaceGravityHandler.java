package net.ltdiamond.hei.space;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 在灵质空间里应用空间主人的重力规则。
 *
 * <p>M1 只做「强度」：正常 / 低重力 / 零重力 / 高重力。
 * 零重力用 {@code setNoGravity} 实现，离开维度时自动恢复。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpaceGravityHandler {

    /** 被我们设成无重力的玩家，离开时要复位。 */
    private static final Set<UUID> NO_GRAVITY = new HashSet<>();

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
            return;
        }
        final SpiritSpaceData data = SpiritSpaceData.get(player.server.overworld());
        final UUID owner = data.ownerOfSlot(slot).orElse(null);
        if (owner == null) {
            return;
        }

        final SpaceGravity gravity = data.gravityOf(owner);
        switch (gravity) {
            case ZERO -> {
                player.setNoGravity(true);
                NO_GRAVITY.add(id);
                player.fallDistance = 0.0F;
            }
            case LOW -> {
                player.setNoGravity(false);
                NO_GRAVITY.remove(id);
                if (player.getDeltaMovement().y < 0.0D) {
                    player.push(0.0D, gravity.lift(), 0.0D);
                }
            }
            case HIGH -> {
                player.setNoGravity(false);
                NO_GRAVITY.remove(id);
                if (player.getDeltaMovement().y > -1.5D) {
                    player.push(0.0D, gravity.lift(), 0.0D);
                }
            }
            default -> {
                player.setNoGravity(false);
                NO_GRAVITY.remove(id);
            }
        }
    }
}
