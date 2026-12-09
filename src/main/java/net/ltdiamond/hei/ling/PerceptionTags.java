package net.ltdiamond.hei.ling;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * 感知用的方块标签。
 *
 * <p>数据包可扩展：往 {@code hei:perception/ling_plants} 或
 * {@code hei:perception/spirit_veins} 里加方块，就会被感知高亮。</p>
 *
 * <p>P1 阶段先用原版方块占位（花、草、金/铁矿），等原作物件做完后
 * 替换成 {@code hei:} 自己的灵草与灵脉。</p>
 */
public final class PerceptionTags {

    /** 灵植：草木一类，感知里显示为绿色轮廓。 */
    public static final TagKey<Block> LING_PLANTS = TagKey.create(Registries.BLOCK,
            new ResourceLocation(HeiMod.MOD_ID, "perception/ling_plants"));

    /** 灵脉：含灵的矿脉，显示为金色轮廓。 */
    public static final TagKey<Block> SPIRIT_VEINS = TagKey.create(Registries.BLOCK,
            new ResourceLocation(HeiMod.MOD_ID, "perception/spirit_veins"));

    private PerceptionTags() {
    }
}
