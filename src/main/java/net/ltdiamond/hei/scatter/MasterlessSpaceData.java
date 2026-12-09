package net.ltdiamond.hei.scatter;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * 无主空间记录。
 *
 * <p>原作：空间系妖精「突然死亡」后，其灵质空间不会消散，而是保留下来，
 * 成为<b>无主空间</b>。乾坤袋就是用无主空间制作的法器，苍南会馆本身也是一个上古无主空间。</p>
 *
 * <p>本类只负责记录与检索；把无主空间变成「乾坤袋 / 据点」的认主流程在 M2 实现。</p>
 */
public class MasterlessSpaceData extends SavedData {

    private static final String DATA_NAME = "hei_masterless_spaces";

    /** 一条无主空间记录。 */
    public record Entry(UUID owner, int spaceRadius, BlockPos pos, long gameTime) {
    }

    private final List<Entry> entries = new ArrayList<>();

    public static MasterlessSpaceData get(final ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                MasterlessSpaceData::load,
                MasterlessSpaceData::new,
                DATA_NAME
        );
    }

    public void add(final UUID owner, final int spaceRadius, final BlockPos pos, final long gameTime) {
        this.entries.add(new Entry(owner, spaceRadius, pos.immutable(), gameTime));
        this.setDirty();
    }

    public List<Entry> entries() {
        return Collections.unmodifiableList(this.entries);
    }

    @Nullable
    public Entry nearest(final BlockPos pos, final double maxDistance) {
        Entry best = null;
        double bestDistance = maxDistance * maxDistance;
        for (final Entry entry : this.entries) {
            final double distance = entry.pos().distSqr(pos);
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = entry;
            }
        }
        return best;
    }

    /** 取走离得最近的一条无主空间记录（认主时调用）。 */
    public Entry removeNearest(final BlockPos pos, final double maxDistance) {
        final Entry entry = nearest(pos, maxDistance);
        if (entry != null) {
            this.entries.remove(entry);
            this.setDirty();
        }
        return entry;
    }

    @Override
    public CompoundTag save(final CompoundTag tag) {
        final ListTag list = new ListTag();
        for (final Entry entry : this.entries) {
            final CompoundTag one = new CompoundTag();
            one.putUUID("owner", entry.owner());
            one.putInt("radius", entry.spaceRadius());
            one.putLong("pos", entry.pos().asLong());
            one.putLong("time", entry.gameTime());
            list.add(one);
        }
        tag.put("spaces", list);
        return tag;
    }

    private static MasterlessSpaceData load(final CompoundTag tag) {
        final MasterlessSpaceData data = new MasterlessSpaceData();
        final ListTag list = tag.getList("spaces", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            final CompoundTag one = list.getCompound(i);
            data.entries.add(new Entry(
                    one.getUUID("owner"),
                    one.getInt("radius"),
                    BlockPos.of(one.getLong("pos")),
                    one.getLong("time")
            ));
        }
        return data;
    }
}
