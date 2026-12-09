package net.ltdiamond.hei.registry;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.block.HeiPlantBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 方块注册表。
 *
 * <p>P1 先登记 8 种灵植；灵脉矿、空境、空间壁垒等随后。</p>
 */
public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, HeiMod.MOD_ID);

    /** 开口菇：洞穴里，吃了腹泻。 */
    public static final RegistryObject<Block> KAIKOU_MUSHROOM = plant("kaikou_mushroom");
    /** 云层菇：高海拔，硬如铁。 */
    public static final RegistryObject<Block> YUNCENG_MUSHROOM = plant("yunceng_mushroom");
    /** 风灵草：蓝色球果，能引出灵。 */
    public static final RegistryObject<Block> FENGLING_GRASS = plant("fengling_grass");
    /** 凤羽草：装饰与染料。 */
    public static final RegistryObject<Block> FENGYU_GRASS = plant("fengyu_grass");
    /** 灵心草：不腐，炼丹稳定剂。 */
    public static final RegistryObject<Block> LINGXIN_GRASS = plant("lingxin_grass");
    /** 鸾草：湿地，缓降符原料。 */
    public static final RegistryObject<Block> LUAN_GRASS = plant("luan_grass");
    /** 虚灵草：稀有，精华三日内有效。 */
    public static final RegistryObject<Block> XULING_GRASS = plant("xuling_grass");
    /** 爆菊：触碰爆花粉。 */
    public static final RegistryObject<Block> BAOJU = plant("baoju");

    private ModBlocks() {
    }

    private static RegistryObject<Block> plant(final String name) {
        return BLOCKS.register(name, () -> new HeiPlantBlock(
                BlockBehaviour.Properties.copy(Blocks.GRASS)
                        .noCollission()
                        .instabreak()
                        .sound(SoundType.GRASS)
        ));
    }
}
