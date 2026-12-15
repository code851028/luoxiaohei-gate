package net.ltdiamond.hei.ling;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.config.HeiTuning;
import net.minecraft.nbt.CompoundTag;

/**
 * 玩家灵数据。
 *
 * <p>对应 docs/04 第 8.1 节：灵力、空间半径、半径上限、各类做功的熟练度。</p>
 *
 * <p>熟练度是「灵做功」的成长刻度：只影响效率与形态，不提供直接的数值碾压
 * （见 {@code WorkFormula}）。</p>
 */
public interface ILing {

    float getLing();

    void setLing(float value);

    /**
     * 灵力上限 = 60 + 6 × 空间半径（管理员可用 {@link #setMaxLingOverride} 覆盖）。
     */
    default float getMaxLing() {
        final float override = getMaxLingOverride();
        if (override > 0.0F) {
            return override;
        }
        return HeiTuning.f(HeiConfig.COMMON.maxLingBase, 60.0F)
                + HeiTuning.f(HeiConfig.COMMON.maxLingPerRadius, 6.0F) * getRadius();
    }

    /** 管理员覆盖的灵力上限；<= 0 表示按公式计算。 */
    default float getMaxLingOverride() {
        return 0.0F;
    }

    void setMaxLingOverride(float value);

    Race getRace();

    void setRace(Race race);

    int getRadius();

    void setRadius(int value);

    int getRadiusCap();

    void setRadiusCap(int value);

    /** 某项做功的熟练度（0–100）。 */
    float getMastery(net.minecraft.resources.ResourceLocation key);

    /** 增加熟练度，自动截断到 0–100。 */
    void addMastery(net.minecraft.resources.ResourceLocation key, float delta);

    /** 当前选中的灵做功 id（空串表示未选）。 */
    String getSelectedWork();

    void setSelectedWork(String workId);

    CompoundTag save();

    void load(CompoundTag tag);
}
