package net.ltdiamond.hei.registry;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 音效注册表。
 *
 * <p>金系金属片、传送、领域、散灵各需要独立音效；
 * 资源路径约定：{@code assets/hei/sounds/<name>.ogg} + {@code sounds.json}。</p>
 */
public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, HeiMod.MOD_ID);

    private ModSounds() {
    }
}
