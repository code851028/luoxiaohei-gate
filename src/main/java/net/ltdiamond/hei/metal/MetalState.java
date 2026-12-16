package net.ltdiamond.hei.metal;

import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 金系的「操控状态」（issue #2 之后新增的运行时状态）。
 *
 * <p>这些是玩家当下的操作意图，不需要存档：退出重进就重置成最朴素的状态。</p>
 *
 * <ul>
 *     <li>{@code guiding}：是否按住自由引导；</li>
 *     <li>{@code formation}：是否处于编阵；</li>
 *     <li>{@code morph}：当前形态（剑 / 镖 / 盘）；</li>
 *     <li>{@code trackId}：下一次发射追踪的目标实体 id（-1 = 无）。</li>
 * </ul>
 */
public final class MetalState {

    public static final int MORPH_SWORD = 0;
    public static final int MORPH_DART = 1;
    public static final int MORPH_DISK = 2;
    public static final int MORPH_COUNT = 3;

    /** 引导时金属片跟随的距离（格）。 */
    public static final double GUIDE_DISTANCE = 6.0D;
    /** 引导时每刻最大位移（格）。 */
    public static final double GUIDE_SPEED = 0.55D;

    private static final Map<UUID, State> STATES = new HashMap<>();

    private MetalState() {
    }

    public static State of(final Player player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    /** 只读查询：没建立过状态就返回 null（不创建）。 */
    public static State peek(final Player player) {
        return STATES.get(player.getUUID());
    }

    public static void remove(final UUID id) {
        STATES.remove(id);
    }

    public static final class State {
        public boolean guiding;
        public boolean formation;
        /** 自动索敌开关（> 键），开启后指向的实体高亮并自动攻击。 */
        public boolean autoTarget;
        /** 自动索敌当前锁定的实体 id（-1 = 无）。 */
        public int autoTargetId = -1;
        /** 锁定前该实体是否已经自带发光（关掉时要还原）。 */
        public boolean autoTargetWasGlowing;
        public int morph = MORPH_SWORD;
        public int trackId = -1;
    }

    /** 形态对伤害的倍率。 */
    public static float damageMultiplier(final int morph) {
        if (morph == MORPH_SWORD) {
            return 1.3F;
        }
        if (morph == MORPH_DART) {
            return 0.9F;
        }
        return 1.0F;
    }

    /** 形态对飞行速度的倍率。 */
    public static float speedMultiplier(final int morph) {
        if (morph == MORPH_SWORD) {
            return 0.85F;
        }
        if (morph == MORPH_DART) {
            return 1.45F;
        }
        return 1.0F;
    }

    /** 形态对应的环绕半径（格）。 */
    public static double orbitRadius(final int morph) {
        if (morph == MORPH_SWORD) {
            return 1.5D;
        }
        if (morph == MORPH_DART) {
            return 1.3D;
        }
        return 1.95D;
    }

    public static String morphKey(final int morph) {
        if (morph == MORPH_SWORD) {
            return "metal.hei.morph_sword";
        }
        if (morph == MORPH_DART) {
            return "metal.hei.morph_dart";
        }
        return "metal.hei.morph_disk";
    }
}
