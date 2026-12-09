package net.ltdiamond.hei.block;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.registry.ModBlocks;
import net.ltdiamond.hei.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 灵植的采集规则。
 *
 * <p>不同灵草的产出与门槛不同：</p>
 * <ul>
 *     <li><b>风灵草</b>：灵力上限 ≥ 100 才能引出灵果，否则「灵在掌中，却引不动」；</li>
 *     <li><b>虚灵草</b>：产出会变质的精华；</li>
 *     <li><b>云层菇</b>：产出菌柄（做工具的材料）；</li>
 *     <li><b>爆菊</b>：产出花粉囊。</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlantHarvest {

    /** 采集风灵草所需的灵力上限。 */
    public static final float FENGLING_THRESHOLD = 100.0F;

    private PlantHarvest() {
    }

    @SubscribeEvent
    public static void onBreak(final BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        final BlockPos pos = event.getPos();
        final BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof HeiPlantBlock)) {
            return;
        }

        event.setCanceled(true);
        level.removeBlock(pos, false);

        if (player.isCreative()) {
            return;
        }

        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        final Block block = state.getBlock();

        if (block == ModBlocks.FENGLING_GRASS.get()) {
            if (ling == null || ling.getMaxLing() < FENGLING_THRESHOLD) {
                player.displayClientMessage(Component.translatable("harvest.hei.fengling_low"), true);
                return;
            }
            drop(level, pos, ModItems.WIND_SPIRIT_FRUIT.get(), 1 + level.random.nextInt(2));
            return;
        }
        if (block == ModBlocks.XULING_GRASS.get()) {
            drop(level, pos, ModItems.XULING_ESSENCE.get(), 1);
            return;
        }
        if (block == ModBlocks.YUNCENG_MUSHROOM.get()) {
            drop(level, pos, ModItems.YUNCENG_STEM.get(), 2 + level.random.nextInt(3));
            return;
        }
        if (block == ModBlocks.BAOJU.get()) {
            drop(level, pos, ModItems.POLLEN_SAC.get(), 1 + level.random.nextInt(2));
            return;
        }
        if (block == ModBlocks.LUAN_GRASS.get()) {
            drop(level, pos, ModItems.LUAN_GRASS.get(), 1 + level.random.nextInt(3));
            return;
        }
        if (block == ModBlocks.KAIKOU_MUSHROOM.get()) {
            drop(level, pos, ModItems.KAIKOU_MUSHROOM.get(), 1 + level.random.nextInt(2));
            return;
        }
        // 其余灵植直接掉自己
        drop(level, pos, state.getBlock().asItem(), 1);
    }

    private static void drop(final ServerLevel level, final BlockPos pos,
                             final net.minecraft.world.item.Item item, final int count) {
        if (count > 0) {
            Block.popResource(level, pos, new ItemStack(item, count));
        }
    }
}
