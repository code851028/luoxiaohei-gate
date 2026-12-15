package net.ltdiamond.hei.registry;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.item.CleansingItem;
import net.ltdiamond.hei.item.FangcunBoxItem;
import net.ltdiamond.hei.item.LingFoodItem;
import net.ltdiamond.hei.item.MetalShardItem;
import net.ltdiamond.hei.item.PollenBombItem;
import net.ltdiamond.hei.item.TimedEssenceItem;
import net.ltdiamond.hei.item.YuncengTools;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 物品注册表。
 *
 * <p>命名统一用拼音，与原作名一一对应：{@code fengling_grass}、{@code xuling_essence}……
 * 方块物品与方块同名；中间产物（精华、灵液等）单独登记。</p>
 */
public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HeiMod.MOD_ID);

    private static final List<RegistryObject<Item>> CREATIVE = new ArrayList<>();

    // ---- 方块物品：灵植 ----
    public static final RegistryObject<Item> KAIKOU_MUSHROOM = blockItem("kaikou_mushroom", ModBlocks.KAIKOU_MUSHROOM);
    public static final RegistryObject<Item> YUNCENG_MUSHROOM = blockItem("yunceng_mushroom", ModBlocks.YUNCENG_MUSHROOM);
    public static final RegistryObject<Item> FENGLING_GRASS = blockItem("fengling_grass", ModBlocks.FENGLING_GRASS);
    public static final RegistryObject<Item> FENGYU_GRASS = blockItem("fengyu_grass", ModBlocks.FENGYU_GRASS);
    public static final RegistryObject<Item> LINGXIN_GRASS = blockItem("lingxin_grass", ModBlocks.LINGXIN_GRASS);
    public static final RegistryObject<Item> LUAN_GRASS = blockItem("luan_grass", ModBlocks.LUAN_GRASS);
    public static final RegistryObject<Item> XULING_GRASS = blockItem("xuling_grass", ModBlocks.XULING_GRASS);
    public static final RegistryObject<Item> BAOJU = blockItem("baoju", ModBlocks.BAOJU);

    // ---- 灵质空间方块 ----
    public static final RegistryObject<Item> VOID_BLOCK = blockItem("void_block", ModBlocks.VOID_BLOCK);
    public static final RegistryObject<Item> VOID_FLOOR = blockItem("void_floor", ModBlocks.VOID_FLOOR);
    public static final RegistryObject<Item> SPACE_BARRIER = blockItem("space_barrier", ModBlocks.SPACE_BARRIER);

    // ---- 材料与产物 ----
    /** 金属片：金系操控的实体。 */
    public static final RegistryObject<Item> METAL_SHARD =
            tool("metal_shard", () -> new MetalShardItem(new Item.Properties().stacksTo(8)));
    /** 云层菌柄：云层菇的产物，可做工具。 */
    public static final RegistryObject<Item> YUNCENG_STEM = item("yunceng_stem");
    /** 风灵果：风灵草引出的灵果。 */
    public static final RegistryObject<Item> WIND_SPIRIT_FRUIT = lingFood("wind_spirit_fruit", 1, 0.1F, 15.0F, null, 0);
    /** 虚灵草精华：三日内有效。 */
    public static final RegistryObject<Item> XULING_ESSENCE = timed("xuling_essence");
    /** 枯萎精华：过期后的残渣，只能做肥料。 */
    public static final RegistryObject<Item> WITHERED_ESSENCE = item("withered_essence");
    /** 灵液：开扩仪式的材料。 */
    public static final RegistryObject<Item> LINGYE = item("lingye");
    /** 花粉囊：爆菊的采集产物。 */
    public static final RegistryObject<Item> POLLEN_SAC = item("pollen_sac");
    /** 花粉弹：投掷后形成喷嚏云。 */
    public static final RegistryObject<Item> POLLEN_BOMB =
            ITEMS.register("pollen_bomb", () -> new PollenBombItem(new Item.Properties()));
    /** 吠皮：吠皮果的果皮，可做染料。 */
    public static final RegistryObject<Item> FEIPI = item("feipi");
    /** 吠皮果：可食用。 */
    public static final RegistryObject<Item> FEIPI_FRUIT = food("feipi_fruit", 3, 0.3F);
    /** 青灵果：可食用，微含灵。 */
    public static final RegistryObject<Item> QINGLING_FRUIT = lingFood("qingling_fruit", 2, 0.2F, 5.0F, null, 0);
    /** 清肠散：解毒。 */
    public static final RegistryObject<Item> QINGCHANG_POWDER = cleansing("qingchang_powder");
    /** 鸾羽符：缓降。 */
    public static final RegistryObject<Item> LUAN_CHARM = item("luan_charm");
    /** 青灵酒：微醺，回一点灵。 */
    public static final RegistryObject<Item> QINGLING_WINE = lingFood("qingling_wine", 1, 0.1F, 10.0F, MobEffects.CONFUSION, 100);
    /** 方寸盒：方形白色空间的收纳法器。 */
    public static final RegistryObject<Item> FANGCUN_BOX = tool("fangcun_box", () -> new FangcunBoxItem(new Item.Properties()));

    // ---- 云层工具：铁级，攻速略快（见 YuncengTools） ----
    public static final RegistryObject<Item> YUNCENG_KNIFE =
            tool("yunceng_knife", YuncengTools.Knife::new);
    public static final RegistryObject<Item> YUNCENG_PICK =
            tool("yunceng_pick", YuncengTools.Pick::new);
    public static final RegistryObject<Item> YUNCENG_AXE =
            tool("yunceng_axe", YuncengTools.Axe::new);
    public static final RegistryObject<Item> YUNCENG_HOE =
            tool("yunceng_hoe", YuncengTools.Hoe::new);
    public static final RegistryObject<Item> YUNCENG_SHOVEL =
            tool("yunceng_shovel", YuncengTools.Shovel::new);

    static {
        // 直接登记、没走 item() 快捷方式的物品要自己进创造标签页
        CREATIVE.add(POLLEN_BOMB);
    }

    private ModItems() {
    }

    /** 创造模式标签页用：所有已登记物品。 */
    public static List<RegistryObject<Item>> creativeItems() {
        return Collections.unmodifiableList(CREATIVE);
    }

    private static RegistryObject<Item> item(final String name) {
        final RegistryObject<Item> object = ITEMS.register(name, () -> new Item(new Item.Properties()));
        CREATIVE.add(object);
        return object;
    }

    /** 工具类物品：自己造实例，只需给一个工厂。 */
    private static RegistryObject<Item> tool(final String name, final java.util.function.Supplier<Item> factory) {
        final RegistryObject<Item> object = ITEMS.register(name, factory);
        CREATIVE.add(object);
        return object;
    }

    private static RegistryObject<Item> food(final String name, final int nutrition, final float saturation) {
        final RegistryObject<Item> object = ITEMS.register(name, () -> new Item(
                new Item.Properties().food(new FoodProperties.Builder()
                        .nutrition(nutrition)
                        .saturationMod(saturation)
                        .build())));
        CREATIVE.add(object);
        return object;
    }

    private static RegistryObject<Item> lingFood(final String name, final int nutrition, final float saturation,
                                                 final float ling, @javax.annotation.Nullable final MobEffect effect,
                                                 final int effectTicks) {
        final RegistryObject<Item> object = ITEMS.register(name, () -> new LingFoodItem(
                new Item.Properties().food(new FoodProperties.Builder()
                        .nutrition(nutrition)
                        .saturationMod(saturation)
                        .build()),
                ling, effect, effectTicks));
        CREATIVE.add(object);
        return object;
    }

    private static RegistryObject<Item> timed(final String name) {
        final RegistryObject<Item> object = ITEMS.register(name, () -> new TimedEssenceItem(new Item.Properties()));
        CREATIVE.add(object);
        return object;
    }

    private static RegistryObject<Item> cleansing(final String name) {
        final RegistryObject<Item> object = ITEMS.register(name, () -> new CleansingItem(new Item.Properties()));
        CREATIVE.add(object);
        return object;
    }

    private static RegistryObject<Item> blockItem(final String name,
                                                  final RegistryObject<? extends net.minecraft.world.level.block.Block> block) {
        final RegistryObject<Item> object = ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        CREATIVE.add(object);
        return object;
    }
}
