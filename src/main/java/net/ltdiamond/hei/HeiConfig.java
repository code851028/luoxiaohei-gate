package net.ltdiamond.hei;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

/**
 * 通用配置。
 *
 * <p>本文件把「所有可调的常数与系数」集中暴露出来：成长公式、做功公式、感知、
 * 死亡化树、以及每一项做功的基础数值。业务代码不直接读这里的字段，而是通过
 * {@link net.ltdiamond.hei.config.HeiTuning} 读取（带默认值兜底），
 * 或通过 {@link net.ltdiamond.hei.config.HeiSettings} 走「GameRule 优先」的解析。</p>
 *
 * <p>数值锚点见 docs/04 与 docs/05。</p>
 */
public final class HeiConfig {

    public static final Common COMMON;
    public static final ForgeConfigSpec SPEC;

    static {
        final Pair<Common, ForgeConfigSpec> pair = new ForgeConfigSpec.Builder().configure(Common::new);
        COMMON = pair.getLeft();
        SPEC = pair.getRight();
    }

    private HeiConfig() {
    }

    public static final class Common {

        // ---- 灵与空间 ----
        /** 灵力上限的基础值。 */
        public final ForgeConfigSpec.DoubleValue maxLingBase;
        /** 每点空间半径增加的灵力上限。 */
        public final ForgeConfigSpec.DoubleValue maxLingPerRadius;
        /** 默认初始空间半径。 */
        public final ForgeConfigSpec.IntValue radiusDefault;
        /** 默认空间半径上限。 */
        public final ForgeConfigSpec.IntValue radiusCapDefault;
        /** 先天空间系概率（0-1）。 */
        public final ForgeConfigSpec.DoubleValue spaceAffinityChance;
        /** 是否允许摧毁他人灵质空间。 */
        public final ForgeConfigSpec.BooleanValue allowSpaceDestruction;

        // ---- 做功公式系数 ----
        /** 熟练度对强度的加成（0.6 表示满熟练 +60%）。 */
        public final ForgeConfigSpec.DoubleValue workPowerMasteryBonus;
        /** 灵压系数基础项。 */
        public final ForgeConfigSpec.DoubleValue workPowerLingBase;
        /** 灵压系数增幅。 */
        public final ForgeConfigSpec.DoubleValue workPowerLingSpan;
        /** 灵压封顶所用的灵力上限。 */
        public final ForgeConfigSpec.DoubleValue workPowerLingScale;
        /** 灵气系数基础项。 */
        public final ForgeConfigSpec.DoubleValue workPowerAuraBase;
        /** 灵气系数增幅。 */
        public final ForgeConfigSpec.DoubleValue workPowerAuraSpan;
        /** 强度上限倍率。 */
        public final ForgeConfigSpec.DoubleValue workPowerCap;
        /** 负载对耗灵的加成。 */
        public final ForgeConfigSpec.DoubleValue workCostLoadFactor;
        /** 熟练度对耗灵的减免。 */
        public final ForgeConfigSpec.DoubleValue workCostMasteryReduction;
        /** 耗灵下限比例。 */
        public final ForgeConfigSpec.DoubleValue workCostFloor;
        /** 熟练度对冷却的缩减。 */
        public final ForgeConfigSpec.DoubleValue workCooldownMasteryReduction;
        /** 透支所需的最低灵力比例。 */
        public final ForgeConfigSpec.DoubleValue workOverdraftThreshold;
        /** 透支时的威力惩罚。 */
        public final ForgeConfigSpec.DoubleValue workOverdraftPower;
        /** 全模组做功强度倍率。 */
        public final ForgeConfigSpec.DoubleValue workGlobalPowerScale;
        /** 全模组做功耗灵倍率。 */
        public final ForgeConfigSpec.DoubleValue workGlobalCostScale;

