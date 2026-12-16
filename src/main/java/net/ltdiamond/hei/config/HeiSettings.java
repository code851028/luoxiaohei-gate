package net.ltdiamond.hei.config;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.config.HeiTuning;
import net.ltdiamond.hei.work.Element;
import net.minecraft.server.level.ServerLevel;

/**
 * 参数解析层。
 *
 * <p><b>优先级（高 → 低）：</b></p>
 * <ol>
 *     <li><b>GameRule</b>：世界级，{@code /gamerule} 即时生效，随存档保存；0 表示「跟随配置」。</li>
 *     <li><b>配置文件</b>：{@code config/hei-common.toml}，全局，改动后需重载或重启。</li>
 *     <li><b>代码默认值</b>：写在配置定义里，只作为兜底。</li>
 * </ol>
 *
 * <p>为什么要三层：</p>
 * <ul>
 *     <li>整合包作者用配置文件定基调（一份配置服务所有存档）。</li>
 *     <li>服主用 GameRule 针对<b>单个世界</b>微调，不必改全局配置。</li>
 *     <li>服务器管理员用命令即时切换，不用重启。</li>
 * </ul>
 */
public final class HeiSettings {

    private HeiSettings() {
    }

    /**
     * 散灵是否生效（总开关）。
     *
     * <p>GameRule {@code heiDeathTree}：0 跟随配置，1 强制开，2 强制关。</p>
     */
    public static boolean scatterEnabled(final ServerLevel level) {
        final int rule = level.getGameRules().getInt(HeiGameRules.DEATH_TREE);
        if (rule == 1) {
            return true;
        }
        if (rule == 2) {
            return false;
        }
        return HeiTuning.b(HeiConfig.COMMON.scatterEffects, true);
    }

    /** 某一系的散灵环境效果是否开启。 */
    public static boolean scatterElement(final ServerLevel level, final Element element) {
        if (!scatterEnabled(level)) {
            return false;
        }
        // 属性是可扩展类型（不再是 enum），未知属性只保留通用散灵表现，不做环境改造
        if (element == Element.WATER) {
            return HeiTuning.b(HeiConfig.COMMON.scatterWater, true);
        }
        if (element == Element.FIRE) {
            return HeiTuning.b(HeiConfig.COMMON.scatterFire, true);
        }
        if (element == Element.METAL) {
            return HeiTuning.b(HeiConfig.COMMON.scatterMetal, true);
        }
        if (element == Element.EARTH) {
            return HeiTuning.b(HeiConfig.COMMON.scatterEarth, true);
        }
        if (element == Element.WOOD) {
            return HeiTuning.b(HeiConfig.COMMON.deathTree, true);
        }
        return true;
    }

    /** 妖精死亡是否化树。 */
    public static boolean deathTree(final ServerLevel level) {
        final int rule = level.getGameRules().getInt(HeiGameRules.DEATH_TREE);
        if (rule == 1) {
            return true;
        }
        if (rule == 2) {
            return false;
        }
        return HeiConfig.COMMON.deathTree.get();
    }

    /** 人类死亡是否化树。 */
    public static boolean deathTreeForHumans(final ServerLevel level) {
        final int rule = level.getGameRules().getInt(HeiGameRules.DEATH_TREE_HUMAN);
        if (rule == 1) {
            return true;
        }
        if (rule == 2) {
            return false;
        }
        return HeiConfig.COMMON.deathTreeForHumans.get();
    }

    /** 灵气倍率（百分比，100 = 基准）。 */
    public static float auraScale(final ServerLevel level) {
        final int rule = level.getGameRules().getInt(HeiGameRules.AURA_SCALE);
        if (rule > 0) {
            return rule / 100.0F;
        }
        return 1.0F;
    }

    /** 先天空间系概率（0–1）。 */
    public static double spaceAffinity(final ServerLevel level) {
        final int rule = level.getGameRules().getInt(HeiGameRules.SPACE_AFFINITY);
        if (rule > 0) {
            return Math.min(1.0D, rule / 1000.0D);
        }
        return HeiConfig.COMMON.spaceAffinityChance.get();
    }

    /** 是否允许摧毁他人灵质空间。 */
    public static boolean spaceDestruction(final ServerLevel level) {
        final int rule = level.getGameRules().getInt(HeiGameRules.SPACE_DESTRUCTION);
        if (rule == 1) {
            return true;
        }
        if (rule == 2) {
            return false;
        }
        return HeiConfig.COMMON.allowSpaceDestruction.get();
    }

    /** 爆菊花粉是否影响玩家。 */
    public static boolean pollenAffectsPlayers(final ServerLevel level) {
        final int rule = level.getGameRules().getInt(HeiGameRules.POLLEN_PLAYERS);
        if (rule == 1) {
            return true;
        }
        if (rule == 2) {
            return false;
        }
        return HeiConfig.COMMON.pollenAffectsPlayers.get();
    }

    /** 方寸盒能否困住玩家。 */
    public static boolean fangcunTrapsPlayers(final ServerLevel level) {
        final int rule = level.getGameRules().getInt(HeiGameRules.FANGCUN_PLAYERS);
        if (rule == 1) {
            return true;
        }
        if (rule == 2) {
            return false;
        }
        return HeiConfig.COMMON.fangcunTrapsPlayers.get();
    }

    /** 金属片是否允许切穿薄脆方块（GameRule heiMetalBlockBreak：0 跟随配置，1 开，2 关）。 */
    public static boolean metalBreakBlocks(final ServerLevel level) {
        final int rule = level.getGameRules().getInt(HeiGameRules.METAL_BLOCK_BREAK);
        if (rule == 1) {
            return true;
        }
        if (rule == 2) {
            return false;
        }
        return HeiTuning.b(HeiConfig.COMMON.metalBlockBreak, true);
    }

    /** 全模组做功强度倍率（1.0 = 基准）。 */
    public static float workPowerScale(final ServerLevel level) {
        final int rule = level.getGameRules().getInt(HeiGameRules.WORK_POWER);
        if (rule > 0) {
            return rule / 100.0F;
        }
        return net.ltdiamond.hei.config.HeiTuning.f(HeiConfig.COMMON.workGlobalPowerScale, 1.0F);
    }

    /** 全模组做功耗灵倍率（1.0 = 基准）。 */
    public static float workCostScale(final ServerLevel level) {
        final int rule = level.getGameRules().getInt(HeiGameRules.WORK_COST);
        if (rule > 0) {
            return rule / 100.0F;
        }
        return net.ltdiamond.hei.config.HeiTuning.f(HeiConfig.COMMON.workGlobalCostScale, 1.0F);
    }

    /** 供命令展示：某规则当前是否来自 GameRule 覆盖。 */
    public static String source(final ServerLevel level, final int ruleValue) {
        return ruleValue > 0 ? "GameRule" : "Config";
    }
}
