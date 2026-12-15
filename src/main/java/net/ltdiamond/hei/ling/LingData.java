package net.ltdiamond.hei.ling;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.config.HeiTuning;
import net.ltdiamond.hei.work.Element;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.util.INBTSerializable;

import java.util.HashMap;
import java.util.Map;

/**
 * {@link ILing} 的默认实现。
 *
 * <p>NBT 版本记为 {@code v}，破坏性变更时自增并在 {@link #load(CompoundTag)} 中迁移。</p>
 */
public class LingData implements YulingLing, SpaceLing, INBTSerializable<CompoundTag> {

    private static final int DATA_VERSION = 2;

    /** 默认初始半径：对应「劣」天赋档（docs/02 第 8.2 节）。 */
    private static final int DEFAULT_RADIUS = 4;
    private static final int DEFAULT_RADIUS_CAP = 16;

    private Race race = Race.HUMAN;
    private Element element = Element.METAL;
    private boolean spaceAffinity = false;
    private String selectedWork = "";
    private float ling;
    private float maxLingOverride;
    private int radius = HeiTuning.i(HeiConfig.COMMON.radiusDefault, DEFAULT_RADIUS);
    private int radiusCap = Math.max(this.radius,
            HeiTuning.i(HeiConfig.COMMON.radiusCapDefault, DEFAULT_RADIUS_CAP));
    private final Map<ResourceLocation, Float> masteries = new HashMap<>();

    public LingData() {
        this.ling = getMaxLing();
    }

    @Override
    public float getLing() {
        return this.ling;
    }

    @Override
    public void setLing(final float value) {
        this.ling = Math.max(0.0F, Math.min(value, getMaxLing()));
    }

    @Override
    public float getMaxLingOverride() {
        return this.maxLingOverride;
    }

    @Override
    public void setMaxLingOverride(final float value) {
        this.maxLingOverride = Math.max(0.0F, value);
    }

    @Override
    public Race getRace() {
        return this.race;
    }

    @Override
    public void setRace(final Race race) {
        this.race = race == null ? Race.HUMAN : race;
    }

    @Override
    public Element getElement() {
        return this.element;
    }

    @Override
    public void setElement(final Element element) {
        this.element = element == null ? Element.METAL : element;
    }

    @Override
    public boolean hasSpaceAffinity() {
        return this.spaceAffinity;
    }

    @Override
    public void setSpaceAffinity(final boolean value) {
        this.spaceAffinity = value;
    }

    @Override
    public int getRadius() {
        return this.radius;
    }

    @Override
    public void setRadius(final int value) {
        this.radius = Math.max(1, value);
    }

    @Override
    public int getRadiusCap() {
        return this.radiusCap;
    }

    @Override
    public void setRadiusCap(final int value) {
        this.radiusCap = Math.max(this.radius, value);
    }

    @Override
    public float getMastery(final ResourceLocation key) {
        return this.masteries.getOrDefault(key, 0.0F);
    }

    @Override
    public void addMastery(final ResourceLocation key, final float delta) {
        final float next = getMastery(key) + delta;
        this.masteries.put(key, Math.min(100.0F, Math.max(0.0F, next)));
    }

    @Override
    public String getSelectedWork() {
        return this.selectedWork;
    }

    @Override
    public void setSelectedWork(final String workId) {
        this.selectedWork = workId == null ? "" : workId;
    }

    @Override
    public CompoundTag save() {
        final CompoundTag tag = new CompoundTag();
        tag.putInt("v", DATA_VERSION);
        tag.putString("race", this.race.name());
        tag.putString("element", this.element.id().toString());
        tag.putBoolean("spaceAffinity", this.spaceAffinity);
        tag.putString("selectedWork", this.selectedWork);
        tag.putFloat("ling", this.ling);
        tag.putFloat("maxLingOverride", this.maxLingOverride);
        tag.putInt("radius", this.radius);
        tag.putInt("radiusCap", this.radiusCap);

        final ListTag list = new ListTag();
        this.masteries.forEach((key, value) -> {
            final CompoundTag entry = new CompoundTag();
            entry.putString("id", key.toString());
            entry.putFloat("v", value);
            list.add(entry);
        });
        tag.put("masteries", list);
        return tag;
    }

    @Override
    public void load(final CompoundTag tag) {
        if (tag.contains("race")) {
            this.race = Race.byName(tag.getString("race"));
        }
        if (tag.contains("element")) {
            // v1 存的是枚举名（"METAL"），v2 存完整 id（"hei:metal"），byName 两种都认
            final Element parsed = Element.byName(tag.getString("element"));
            this.element = parsed == null ? Element.METAL : parsed;
        }
        if (tag.contains("spaceAffinity")) {
            this.spaceAffinity = tag.getBoolean("spaceAffinity");
        }
        if (tag.contains("selectedWork")) {
            this.selectedWork = tag.getString("selectedWork");
        }
        if (tag.contains("ling")) {
            this.ling = tag.getFloat("ling");
        }
        if (tag.contains("maxLingOverride")) {
            this.maxLingOverride = Math.max(0.0F, tag.getFloat("maxLingOverride"));
        }
        if (tag.contains("radius")) {
            this.radius = tag.getInt("radius");
        }
        if (tag.contains("radiusCap")) {
            this.radiusCap = tag.getInt("radiusCap");
        }
        this.masteries.clear();
        final ListTag list = tag.getList("masteries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            final CompoundTag entry = list.getCompound(i);
            final ResourceLocation key = ResourceLocation.tryParse(entry.getString("id"));
            if (key != null) {
                this.masteries.put(key, entry.getFloat("v"));
            }
        }
        // 数据版本迁移入口（当前仅 v1）
    }

    @Override
    public CompoundTag serializeNBT() {
        return save();
    }

    @Override
    public void deserializeNBT(final CompoundTag nbt) {
        load(nbt);
    }
}