        // ---- 感知 ----
        public final ForgeConfigSpec.DoubleValue perceptionBaseRadius;
        public final ForgeConfigSpec.DoubleValue perceptionRadiusPerSize;
        public final ForgeConfigSpec.DoubleValue perceptionPrecisionBase;
        public final ForgeConfigSpec.DoubleValue perceptionPrecisionMastery;
        public final ForgeConfigSpec.DoubleValue perceptionPrecisionSize;
        /** 感知展开状态下每秒维持消耗的灵力。 */
        public final ForgeConfigSpec.DoubleValue perceptionUpkeepPerSecond;
        /** 方块是否干扰感知。 */
        public final ForgeConfigSpec.BooleanValue perceptionBlockInterference;
        /** 方块干扰的采样水平半径（格）。 */
        public final ForgeConfigSpec.IntValue perceptionBlockInterferenceRadius;
        /** 方块干扰的采样垂直半径（格）。 */
        public final ForgeConfigSpec.IntValue perceptionBlockInterferenceVertical;
        /** 满干扰时感知半径下降比例。 */
        public final ForgeConfigSpec.DoubleValue perceptionBlockInterferenceRadiusPenalty;
        /** 满干扰时感知精度下降量。 */
        public final ForgeConfigSpec.DoubleValue perceptionBlockInterferencePrecisionPenalty;

        // ---- 死亡化树 ----
        public final ForgeConfigSpec.BooleanValue deathTree;
        public final ForgeConfigSpec.BooleanValue deathTreeForHumans;
        /** 树体规模的整体倍率（1.0 为基准）。 */
        public final ForgeConfigSpec.DoubleValue deathTreeScale;
        /** 散灵总开关。 */
        public final ForgeConfigSpec.BooleanValue scatterEffects;
        /** 水系散灵（降雪/结冰）。 */
        public final ForgeConfigSpec.BooleanValue scatterWater;
        /** 火系散灵（焦土/余烬）。 */
        public final ForgeConfigSpec.BooleanValue scatterFire;
        /** 金系散灵（金属散落）。 */
        public final ForgeConfigSpec.BooleanValue scatterMetal;
        /** 土系散灵（龟裂/松动）。 */
        public final ForgeConfigSpec.BooleanValue scatterEarth;
        /** 散灵环境效果的最大半径（格）。 */
        public final ForgeConfigSpec.DoubleValue scatterRadiusCap;

        // ---- 灵气与植物 ----
        public final ForgeConfigSpec.BooleanValue auraAffectedByBuildings;
        public final ForgeConfigSpec.IntValue xulingShelfLifeTicks;
        public final ForgeConfigSpec.BooleanValue pollenAffectsPlayers;

        // ---- 物品 ----
        public final ForgeConfigSpec.BooleanValue fangcunTrapsPlayers;

        // ---- 传送门（issue #2） ----
        public final ForgeConfigSpec.BooleanValue portalEnabled;
        public final ForgeConfigSpec.DoubleValue portalRadius;
        public final ForgeConfigSpec.DoubleValue portalReach;
        public final ForgeConfigSpec.IntValue portalContactTicks;
        public final ForgeConfigSpec.BooleanValue portalBidirectional;

        // ---- 金系金属片动量模型 ----
        /** 剑形态质量。 */
        public final ForgeConfigSpec.DoubleValue metalMassSword;
        /** 镖形态质量。 */
        public final ForgeConfigSpec.DoubleValue metalMassDart;
        /** 盘形态质量。 */
        public final ForgeConfigSpec.DoubleValue metalMassDisk;
        /** 动量转击退的系数：Δv = p × 系数 / 目标质量。 */
        public final ForgeConfigSpec.DoubleValue metalKnockbackFactor;
        /** 单次击退 Δv 上限。 */
        public final ForgeConfigSpec.DoubleValue metalKnockbackCap;
        /** 伤害随动量衰减的下限（0.35 = 最多衰减到 35%）。 */
        public final ForgeConfigSpec.DoubleValue metalMinDamageScale;
        /** 可切穿方块的最大硬度。 */
        public final ForgeConfigSpec.DoubleValue metalBlockBreakMaxHardness;
        /** 切穿所需动量 = 硬度 × 该系数（最低 0.15）。 */
        public final ForgeConfigSpec.DoubleValue metalBlockBreakMomentumFactor;
        /** 飞行剩余动量低于此值就回位。 */
        public final ForgeConfigSpec.DoubleValue metalMinFlightMomentum;
        /** 金属片是否允许切穿薄脆方块（GameRule heiMetalBlockBreak 可覆盖）。 */
        public final ForgeConfigSpec.BooleanValue metalBlockBreak;
        /** 每片每秒维持金属片悬浮的灵力消耗。 */
        public final ForgeConfigSpec.DoubleValue metalUpkeepPerShardSecond;
        /** 主动状态（飞行/引导/编阵）的维持消耗倍率。 */
        public final ForgeConfigSpec.DoubleValue metalActiveUpkeepMultiplier;
        /** 发射时每片耗灵。 */
        public final ForgeConfigSpec.DoubleValue metalLaunchCostPerShard;
        /** 右键收一片入阵的耗灵。 */
        public final ForgeConfigSpec.DoubleValue metalCollectCostPerShard;
        /** 编阵自动攻击一次的耗灵。 */
        public final ForgeConfigSpec.DoubleValue metalFormationAttackCost;
        /** 自动索敌的搜索半径（格）。 */
        public final ForgeConfigSpec.DoubleValue metalAutoTargetRange;
        /** 自动索敌撞击后的引导冷却（tick，未计熟练度减免）。 */
        public final ForgeConfigSpec.DoubleValue metalAutoHitCooldownTicks;
        /** 熟练度对自动索敌撞击冷却的减免（满熟练减多少比例）。 */
        public final ForgeConfigSpec.DoubleValue metalAutoHitCooldownMasteryReduction;

