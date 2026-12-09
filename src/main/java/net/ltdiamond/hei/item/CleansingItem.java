package net.ltdiamond.hei.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * 清肠散：清除身上的负面状态。
 *
 * <p>对应原作里「开口菇以泻排毒」的用法——直接吃开口菇会腹泻，
 * 但炼成清肠散就只剩解毒。</p>
 */
public class CleansingItem extends Item {

    public CleansingItem(final Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand) {
        final ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            final List<MobEffectInstance> toRemove = new ArrayList<>();
            for (final MobEffectInstance instance : player.getActiveEffects()) {
                if (instance.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                    toRemove.add(instance);
                }
            }
            toRemove.forEach(instance -> player.removeEffect(instance.getEffect()));
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
