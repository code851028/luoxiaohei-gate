package net.ltdiamond.hei.ling;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.config.HeiSettings;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/**
 * 灵气浓度。
 *
 * <p>原作：森林是灵气充裕的地方（精灵汇聚），人类对自然的改造使灵气稀薄。
 * 这里用群系标签实现，数据包可扩展。</p>
 *
 * <p>浓度取值 0.2–1.5，基准 1.0。它只影响<b>做功效率</b>与<b>灵力回复</b>，
 * 不影响伤害绝对值（见 {@link net.ltdiamond.hei.work.WorkFormula}）。</p>
 */
public final class AuraHelper {

    public static final TagKey<Biome> AURA_HIGH = TagKey.create(Registries.BIOME,
            new ResourceLocation(HeiMod.MOD_ID, "aura/high"));
    public static final TagKey<Biome> AURA_LOW = TagKey.create(Registries.BIOME,
            new ResourceLocation(HeiMod.MOD_ID, "aura/low"));

    public static final float BASE = 1.0F;
    public static final float HIGH = 1.4F;
    public static final float LOW = 0.7F;

    private AuraHelper() {
    }

    /** 某处的灵气浓度。 */
    public static float auraAt(final ServerLevel level, final BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return BASE;
        }
        final Holder<Biome> biome = level.getBiome(pos);
        final float raw;
        if (biome.is(AURA_HIGH)) {
            raw = HIGH;
        } else if (biome.is(AURA_LOW)) {
            raw = LOW;
        } else {
            raw = BASE;
        }
        return raw * HeiSettings.auraScale(level);
    }
}
