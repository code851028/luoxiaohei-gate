package net.ltdiamond.hei.item;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.config.HeiTuning;
import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.ling.LingEvents;
import net.ltdiamond.hei.ling.YulingLing;
import net.ltdiamond.hei.metal.MetalActions;
import net.ltdiamond.hei.metal.MetalControl;
import net.ltdiamond.hei.metal.MetalShardEntity;
import net.ltdiamond.hei.metal.MetalShards;
import net.ltdiamond.hei.work.Element;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 金属片（物品形态）。
 *
 * <p>金系的操控逻辑全部挂在右键上，不占额外键位：</p>
 * <ul>
 *     <li><b>右键</b>：把手里这一片「收进阵里」，变成环绕自身的实体金属片；</li>
 *     <li><b>潜行 + 右键</b>：把已经悬浮的金属片全部朝视线方向射出。</li>
 * </ul>
 *
 * <p>这样金系的「操作」就是「攒片 → 出手」，与其它系的「选做功 → 按键」区分开，
 * 也符合原作里金属片是随身带的东西而不是技能。</p>
 */
public class MetalShardItem extends Item {

    public MetalShardItem(final Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand) {
        final ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }

        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        if (ling == null) {
            return InteractionResultHolder.pass(stack);
        }
        if (!(ling instanceof YulingLing yuling) || yuling.getElement() != Element.METAL) {
            player.displayClientMessage(Component.translatable("metal.hei.not_metal"), true);
            return InteractionResultHolder.fail(stack);
        }

        final List<MetalShardEntity> shards = MetalShards.ownedBy(player);

        // 潜行：全部射出（与 J 键效果相同，保留物品操作习惯）
        if (player.isShiftKeyDown()) {
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                MetalActions.launchAll(serverPlayer, ling);
            }
            return InteractionResultHolder.success(stack);
        }

        // 普通右键：收一片入阵
        final int max = MetalControl.maxShards(ling.getRadius());
        if (shards.size() >= max) {
            player.displayClientMessage(Component.translatable("metal.hei.full", max), true);
            return InteractionResultHolder.fail(stack);
        }

        // 收片入阵也是一次御灵做功：消耗灵力（创造模式不扣）
        if (!player.getAbilities().instabuild) {
            final double cost = HeiTuning.d(HeiConfig.COMMON.metalCollectCostPerShard, 0.8D);
            if (ling.getLing() < cost) {
                player.displayClientMessage(Component.translatable("metal.hei.no_ling"), true);
                return InteractionResultHolder.fail(stack);
            }
            ling.setLing(ling.getLing() - (float) cost);
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                LingEvents.syncTo(serverPlayer);
            }
        }
        final MetalShardEntity shard = new MetalShardEntity(level, player, MetalShards.nextIndex(shards));
        shard.setDamage(MetalShards.damageFor(ling));
        level.addFreshEntity(shard);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        ling.addMastery(MetalControl.MASTERY_KEY, 0.2F);
        return InteractionResultHolder.success(stack);
    }
}
