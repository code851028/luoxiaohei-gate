package net.ltdiamond.hei.registry;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.entity.PollenBombEntity;
import net.ltdiamond.hei.metal.MetalShardEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 实体类型注册表。
 *
 * <p>P1 只有投掷物；后续的「木系召唤的树傀儡」一类实体也走这里。</p>
 */
public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HeiMod.MOD_ID);

    /** 花粉弹：投掷后在空中炸开一团花粉。 */
    public static final RegistryObject<EntityType<PollenBombEntity>> POLLEN_BOMB =
            ENTITIES.register("pollen_bomb", () -> EntityType.Builder
                    .<PollenBombEntity>of(PollenBombEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("pollen_bomb"));

    /** 被金系操控的金属片实体。 */
    public static final RegistryObject<EntityType<MetalShardEntity>> METAL_SHARD =
            ENTITIES.register("metal_shard", () -> EntityType.Builder
                    .<MetalShardEntity>of(MetalShardEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(6)
                    .updateInterval(2)
                    .build("metal_shard"));

    private ModEntities() {
    }
}
