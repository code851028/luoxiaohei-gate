package net.ltdiamond.hei.space;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 灵质空间的世界数据：槽位、离开点、访客白名单、空间规则。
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
    private final Map<UUID, Set<UUID>> visitors = new HashMap<>();
    private final Map<UUID, SpaceGravity> gravities = new HashMap<>();
    private final Map<UUID, SpaceGravityDirection> directions = new HashMap<>();
    /** 已建好的房间半径（存在即表示已是 0.9.5 的新格局；旧存档没有这条记录）。 */
    private final Map<UUID, Integer> roomRadii = new HashMap<>();
    private int nextSlot;

    public static SpiritSpaceData get(final ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(
                SpiritSpaceData::load,
                SpiritSpaceData::new,
                DATA_NAME
        );
    }

    // ---- 槽位 ----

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

    // ---- 离开点 ----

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

    // ---- 访客白名单 ----

    public void addVisitor(final UUID owner, final UUID visitor) {
        this.visitors.computeIfAbsent(owner, key -> new HashSet<>()).add(visitor);
        this.setDirty();
    }

    public void removeVisitor(final UUID owner, final UUID visitor) {
        final Set<UUID> set = this.visitors.get(owner);
        if (set != null) {
            set.remove(visitor);
            this.setDirty();
        }
    }

    public Set<UUID> visitorsOf(final UUID owner) {
        return Set.copyOf(this.visitors.getOrDefault(owner, Set.of()));
    }

    public boolean isVisitor(final UUID owner, final UUID player) {
        final Set<UUID> set = this.visitors.get(owner);
        return set != null && set.contains(player);
    }

    // ---- 房间 ----

    /** 房间半径；旧存档（0.9.5 之前建的房间）没有记录，返回空。 */
    public java.util.Optional<Integer> roomRadiusOf(final UUID owner) {
        return java.util.Optional.ofNullable(this.roomRadii.get(owner));
    }

    public void setRoomRadius(final UUID owner, final int radius) {
        if (this.roomRadii.getOrDefault(owner, -1) != radius) {
            this.roomRadii.put(owner, radius);
            this.setDirty();
        }
    }

    // ---- 空间规则 ----

    public SpaceGravity gravityOf(final UUID owner) {
        return this.gravities.getOrDefault(owner, SpaceGravity.NORMAL);
    }

    public void setGravity(final UUID owner, final SpaceGravity gravity) {
        this.gravities.put(owner, gravity);
        this.setDirty();
    }

    /** 重力方向（默认向下）。 */
    public SpaceGravityDirection directionOf(final UUID owner) {
        return this.directions.getOrDefault(owner, SpaceGravityDirection.DOWN);
    }

    public void setDirection(final UUID owner, final SpaceGravityDirection direction) {
        this.directions.put(owner, direction);
        this.setDirty();
    }

    // ---- 序列化 ----

    @Override
    public CompoundTag save(final CompoundTag tag) {
        final ListTag slotList = new ListTag();
        this.slots.forEach((id, slot) -> {
            final CompoundTag one = new CompoundTag();
            one.putUUID("player", id);
            one.putInt("slot", slot);
            slotList.add(one);
        });
        tag.put("slots", slotList);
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

        final ListTag visitorList = new ListTag();
        this.visitors.forEach((owner, set) -> set.forEach(visitor -> {
            final CompoundTag one = new CompoundTag();
            one.putUUID("owner", owner);
            one.putUUID("visitor", visitor);
            visitorList.add(one);
        }));
        tag.put("visitors", visitorList);

        final ListTag gravityList = new ListTag();
        this.gravities.forEach((owner, gravity) -> {
            final CompoundTag one = new CompoundTag();
            one.putUUID("owner", owner);
            one.putString("gravity", gravity.name());
            gravityList.add(one);
        });
        tag.put("gravities", gravityList);

        final ListTag directionList = new ListTag();
        this.directions.forEach((owner, direction) -> {
            final CompoundTag one = new CompoundTag();
            one.putUUID("owner", owner);
            one.putString("direction", direction.name());
            directionList.add(one);
        });
        tag.put("directions", directionList);

        final ListTag roomList = new ListTag();
        this.roomRadii.forEach((id, radius) -> {
            final CompoundTag one = new CompoundTag();
            one.putUUID("owner", id);
            one.putInt("radius", radius);
            roomList.add(one);
        });
        tag.put("rooms", roomList);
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

        final ListTag visitors = tag.getList("visitors", Tag.TAG_COMPOUND);
        for (int i = 0; i < visitors.size(); i++) {
            final CompoundTag one = visitors.getCompound(i);
            data.visitors.computeIfAbsent(one.getUUID("owner"), key -> new HashSet<>())
                    .add(one.getUUID("visitor"));
        }

        final ListTag gravities = tag.getList("gravities", Tag.TAG_COMPOUND);
        for (int i = 0; i < gravities.size(); i++) {
            final CompoundTag one = gravities.getCompound(i);
            data.gravities.put(one.getUUID("owner"), SpaceGravity.byName(one.getString("gravity")));
        }

        final ListTag directions = tag.getList("directions", Tag.TAG_COMPOUND);
        for (int i = 0; i < directions.size(); i++) {
            final CompoundTag one = directions.getCompound(i);
            data.directions.put(one.getUUID("owner"),
                    SpaceGravityDirection.byName(one.getString("direction")));
        }
        final ListTag rooms = tag.getList("rooms", Tag.TAG_COMPOUND);
        for (int i = 0; i < rooms.size(); i++) {
            final CompoundTag one = rooms.getCompound(i);
            data.roomRadii.put(one.getUUID("owner"), one.getInt("radius"));
        }
        return data;
    }
}
