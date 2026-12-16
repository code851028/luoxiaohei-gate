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
 * <p>键位（全部学习解锁，{@link #masteryRequired()} 未达到时按键只提示「尚未领悟」）：</p>
 * <ul>
 *     <li>{@code J} 发射：把当前金属片全部沿视线射出；</li>
 *     <li>{@code L} 召回：在外的金属片全部飞回；</li>
 *     <li>{@code H} 自由引导：<b>按住</b>，金属片跟随准星所指的位置飞行；</li>
 *     <li>{@code B} 编阵：环绕收拢成阵，自动切割靠近的敌人；</li>
 *     <li>{@code N} 变形：剑 / 镖 / 盘 三态循环（影响伤害、速度、环绕半径）；</li>
 *     <li>{@code U} 追踪：锁定准星前方的活物，下一次发射会拐弯追过去；</li>
 *     <li>{@code ./&gt;} 自动索敌：开关式，开启后发射会自动锁定范围内最近的敌对生物
 *         （没有敌人时退而锁定其他玩家），目标死亡/丢失会自动重新索敌。</li>
 * </ul>
 *
 * <p>另外手持金属片物品：右键收一片入阵（悬浮），潜行右键全部射出。
 * 键位与物品操作并存，互不替代。</p>
 *
 * <p>{@code keyCode} 使用 GLFW 键值常量（J=74, L=76, H=72, B=66, N=78, U=85, .&gt;=46）。
 * 这里刻意不 import GLFW，避免服务端类加载问题。</p>
 */
public enum MetalControlMode {

    /** 发射：把当前金属片沿视线射出。 */
    LAUNCH("launch", 74, 0.0F),
    /** 召回：所有在外的金属片飞回。 */
    RECALL("recall", 76, 20.0F),
    /** 自由引导：按住后由玩家自主控制金属片的飞行姿态。 */
    GUIDE("guide", 72, 30.0F),
    /** 编阵：金属片环绕自身，自动格挡与切割。 */
    FORMATION("formation", 66, 40.0F),
    /** 变形：切换金属片形态（剑 / 镖 / 盘）。 */
    MORPH("morph", 78, 60.0F),
    /** 追踪：下一发金属片锁定目标。 */
    TRACK("track", 85, 80.0F),
    /** 自动索敌：开启后发射会自动锁定范围内最近的敌人。 */
    AUTO_TARGET("auto_target", 46, 0.0F);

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
