package net.ltdiamond.hei.item;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.config.HeiTuning;
import net.ltdiamond.hei.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 虚灵草精华：三日内有效，过期变成枯萎精华。
 *
 * <p>原作：虚灵草的灵可以保存，但本体容易变质，最好在提取的三日内使用。
 * 这里用物品 NBT 记录「提取时刻」，到期在背包里自动转化。</p>
 */
public class TimedEssenceItem extends Item {

    private static final String CREATED = "hei_created";

    public TimedEssenceItem(final Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(final ItemStack stack, final Level level, final Entity entity,
                              final int slot, final boolean selected) {
        if (level.isClientSide) {
            return;
        }
        final CompoundTag tag = stack.getOrCreateTag();
        final long now = level.getGameTime();
        if (!tag.contains(CREATED)) {
            tag.putLong(CREATED, now);
            return;
        }
        final long shelf = HeiTuning.i(HeiConfig.COMMON.xulingShelfLifeTicks, 72000);
        if (now - tag.getLong(CREATED) <= shelf) {
            return;
        }

        final ItemStack withered = new ItemStack(ModItems.WITHERED_ESSENCE.get(), stack.getCount());
        if (entity instanceof Player player) {
            player.getInventory().setItem(slot, withered);
        } else {
            stack.setCount(0);
        }
    }
}
