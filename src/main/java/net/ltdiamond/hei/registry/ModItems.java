package net.ltdiamond.hei.registry;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 物品注册表。
 *
 * <p>P1 的物件（灵石、风灵果、金属片、方寸盒……）在这里登记；
 * 命名统一用拼音，便于与原作名一一对应，例如 {@code fengling_fruit}。</p>
 */
public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HeiMod.MOD_ID);

    private ModItems() {
    }
}
