package net.ltdiamond.hei.item;

import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

/**
 * 云层工具。
 *
 * <p>原作里云层菇「硬如铁」，可打造用具，所以这里直接用铁级
 * （{@link Tiers#IRON}）而不另造一套 Tier：自定义 Tier 在缺少
 * {@code TierSortingRegistry} 登记时会让挖掘掉落判定变脆，收益不抵风险。</p>
 *
 * <p>与铁制工具的区别只有「轻」：攻速各快 0.3。这样既给了云层菌柄存在感，
 * 又不会凭空造出比铁更强的装备。</p>
 */
public final class YuncengTools {

    /** 相对铁制的攻速加成。 */
    public static final float LIGHT_ATTACK_SPEED = 0.3F;

    private YuncengTools() {
    }

    /** 云层刀。 */
    public static final class Knife extends SwordItem {
        public Knife() {
            super(Tiers.IRON, 3, -2.4F + LIGHT_ATTACK_SPEED, new Item.Properties());
        }
    }

    /** 云层镐。 */
    public static final class Pick extends PickaxeItem {
        public Pick() {
            super(Tiers.IRON, 1, -2.8F + LIGHT_ATTACK_SPEED, new Item.Properties());
        }
    }

    /** 云层斧。 */
    public static final class Axe extends AxeItem {
        public Axe() {
            super(Tiers.IRON, 5.0F, -3.0F + LIGHT_ATTACK_SPEED, new Item.Properties());
        }
    }

    /** 云层锄。 */
    public static final class Hoe extends HoeItem {
        public Hoe() {
            super(Tiers.IRON, 0, -3.0F + LIGHT_ATTACK_SPEED, new Item.Properties());
        }
    }

    /** 云层铲。 */
    public static final class Shovel extends ShovelItem {
        public Shovel() {
            super(Tiers.IRON, 1.5F, -3.0F + LIGHT_ATTACK_SPEED, new Item.Properties());
        }
    }
}
