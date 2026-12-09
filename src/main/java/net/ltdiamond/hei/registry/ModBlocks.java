package net.ltdiamond.hei.registry;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 方块注册表。
 *
 * <p>灵草、灵脉矿、空境方块、空间壁垒、方寸盒……都从这里登记。
 * 需要方块物品的，在 {@link ModItems} 中配套注册 {@code BlockItem}。</p>
 */
public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, HeiMod.MOD_ID);

    private ModBlocks() {
    }
}
