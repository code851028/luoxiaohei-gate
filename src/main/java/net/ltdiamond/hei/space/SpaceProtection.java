package net.ltdiamond.hei.space;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 灵质空间的保护。
 *
 * <p>规则：</p>
 * <ul>
 *     <li>只有该格子所属的玩家可以破坏/放置方块；</li>
 *     <li>只能在自己的可建造范围内动手（格子中心 ±256）。</li>
 * </ul>
 *
 * <p>以后做「访客白名单」时，在这里加一条判断即可。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpaceProtection {

    private SpaceProtection() {
    }

    @SubscribeEvent
    public static void onBreak(final BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !isSpace(level)) {
            return;
        }
        if (!(event.getPlayer() instanceof ServerPlayer player) || !mayEdit(level, player, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(final BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !isSpace(level)) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !mayEdit(level, player, event.getPos())) {
            event.setCanceled(true);
        }
    }

    private static boolean isSpace(final ServerLevel level) {
        return level.dimension().equals(SpiritSpace.DIMENSION);
    }

    /** 玩家是否有权编辑该位置。 */
    public static boolean mayEdit(final ServerLevel level, final ServerPlayer player, final BlockPos pos) {
        if (!SpiritSpace.inBuildableArea(pos)) {
            return false;
        }
        final int slot = SpiritSpace.slotAt(pos);
        if (slot < 0) {
            return false;
        }
        final SpiritSpaceData data = SpiritSpaceData.get(level.getServer().overworld());
        final java.util.UUID self = player.getUUID();
        return data.ownerOfSlot(slot)
                .map(owner -> owner.equals(self) || data.isVisitor(owner, self))
                .orElse(false);
    }
}
