package net.ltdiamond.hei.metal;

import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * 金系的操控模式。
 *
 * <p>原作：无限的御灵系为金系，表现为操控缠绕在小臂上的八块金属片，
 * 可悬浮、加速、固定、追踪、振动，并可变换为剑、飞镖、飞盘。
 * 小黑、鹿野同为金系。</p>
 *
 * <p>因此金系不是「技能栏」，而是一套<b>操控方式</b>：
 * 玩家带着金属片，用不同键位切换行为。键位随熟练度逐级「领悟」，
 * 未领悟时按键无效——这是本模组唯一采用键位解锁的能力。</p>
 *
 * <p>实现状态（P1）：真正生效的只有「悬浮 / 发射」两种——手持金属片右键收片入阵、
 * 潜行右键全部射出，见 {@code MetalShardItem}。其余模式的
 * {@link #keyCode()} 是**规划中的键位**，暂未注册成 {@code KeyMapping}：
 * 原定的 V/R/G 与「轮盘 / 施放 / 感知」冲突，等金系实体玩法定型后再统一分配，
 * 免得先占键位再改，玩家习惯来回重置。</p>
 *
 * <p>{@code keyCode} 使用 GLFW 键值常量（V=86, R=82, X=88, F=70, G=71, H=72）。
 * 这里刻意不 import GLFW，避免服务端类加载问题。</p>
 */
public enum MetalControlMode {

    /** 发射：把当前金属片沿视线射出。 */
    LAUNCH("launch", 86, 0.0F),
    /** 召回：所有在外的金属片飞回。 */
    RECALL("recall", 82, 20.0F),
    /** 自由引导：按住后由玩家自主控制金属片的飞行姿态。 */
    GUIDE("guide", 88, 30.0F),
    /** 编阵：金属片环绕自身，自动格挡与切割。 */
    FORMATION("formation", 70, 40.0F),
    /** 变形：切换金属片形态（剑 / 镖 / 盘）。 */
    MORPH("morph", 71, 60.0F),
    /** 追踪：下一发金属片锁定目标。 */
    TRACK("track", 72, 80.0F);

    private final String id;
    private final int keyCode;
    private final float masteryRequired;

    MetalControlMode(final String id, final int keyCode, final float masteryRequired) {
        this.id = id;
        this.keyCode = keyCode;
        this.masteryRequired = masteryRequired;
    }

    public String id() {
        return this.id;
    }

    public int keyCode() {
        return this.keyCode;
    }

    public float masteryRequired() {
        return this.masteryRequired;
    }

    public Component displayName() {
        return Component.translatable("metal.hei." + this.id);
    }

    /**
     * 玩家是否已领悟该模式。
     *
     * @param ling 灵数据，可为 null（视为未领悟）
     */
    public boolean unlocked(final ILing ling) {
        return ling != null && ling.getMastery(MetalControl.MASTERY_KEY) >= this.masteryRequired;
    }

    /** 从玩家身上取灵数据判断。 */
    public boolean unlocked(final Player player) {
        return unlocked(player.getCapability(LingCapability.LING).orElse(null));
    }

    public static MetalControlMode byId(final String id) {
        for (final MetalControlMode mode : values()) {
            if (mode.id.equalsIgnoreCase(id)) {
                return mode;
            }
        }
        return null;
    }
}