        // ---- 每项做功的基础数值 ----
        public final WorkTuning lift;
        public final WorkTuning cut;
        public final WorkTuning push;
        public final WorkTuning growWood;
        public final WorkTuning teleport;
        public final WorkTuning devour;
        public final WorkTuning domain;

        Common(final ForgeConfigSpec.Builder builder) {
            builder.push("ling");
            this.maxLingBase = builder
                    .comment("灵力上限基础值。公式：maxLing = base + perRadius × 空间半径")
                    .defineInRange("maxLingBase", 60.0D, 1.0D, 1000.0D);
            this.maxLingPerRadius = builder
                    .comment("每点空间半径提供的灵力上限。")
                    .defineInRange("maxLingPerRadius", 6.0D, 0.0D, 100.0D);
            this.radiusDefault = builder
                    .comment("默认初始空间半径（天赋最差档）。")
                    .defineInRange("radiusDefault", 4, 1, 128);
            this.radiusCapDefault = builder
                    .comment("默认空间半径上限。")
                    .defineInRange("radiusCapDefault", 16, 1, 128);
            this.spaceAffinityChance = builder
                    .comment("先天空间系概率（0-1）。原作中空间系无法通过修炼获得。")
                    .defineInRange("spaceAffinityChance", 0.01D, 0.0D, 1.0D);
            builder.pop();

            builder.push("work.formula");
            this.workPowerMasteryBonus = builder
                    .comment("熟练度对强度的加成：K_m = 1 + bonus × M")
                    .defineInRange("powerMasteryBonus", 0.6D, 0.0D, 5.0D);
            this.workPowerLingBase = builder
                    .comment("灵压系数：K_l = base + span × min(1, maxLing/scale)")
                    .defineInRange("powerLingBase", 0.8D, 0.0D, 10.0D);
            this.workPowerLingSpan = builder
                    .defineInRange("powerLingSpan", 0.2D, 0.0D, 10.0D);
            this.workPowerLingScale = builder
                    .defineInRange("powerLingScale", 300.0D, 1.0D, 10000.0D);
            this.workPowerAuraBase = builder
                    .comment("灵气系数：K_a = base + span × (aura/1.5)")
                    .defineInRange("powerAuraBase", 0.7D, 0.0D, 10.0D);
            this.workPowerAuraSpan = builder
                    .defineInRange("powerAuraSpan", 0.3D, 0.0D, 10.0D);
            this.workPowerCap = builder
                    .comment("强度上限倍率（相对于基础强度）。")
                    .defineInRange("powerCap", 1.8D, 0.1D, 20.0D);
            this.workCostLoadFactor = builder
                    .comment("负载对耗灵的加成：C × (1 + factor × load)")
                    .defineInRange("costLoadFactor", 0.8D, 0.0D, 10.0D);
            this.workCostMasteryReduction = builder
                    .comment("熟练度对耗灵的减免：C × (1 − reduction × M)")
                    .defineInRange("costMasteryReduction", 0.4D, 0.0D, 1.0D);
            this.workCostFloor = builder
                    .comment("耗灵下限（相对于基础耗灵）。")
                    .defineInRange("costFloor", 0.25D, 0.0D, 1.0D);
            this.workCooldownMasteryReduction = builder
                    .comment("熟练度对冷却的缩减：cd × (1 − reduction × M)")
                    .defineInRange("cooldownMasteryReduction", 0.3D, 0.0D, 1.0D);
            this.workOverdraftThreshold = builder
                    .comment("透支所需的最低灵力比例（相对耗灵）。")
                    .defineInRange("overdraftThreshold", 0.3D, 0.0D, 1.0D);
            this.workOverdraftPower = builder
                    .comment("透支时的威力倍率。")
                    .defineInRange("overdraftPower", 0.7D, 0.0D, 2.0D);
            this.workGlobalPowerScale = builder
                    .comment("全模组做功强度倍率（GameRule heiWorkPower 可覆盖）。")
                    .defineInRange("globalPowerScale", 1.0D, 0.0D, 10.0D);
            this.workGlobalCostScale = builder
                    .comment("全模组做功耗灵倍率（GameRule heiWorkCost 可覆盖）。")
                    .defineInRange("globalCostScale", 1.0D, 0.0D, 10.0D);
            builder.pop();

            builder.push("perception");
            this.perceptionBaseRadius = builder
                    .comment("感知半径的基础值：radius = base + perSize × 空间半径")
                    .defineInRange("baseRadius", 8.0D, 0.0D, 64.0D);
            this.perceptionRadiusPerSize = builder
                    .defineInRange("radiusPerSize", 0.5D, 0.0D, 8.0D);
            this.perceptionPrecisionBase = builder
                    .comment("感知精度：P = base + mastery × 熟练度/100 + size × 半径/48")
                    .defineInRange("precisionBase", 0.25D, 0.0D, 1.0D);
            this.perceptionPrecisionMastery = builder
                    .defineInRange("precisionMastery", 0.5D, 0.0D, 1.0D);
            this.perceptionPrecisionSize = builder
                    .defineInRange("precisionSize", 0.25D, 0.0D, 1.0D);
            this.perceptionUpkeepPerSecond = builder
                    .comment("感知展开（按 G 展开/收起）时每秒维持消耗的灵力。")
                    .defineInRange("upkeepPerSecond", 0.5D, 0.0D, 50.0D);
            this.perceptionBlockInterference = builder
                    .comment("周围密集的实心方块是否轻微干扰感知（半径与精度下降）。")
                    .define("blockInterference", true);
            this.perceptionBlockInterferenceRadius = builder
                    .comment("方块干扰的采样水平半径（格）：以玩家为中心统计实心方块占比。")
                    .defineInRange("blockInterferenceRadius", 5, 1, 12);
            this.perceptionBlockInterferenceVertical = builder
                    .comment("方块干扰的采样垂直半径（格）。")
                    .defineInRange("blockInterferenceVertical", 2, 0, 8);
            this.perceptionBlockInterferenceRadiusPenalty = builder
                    .comment("满干扰（采样区几乎全是实心方块）时感知半径下降比例，默认 -30%。")
                    .defineInRange("blockInterferenceRadiusPenalty", 0.30D, 0.0D, 1.0D);
            this.perceptionBlockInterferencePrecisionPenalty = builder
                    .comment("满干扰时感知精度下降量，默认 -0.20。")
                    .defineInRange("blockInterferencePrecisionPenalty", 0.20D, 0.0D, 1.0D);
            builder.pop();

            builder.push("death");
            this.deathTree = builder
                    .comment("妖精死亡是否化作一棵树（大小取决于死前的空间半径）。")
                    .define("deathTree", true);
            this.deathTreeForHumans = builder
                    .comment("人类觉醒者死亡是否也化树。默认关闭，仅妖精化树。")
                    .define("deathTreeForHumans", false);
            this.deathTreeScale = builder
                    .comment("树体规模整体倍率。1.0 为基准，2.0 会让所有树大一圈。")
                    .defineInRange("treeScale", 1.0D, 0.25D, 8.0D);
            this.scatterEffects = builder
                    .comment("散灵总开关。关闭后妖精死亡不产生任何环境效果（GameRule heiDeathTree 可覆盖）。")
                    .define("scatterEffects", true);
            this.scatterWater = builder
                    .comment("水系散灵：方圆 n 里降雪、水面结冰。")
                    .define("scatterWater", true);
            this.scatterFire = builder
                    .comment("火系散灵：草木枯萎、地表焦土。")
                    .define("scatterFire", true);
            this.scatterMetal = builder
                    .comment("金系散灵：附近金属被抽出、散落成片。")
                    .define("scatterMetal", true);
            this.scatterEarth = builder
                    .comment("土系散灵：地表龟裂、土石松动。")
                    .define("scatterEarth", true);
            this.scatterRadiusCap = builder
                    .comment("散灵环境效果的最大半径（格）。防止一次散灵影响过大。")
                    .defineInRange("scatterRadiusCap", 64.0D, 8.0D, 256.0D);
            builder.pop();

            builder.push("plants");
            this.xulingShelfLifeTicks = builder
                    .comment("虚灵草精华保质期（tick）。24000 tick = 1 游戏日。")
                    .defineInRange("xulingShelfLifeTicks", 72000, 1200, 480000);
            this.pollenAffectsPlayers = builder
                    .comment("爆菊的花粉云是否影响玩家。")
                    .define("pollenAffectsPlayers", true);
            builder.pop();

            builder.push("items");
            this.fangcunTrapsPlayers = builder
                    .comment("方寸盒是否可以困住玩家。默认关闭。")
                    .define("fangcunTrapsPlayers", false);
            builder.pop();

            builder.push("aura");
            this.auraAffectedByBuildings = builder
                    .comment("人工建筑是否降低局部灵气浓度（对应原作：人类改造使灵气稀薄）。")
                    .define("auraAffectedByBuildings", true);
            builder.pop();

            builder.push("works");
            this.lift = new WorkTuning(builder, "lift", 6.0D, 4.0D, 10);
            this.cut = new WorkTuning(builder, "cut", 8.0D, 5.0D, 20);
            this.push = new WorkTuning(builder, "push", 5.0D, 4.0D, 15);
            this.growWood = new WorkTuning(builder, "grow_wood", 10.0D, 4.0D, 30);
            this.teleport = new WorkTuning(builder, "teleport", 8.0D, 1.0D, 80);
            this.devour = new WorkTuning(builder, "devour", 10.0D, 3.0D, 20);
            this.domain = new WorkTuning(builder, "domain", 45.0D, 4.0D, 3600);
            builder.pop();

            builder.push("space");
            this.allowSpaceDestruction = builder
                    .comment("是否允许摧毁他人灵质空间。默认关闭，避免恶性 PvP。")
                    .define("allowSpaceDestruction", false);
            builder.pop();

            builder.push("portal");
            this.portalEnabled = builder
                    .comment("是否允许空间系放置传送门（issue #2）。")
                    .define("portalEnabled", true);
            this.portalRadius = builder
                    .comment("传送门半径（格）。")
                    .defineInRange("portalRadius", 1.2D, 0.5D, 4.0D);
            this.portalReach = builder
                    .comment("放置传送门的最远距离（格）。")
                    .defineInRange("portalReach", 6.0D, 2.0D, 32.0D);
            this.portalContactTicks = builder
                    .comment("接触传送门多久后传送（tick）。10 tick = 0.5 秒。")
                    .defineInRange("portalContactTicks", 10, 1, 100);
            this.portalBidirectional = builder
                    .comment("用 Z/X/C 释放的一对传送门是否双向；G 创建的起点恒为单向。")
                    .define("portalBidirectional", true);
            builder.pop();

            builder.push("metal");
            this.metalMassSword = builder
                    .comment("【动量模型】剑形态质量。动量 p = 质量 × 速度。")
                    .defineInRange("massSword", 1.6D, 0.05D, 10.0D);
            this.metalMassDart = builder
                    .comment("【动量模型】镖形态质量（轻、快）。")
                    .defineInRange("massDart", 0.55D, 0.05D, 10.0D);
            this.metalMassDisk = builder
                    .comment("【动量模型】盘形态质量。")
                    .defineInRange("massDisk", 1.0D, 0.05D, 10.0D);
            this.metalKnockbackFactor = builder
                    .comment("【动量模型】击退 Δv = 动量 × 系数 / 目标质量（目标质量 = 0.4 + 最大生命×0.12）。")
                    .defineInRange("knockbackFactor", 0.5D, 0.0D, 5.0D);
            this.metalKnockbackCap = builder
                    .comment("【动量模型】单次击退的 Δv 上限（格/tick）。")
                    .defineInRange("knockbackCap", 1.2D, 0.05D, 5.0D);
            this.metalMinDamageScale = builder
                    .comment("【动量模型】伤害随速度衰减的下限：伤害 × clamp(当前速度/满速, 下限, 1)。")
                    .defineInRange("minDamageScale", 0.35D, 0.0D, 1.0D);
            this.metalBlockBreakMaxHardness = builder
                    .comment("【动量模型】可切穿方块的最大硬度（0.6 覆盖植物/树叶/玻璃/泥土/沙砾，石头1.5切不动）。")
                    .defineInRange("blockBreakMaxHardness", 0.6D, 0.0D, 10.0D);
            this.metalBlockBreakMomentumFactor = builder
                    .comment("【动量模型】切穿方块所需动量 = max(0.15, 硬度 × 系数)。")
                    .defineInRange("blockBreakMomentumFactor", 3.0D, 0.0D, 20.0D);
            this.metalMinFlightMomentum = builder
                    .comment("【动量模型】切穿后剩余动量低于此值，金属片回位。")
                    .defineInRange("minFlightMomentum", 0.25D, 0.0D, 5.0D);
            this.metalBlockBreak = builder
                    .comment("金属片是否允许切穿薄脆方块（GameRule heiMetalBlockBreak：0 跟随这里，1 开，2 关）。")
                    .define("breakBlocks", true);
            this.metalUpkeepPerShardSecond = builder
                    .comment("【耗灵】每片金属片每秒维持控制消耗的灵力（环绕/回位）。创造模式不消耗。")
                    .defineInRange("upkeepPerShardSecond", 0.2D, 0.0D, 100.0D);
            this.metalActiveUpkeepMultiplier = builder
                    .comment("【耗灵】主动状态（飞行/引导/编阵）的维持消耗倍率。")
                    .defineInRange("activeUpkeepMultiplier", 1.5D, 0.0D, 20.0D);
            this.metalLaunchCostPerShard = builder
                    .comment("【耗灵】发射时每片金属片的灵力消耗（全部发射不够则整次失败）。")
                    .defineInRange("launchCostPerShard", 0.8D, 0.0D, 100.0D);
            this.metalCollectCostPerShard = builder
                    .comment("【耗灵】右键收一片金属片入阵的灵力消耗。")
                    .defineInRange("collectCostPerShard", 0.8D, 0.0D, 100.0D);
            this.metalFormationAttackCost = builder
                    .comment("【耗灵】编阵自动切割一次目标的灵力消耗。")
                    .defineInRange("formationAttackCost", 0.3D, 0.0D, 100.0D);
            this.metalAutoTargetRange = builder
                    .comment("【自动索敌】搜索半径（格）。指向的实体优先，没有指向时退而找最近的敌人。")
                    .defineInRange("autoTargetRange", 24.0D, 1.0D, 64.0D);
            this.metalAutoHitCooldownTicks = builder
                    .comment("【自动索敌】撞击后的引导冷却（tick）。冷却期间金属片悬停，之后继续扑向目标。")
                    .defineInRange("autoHitCooldownTicks", 20.0D, 1.0D, 200.0D);
            this.metalAutoHitCooldownMasteryReduction = builder
                    .comment("【自动索敌】熟练度对撞击冷却的减免：冷却 = 基础 × (1 − 减免 × 熟练度/100)，最低 2 tick。")
                    .defineInRange("autoHitCooldownMasteryReduction", 0.6D, 0.0D, 1.0D);
            builder.pop();
        }
    }

