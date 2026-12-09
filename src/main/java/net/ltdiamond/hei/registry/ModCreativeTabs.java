package net.ltdiamond.hei.registry;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * 创造模式物品栏。
 *
 * <p>P1 阶段只有主标签；物件注册后在此挂载。</p>
 */
public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, HeiMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.hei.main"))
                    .icon(() -> new ItemStack(Items.AMETHYST_SHARD))
                    // P1：物件注册后在此追加
                    .displayItems((params, output) -> ModItems.creativeItems()
                            .forEach(item -> output.accept(item.get())))
                    .build());

    private ModCreativeTabs() {
    }
}
