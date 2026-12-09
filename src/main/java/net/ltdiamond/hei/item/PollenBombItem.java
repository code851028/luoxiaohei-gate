package net.ltdiamond.hei.item;

import net.ltdiamond.hei.entity.PollenBombEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * 花粉弹：右键投出。
 *
 * <p>投射速度比雪球稍慢（1.5 而不是 1.5F 的箭速），方便近身控场；
 * 落地后的效果交给 {@link PollenBombEntity}。</p>
 */
public class PollenBombItem extends Item {

    /** 初速度。 */
    public static final float VELOCITY = 1.35F;
    /** 出手散布。 */
    public static final float INACCURACY = 0.8F;

    public PollenBombItem(final Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand) {
        final ItemStack stack = player.getItemInHand(hand);
        player.playSound(SoundEvents.SNOWBALL_THROW, 0.5F,
                0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!level.isClientSide) {
            final PollenBombEntity bomb = new PollenBombEntity(level, player);
            bomb.setItem(stack);
            bomb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, VELOCITY, INACCURACY);
            level.addFreshEntity(bomb);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public UseAnim getUseAnimation(final ItemStack stack) {
        return UseAnim.NONE;
    }
}