    /**
     * 单项做功的可调数值。
     *
     * <p>配置项路径：{@code works.<id>.cost / power / cooldown}。</p>
     */
    public static final class WorkTuning {

        private final double defaultCost;
        private final double defaultPower;
        private final int defaultCooldown;

        public final ForgeConfigSpec.DoubleValue cost;
        public final ForgeConfigSpec.DoubleValue power;
        public final ForgeConfigSpec.IntValue cooldown;

        WorkTuning(final ForgeConfigSpec.Builder builder, final String id,
                   final double cost, final double power, final int cooldown) {
            this.defaultCost = cost;
            this.defaultPower = power;
            this.defaultCooldown = cooldown;
            builder.push(id);
            this.cost = builder
                    .comment("基础耗灵。")
                    .defineInRange("cost", cost, 0.0D, 10000.0D);
            this.power = builder
                    .comment("基础强度。")
                    .defineInRange("power", power, 0.0D, 1000.0D);
            this.cooldown = builder
                    .comment("基础冷却（tick）。")
                    .defineInRange("cooldown", cooldown, 0, 72000);
            builder.pop();
        }

        public float costValue() {
            return net.ltdiamond.hei.config.HeiTuning.f(this.cost, (float) this.defaultCost);
        }

        public float powerValue() {
            return net.ltdiamond.hei.config.HeiTuning.f(this.power, (float) this.defaultPower);
        }

        public int cooldownValue() {
            return net.ltdiamond.hei.config.HeiTuning.i(this.cooldown, this.defaultCooldown);
        }
    }
}
