package net.ltdiamond.hei.space;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 灵质空间的世界数据：槽位分配、离开点。
 *
 * <p>存在主世界的 {@code SavedData} 里，随存档保存。</p>
 */
public class SpiritSpaceData extends SavedData {

    private static final String DATA_NAME = "hei_spirit_spaces";

    /** 离开点：维度 + 坐标。 */
    public record ReturnPoint(ResourceLocation dimension, BlockPos pos) {
    }

    private final Map<UUID, Integer> slots = new HashMap<>();
    private final Map<UUID, ReturnPoint> returnPoints = new HashMap<>();
    private int nextSlot;

    public static SpiritSpaceData get(final ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(
                SpiritSpaceData::load,
                SpiritSpaceData::new,
                DATA_NAME
        );
    }

    /** 分配（或复用）槽位。 */
    public int slotFor(final UUID playerId) {
        final Integer existing = this.slots.get(playerId);
        if (existing != null) {
            return existing;
        }
        final int slot = this.nextSlot++;
        this.slots.put(playerId, slot);
        this.setDirty();
        return slot;
    }

    public Optional<UUID> ownerOfSlot(final int slot) {
        for (final Map.Entry<UUID, Integer> entry : this.slots.entrySet()) {
            if (entry.getValue() == slot) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    public void setReturnPoint(final UUID playerId, final ResourceLocation dimension, final BlockPos pos) {
        this.returnPoints.put(playerId, new ReturnPoint(dimension, pos.immutable()));
        this.setDirty();
    }

    public Optional<ReturnPoint> returnPoint(final UUID playerId) {
        return Optional.ofNullable(this.returnPoints.get(playerId));
    }

    public void clearReturnPoint(final UUID playerId) {
        this.returnPoints.remove(playerId);
        this.setDirty();
    }

    @Override
    public CompoundTag save(final CompoundTag tag) {
        final ListTag list = new ListTag();
        this.slots.forEach((id, slot) -> {
            final CompoundTag one = new CompoundTag();
            one.putUUID("player", id);
            one.putInt("slot", slot);
            list.add(one);
        });
        tag.put("slots", list);
        tag.putInt("nextSlot", this.nextSlot);

        final ListTag returns = new ListTag();
        this.returnPoints.forEach((id, point) -> {
            final CompoundTag one = new CompoundTag();
            one.putUUID("player", id);
            one.putString("dimension", point.dimension().toString());
            one.putLong("pos", point.pos().asLong());
            returns.add(one);
        });
        tag.put("returns", returns);
        return tag;
    }

    private static SpiritSpaceData load(final CompoundTag tag) {
        final SpiritSpaceData data = new SpiritSpaceData();
        final ListTag slots = tag.getList("slots", Tag.TAG_COMPOUND);
        for (int i = 0; i < slots.size(); i++) {
            final CompoundTag one = slots.getCompound(i);
            data.slots.put(one.getUUID("player"), one.getInt("slot"));
        }
        data.nextSlot = tag.getInt("nextSlot");

        final ListTag returns = tag.getList("returns", Tag.TAG_COMPOUND);
        for (int i = 0; i < returns.size(); i++) {
            final CompoundTag one = returns.getCompound(i);
            final ResourceLocation dimension = ResourceLocation.tryParse(one.getString("dimension"));
            if (dimension != null) {
                data.returnPoints.put(one.getUUID("player"),
                        new ReturnPoint(dimension, BlockPos.of(one.getLong("pos"))));
            }
        }
        return data;
    }
}
