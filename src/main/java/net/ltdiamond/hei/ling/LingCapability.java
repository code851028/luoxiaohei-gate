package net.ltdiamond.hei.ling;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 灵数据的 Capability 定义与提供者。
 *
 * <p>Forge 1.20.1 使用 {@link CapabilityManager#get(CapabilityToken)} 的方式注册，
 * 不需要再手动 {@code register}。</p>
 */
public final class LingCapability {

    public static final Capability<ILing> LING = CapabilityManager.get(new CapabilityToken<>() {
    });

    private LingCapability() {
    }

    public static final class Provider implements ICapabilitySerializable<CompoundTag> {

        private final LingData data = new LingData();
        private final LazyOptional<ILing> optional = LazyOptional.of(() -> this.data);

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull final Capability<T> cap,
                                                          @Nullable final Direction side) {
            return cap == LING ? this.optional.cast() : LazyOptional.empty();
        }

        @Override
        public CompoundTag serializeNBT() {
            return this.data.save();
        }

        @Override
        public void deserializeNBT(final CompoundTag nbt) {
            this.data.load(nbt);
        }
    }
}
