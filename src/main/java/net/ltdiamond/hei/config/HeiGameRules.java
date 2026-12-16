package net.ltdiamond.hei.config;

import net.minecraft.world.level.GameRules;

/**
 * 本模组注册的世界规则（GameRule）。
 *
 * <p>三态约定：整数规则用 <b>0 = 跟随配置文件</b>，其余值为显式覆盖。
 * 这样既能给服主「按世界单独调参」的能力，又不会让配置文件形同虚设。</p>
 *
 * <table border="1">
 *     <caption>规则一览</caption>
 *     <tr><th>规则</th><th>取值</th><th>含义</th></tr>
 *     <tr><td>{@code heiDeathTree}</td><td>0/1/2</td><td>0 跟随配置，1 化树，2 不化树</td></tr>
 *     <tr><td>{@code heiDeathTreeHuman}</td><td>0/1/2</td><td>0 跟随配置，1 人类也化树，2 不</td></tr>
 *     <tr><td>{@code heiAuraScale}</td><td>0–300</td><td>0 跟随配置，100 为基准灵气</td></tr>
 *     <tr><td>{@code heiSpaceAffinity}</td><td>0–1000</td><td>0 跟随配置，单位千分比</td></tr>
 *     <tr><td>{@code heiSpaceDestruction}</td><td>0/1/2</td><td>0 跟随配置，1 允许，2 禁止</td></tr>
 *     <tr><td>{@code heiPollenPlayers}</td><td>0/1/2</td><td>花粉是否影响玩家</td></tr>
 *     <tr><td>{@code heiFangcunPlayers}</td><td>0/1/2</td><td>方寸盒能否困玩家</td></tr>
    <tr><td>{@code heiMetalBlockBreak}</td><td>0/1/2</td><td>金属片能否切穿薄脆方块（0 跟随配置）</td></tr>
 * </table>
 */
public final class HeiGameRules {

    public static final GameRules.Key<GameRules.IntegerValue> DEATH_TREE =
            GameRules.register("heiDeathTree", GameRules.Category.MISC, GameRules.IntegerValue.create(0));
    public static final GameRules.Key<GameRules.IntegerValue> DEATH_TREE_HUMAN =
            GameRules.register("heiDeathTreeHuman", GameRules.Category.MISC, GameRules.IntegerValue.create(0));
    public static final GameRules.Key<GameRules.IntegerValue> AURA_SCALE =
            GameRules.register("heiAuraScale", GameRules.Category.MISC, GameRules.IntegerValue.create(0));
    public static final GameRules.Key<GameRules.IntegerValue> SPACE_AFFINITY =
            GameRules.register("heiSpaceAffinity", GameRules.Category.MISC, GameRules.IntegerValue.create(0));
    public static final GameRules.Key<GameRules.IntegerValue> SPACE_DESTRUCTION =
            GameRules.register("heiSpaceDestruction", GameRules.Category.MISC, GameRules.IntegerValue.create(0));
    public static final GameRules.Key<GameRules.IntegerValue> POLLEN_PLAYERS =
            GameRules.register("heiPollenPlayers", GameRules.Category.MISC, GameRules.IntegerValue.create(0));
    public static final GameRules.Key<GameRules.IntegerValue> FANGCUN_PLAYERS =
            GameRules.register("heiFangcunPlayers", GameRules.Category.MISC, GameRules.IntegerValue.create(0));
    public static final GameRules.Key<GameRules.IntegerValue> WORK_POWER =
            GameRules.register("heiWorkPower", GameRules.Category.MISC, GameRules.IntegerValue.create(0));
    public static final GameRules.Key<GameRules.IntegerValue> WORK_COST =
            GameRules.register("heiWorkCost", GameRules.Category.MISC, GameRules.IntegerValue.create(0));
    public static final GameRules.Key<GameRules.IntegerValue> METAL_BLOCK_BREAK =
            GameRules.register("heiMetalBlockBreak", GameRules.Category.MISC, GameRules.IntegerValue.create(0));

    private HeiGameRules() {
    }

    /** 触发类加载，完成注册。必须在世界加载前调用。 */
    public static void bootstrap() {
        // 静态字段已在类初始化时注册，此方法仅用于显式触发。
    }
}
