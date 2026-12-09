package net.ltdiamond.hei.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleMenuProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 方寸盒：右键打开盒内的「方寸」空间。
 *
 * <p>原作里它是收纳用的法器；这里先实现最核心的一条——<b>装东西</b>，
 * 而且装在物品自己身上（见 {@link FangcunBoxContainer}），不依赖方块。</p>
 *
 * <p>「困敌」（把活物关进方寸空间）留到有灵质空间维度支撑时再做，
 * 否则会出现「关进去出不来」的存档风险。</p>
 */
public class FangcunBoxItem extends Item {

    public FangcunBoxItem(final Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand) {
        final ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            // 每次打开都用盒子当前的 NBT 建一个新内胆：简单、无状态、不会串号
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, owner) -> new ChestMenu(MenuType.GENERIC_9x3, id, inventory,
                            new FangcunBoxContainer(stack), 3),
                    Component.translatable("container.hei.fangcun_box")));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
