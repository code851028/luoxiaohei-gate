package net.ltdiamond.hei.item;

import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * 回灵的食用品。
 *
 * <p>风灵果、青灵果、青灵酒都用它：吃完按 {@code ling} 恢复灵力，
 * 可附带一个状态（例如青灵酒的眩晕）。</p>
 */
public class LingFoodItem extends Item {

    private final float ling;
    @Nullable
    private final MobEffect effect;
    private final int effectTicks;

    public LingFoodItem(final Properties properties, final float ling,
                        @Nullable final MobEffect effect, final int effectTicks) {
        super(properties);
        this.ling = ling;
        this.effect = effect;
        this.effectTicks = effectTicks;
    }

    @Override
    public ItemStack finishUsingItem(final ItemStack stack, final Level level, final LivingEntity entity) {
        final ItemStack result = super.finishUsingItem(stack, level, entity);
        if (level.isClientSide || !(entity instanceof Player player)) {
            return result;
        }
        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        if (ling != null) {
            ling.setLing(ling.getLing() + this.ling);
        }
        if (this.effect != null) {
            player.addEffect(new MobEffectInstance(this.effect, this.effectTicks, 0));
        }
        return result;
    }
}
