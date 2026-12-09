package net.ltdiamond.hei.registry;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 粒子注册表。
 *
 * <p>灵尘、空间涟漪、金属片拖尾、散灵光尘等。
 * 领域边界的粒子复用原版 {@code END_ROD}，不单独注册，减少资源包负担。</p>
 */
public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, HeiMod.MOD_ID);

    private ModParticles() {
    }
}
