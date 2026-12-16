package net.ltdiamond.hei.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.config.HeiGameRules;
import net.ltdiamond.hei.config.HeiSettings;
import net.ltdiamond.hei.config.HeiTuning;
import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.ling.Perception;
import net.ltdiamond.hei.ling.Race;
import net.ltdiamond.hei.ling.SpaceLing;
import net.ltdiamond.hei.ling.YulingLing;
import net.ltdiamond.hei.metal.MetalControl;
import net.ltdiamond.hei.metal.MetalControlMode;
import net.ltdiamond.hei.work.Element;
import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.LingWorkExecutor;
import net.ltdiamond.hei.work.LingWorkRegistry;
import net.ltdiamond.hei.work.LingWorkResult;
import net.ltdiamond.hei.work.WorkCooldowns;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 调试命令。
 *
 * <pre>
 *   /hei ling                 查看灵力与空间
 *   /hei perception           查看感知范围与精度
 *   /hei works                列出所有已注册的灵做功
 *   /hei work &lt;id&gt;            执行一次做功（id 可省略命名空间，如 lift）
 *   /hei mastery              查看各类做功的熟练度
 * </pre>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HeiCommands {

    private HeiCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(final RegisterCommandsEvent event) {
        final CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("hei")
                .then(Commands.literal("ling")
                        .executes(ctx -> {
                    final ILing ling = lingOf(ctx.getSource());
                    if (ling == null) {
                        return 0;
                    }
                    final StringBuilder b = new StringBuilder(String.format(
                            "[hei] 灵力 %.1f / %.1f ｜ 空间半径 %d（上限 %d）",
                            ling.getLing(), ling.getMaxLing(), ling.getRadius(), ling.getRadiusCap()));
                    b.append(" ｜ 种族 ").append(ling.getRace().name());
                    if (ling instanceof YulingLing yuling && yuling.getElement() != null) {
                        b.append(" ｜ 主属性 ").append(yuling.getElement().name());
                    }
                    b.append(" ｜ 空间亲和 ").append(
                            ling instanceof SpaceLing space && space.hasSpaceAffinity() ? "是" : "否");
                    ctx.getSource().sendSuccess(() -> Component.literal(b.toString()), false);
                    return 1;
                        })
                        .then(Commands.argument("value", com.mojang.brigadier.arguments.FloatArgumentType.floatArg(0.0F, 100000.0F))
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> {
                                    final ILing ling = lingOf(ctx.getSource());
                                    if (ling == null) {
                                        return 0;
                                    }
                                    final float value = com.mojang.brigadier.arguments.FloatArgumentType.getFloat(ctx, "value");
                                    ling.setLing(value);
                                    if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
                                        net.ltdiamond.hei.ling.LingEvents.syncTo(player);
                                    }
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal(String.format("[hei] 灵力设为 %.1f / %.1f",
                                                    ling.getLing(), ling.getMaxLing())), false);
                                    return 1;
                                })))
                .then(Commands.literal("lingmax")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("value", com.mojang.brigadier.arguments.FloatArgumentType.floatArg(0.0F, 100000.0F))
                                .executes(ctx -> {
                                    final ILing ling = lingOf(ctx.getSource());
                                    if (ling == null) {
                                        return 0;
                                    }
                                    final float value = com.mojang.brigadier.arguments.FloatArgumentType.getFloat(ctx, "value");
                                    ling.setMaxLingOverride(value);
                                    // 上限调低后，当前灵力夹到新上限
                                    ling.setLing(ling.getLing());
                                    if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
                                        net.ltdiamond.hei.ling.LingEvents.syncTo(player);
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            value <= 0.0F
                                                    ? String.format("[hei] 灵力上限恢复公式计算: %.1f", ling.getMaxLing())
                                                    : String.format("[hei] 灵力上限设为 %.1f", ling.getMaxLing())), false);
                                    return 1;
                                })))
                .then(Commands.literal("talent")
                        .executes(ctx -> {
                            final ILing ling = lingOf(ctx.getSource());
                            if (ling == null) {
                                return 0;
                            }
                            final StringBuilder b = new StringBuilder("[hei] 天赋");
                            b.append(String.format(" ｜ 空间半径 %d / 上限 %d（%s档）",
                                    ling.getRadius(), ling.getRadiusCap(), talentTier(ling.getRadiusCap())));
                            b.append(" ｜ 种族 ").append(ling.getRace().name());
                            if (ling instanceof YulingLing yuling && yuling.getElement() != null) {
                                b.append(" ｜ 主属性 ").append(yuling.getElement().name());
                            }
                            b.append(" ｜ 空间亲和 ").append(
                                    ling instanceof SpaceLing space && space.hasSpaceAffinity() ? "是" : "否");
                            ctx.getSource().sendSuccess(() -> Component.literal(b.toString()), false);
                            return 1;
                        })
                        .then(Commands.literal("cap")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("value", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 128))
                                        .executes(ctx -> {
                                            final ILing ling = lingOf(ctx.getSource());
                                            if (ling == null) {
                                                return 0;
                                            }
                                            final int value = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "value");
                                            ling.setRadiusCap(value);
                                            if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
                                                net.ltdiamond.hei.ling.LingEvents.syncTo(player);
                                            }
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.literal("[hei] 空间半径上限设为 " + ling.getRadiusCap()), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("affinity")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("value", com.mojang.brigadier.arguments.BoolArgumentType.bool())
                                        .executes(ctx -> {
                                            final ILing ling = lingOf(ctx.getSource());
                                            if (ling == null) {
                                                return 0;
                                            }
                                            if (!(ling instanceof SpaceLing space)) {
                                                ctx.getSource().sendFailure(Component.literal("[hei] 该灵没有空间亲和字段"));
                                                return 0;
                                            }
                                            final boolean value = com.mojang.brigadier.arguments.BoolArgumentType.getBool(ctx, "value");
                                            space.setSpaceAffinity(value);
                                            if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
                                                net.ltdiamond.hei.ling.LingEvents.syncTo(player);
                                            }
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.literal("[hei] 空间亲和设为 " + (value ? "是" : "否")), false);
                                            return 1;
                                        }))))
                .then(Commands.literal("perception").executes(ctx -> {
                    final ILing ling = lingOf(ctx.getSource());
                    if (ling == null) {
                        return 0;
                    }
                    final ServerPlayer viewer = ctx.getSource().getPlayer();
                    final float precision = viewer == null ? Perception.precision(ling) : Perception.precision(ling, viewer);
                    final float radius = viewer == null ? Perception.radius(ling) : Perception.radius(ling, viewer);
                    final float interference = viewer == null ? 0.0F : Perception.interference(viewer);
                    ctx.getSource().sendSuccess(() -> Component.literal(String.format(
                            "[hei] 感知半径 %.1f 格 ｜ 精度 %.2f（%s） ｜ 方块干扰 %.0f%%（基础半径 %.1f / 精度 %.2f）",
                            radius, precision, Perception.tier(precision), interference * 100.0F,
                            Perception.radius(ling), Perception.precision(ling)
                    )), false);
                    return 1;
                }))
                .then(Commands.literal("works").executes(ctx -> {
                    final StringBuilder builder = new StringBuilder("[hei] 已注册做功：");
                    for (final LingWork work : LingWorkRegistry.all()) {
                        builder.append(' ').append(LingWorkRegistry.idOf(work));
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal(builder.toString()), false);
                    return 1;
                }))
                .then(Commands.literal("work")
                        .then(Commands.argument("id", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    final String raw = StringArgumentType.getString(ctx, "id");
                                    final ResourceLocation id = raw.contains(":")
                                            ? ResourceLocation.tryParse(raw)
                                            : ResourceLocation.tryParse(HeiMod.MOD_ID + ":" + raw);
                                    if (id == null) {
                                        ctx.getSource().sendFailure(Component.literal("[hei] 非法 id"));
                                        return 0;
                                    }
                                    final LingWork work = LingWorkRegistry.byId(id).orElse(null);
                                    if (work == null) {
                                        ctx.getSource().sendFailure(Component.literal("[hei] 未找到做功：" + id));
                                        return 0;
                                    }
                                    final ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    if (WorkCooldowns.isCooling(player, id)) {
                                        ctx.getSource().sendFailure(Component.literal("[hei] 冷却中"));
                                        return 0;
                                    }
                                    final LingWorkResult result = LingWorkExecutor.execute(work, player);
                                    if (!result.success() && result.message() != null) {
                                        ctx.getSource().sendFailure(result.message());
                                        return 0;
                                    }
                                    return 1;
                                })))
                .then(Commands.literal("race")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> {
                                    final ILing ling = lingOf(ctx.getSource());
                                    if (ling == null) {
                                        return 0;
                                    }
                                    final Race race = Race.byName(StringArgumentType.getString(ctx, "name"));
                                    ling.setRace(race);
                                    ctx.getSource().sendSuccess(() -> Component.literal("[hei] 种族设为 " + race.name()), false);
                                    return 1;
                                })))
                .then(Commands.literal("select")
                        .then(Commands.argument("id", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    final ILing ling = lingOf(ctx.getSource());
                                    if (ling == null) {
                                        return 0;
                                    }
                                    final String raw = StringArgumentType.getString(ctx, "id");
                                    final ResourceLocation id = raw.contains(":")
                                            ? ResourceLocation.tryParse(raw)
                                            : ResourceLocation.tryParse(HeiMod.MOD_ID + ":" + raw);
                                    if (id == null || LingWorkRegistry.byId(id).isEmpty()) {
                                        ctx.getSource().sendFailure(Component.literal("[hei] 未找到做功：" + raw));
                                        return 0;
                                    }
                                    ling.setSelectedWork(id.toString());
                                    ctx.getSource().sendSuccess(() -> Component.literal("[hei] 当前做功：" + id), false);
                                    return 1;
                                })))
                .then(Commands.literal("space")
                        .then(Commands.literal("enter").executes(ctx -> {
                            net.ltdiamond.hei.space.SpaceManager.enter(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("leave").executes(ctx -> {
                            net.ltdiamond.hei.space.SpaceManager.leave(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("invite")
                                .then(Commands.argument("target", StringArgumentType.greedyString())
                                        .suggests(PLAYER_TARGET_SUGGESTIONS)
                                        .executes(ctx -> {
                                            final ServerPlayer owner = ctx.getSource().getPlayerOrException();
                                            final ServerPlayer target = targetPlayer(
                                                    ctx.getSource(), StringArgumentType.getString(ctx, "target"));
                                            net.ltdiamond.hei.space.SpiritSpaceData.get(owner.server.overworld())
                                                    .addVisitor(owner.getUUID(), target.getUUID());
                                            ctx.getSource().sendSuccess(() -> Component.literal("[hei] 已邀请 " + target.getGameProfile().getName()), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("revoke")
                                .then(Commands.argument("target", StringArgumentType.greedyString())
                                        .suggests(PLAYER_TARGET_SUGGESTIONS)
                                        .executes(ctx -> {
                                            final ServerPlayer owner = ctx.getSource().getPlayerOrException();
                                            final ServerPlayer target = targetPlayer(
                                                    ctx.getSource(), StringArgumentType.getString(ctx, "target"));
                                            net.ltdiamond.hei.space.SpiritSpaceData.get(owner.server.overworld())
                                                    .removeVisitor(owner.getUUID(), target.getUUID());
                                            ctx.getSource().sendSuccess(() -> Component.literal("[hei] 已移除 " + target.getGameProfile().getName()), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("visit")
                                .then(Commands.argument("target", StringArgumentType.greedyString())
                                        .suggests(PLAYER_TARGET_SUGGESTIONS)
                                        .executes(ctx -> {
                                            final ServerPlayer visitor = ctx.getSource().getPlayerOrException();
                                            final ServerPlayer owner = targetPlayer(
                                                    ctx.getSource(), StringArgumentType.getString(ctx, "target"));
                                            net.ltdiamond.hei.space.SpaceManager.visit(visitor, owner);
                                            return 1;
                                        })))
                        .then(Commands.literal("direction")
                                .then(Commands.argument("mode", StringArgumentType.word())
                                        .executes(ctx -> {
                                            final ServerPlayer owner = ctx.getSource().getPlayerOrException();
                                            final String mode = StringArgumentType.getString(ctx, "mode");
                                            final net.ltdiamond.hei.space.SpaceGravityDirection direction =
                                                    net.ltdiamond.hei.space.SpaceGravityDirection.byName(mode);
                                            net.ltdiamond.hei.space.SpiritSpaceData.get(owner.server.overworld())
                                                    .setDirection(owner.getUUID(), direction);
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.literal("[hei] 重力方向：" + direction.name()), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("gravity")
                                .then(Commands.argument("mode", StringArgumentType.word())
                                        .executes(ctx -> {
                                            final ServerPlayer owner = ctx.getSource().getPlayerOrException();
                                            final String mode = StringArgumentType.getString(ctx, "mode");
                                            final net.ltdiamond.hei.space.SpaceGravity gravity;
                                            try {
                                                gravity = net.ltdiamond.hei.space.SpaceGravity.valueOf(mode.toUpperCase(java.util.Locale.ROOT));
                                            } catch (final IllegalArgumentException exception) {
                                                ctx.getSource().sendFailure(Component.literal("[hei] 未知重力：" + mode));
                                                return 0;
                                            }
                                            net.ltdiamond.hei.space.SpiritSpaceData.get(owner.server.overworld())
                                                    .setGravity(owner.getUUID(), gravity);
                                            ctx.getSource().sendSuccess(() -> Component.literal("[hei] 空间重力：" + gravity.name()), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("claim").executes(ctx -> {
                            net.ltdiamond.hei.space.SpaceManager.claim(ctx.getSource().getPlayerOrException());
                            return 1;
                        })))
                .then(Commands.literal("element")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        Element.values().stream().map(Element::name).toList(), builder))
                                .executes(ctx -> {
                                    final ILing ling = lingOf(ctx.getSource());
                                    if (ling == null) {
                                        return 0;
                                    }
                                    if (!(ling instanceof net.ltdiamond.hei.ling.YulingLing yuling)) {
                                        ctx.getSource().sendFailure(Component.literal("[hei] 这个灵没有御灵属性"));
                                        return 0;
                                    }
                                    final String raw = StringArgumentType.getString(ctx, "name");
                                    final Element element = Element.byName(raw);
                                    if (element == null) {
                                        ctx.getSource().sendFailure(Component.literal("[hei] 未知属性：" + raw));
                                        return 0;
                                    }
                                    yuling.setElement(element);
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("[hei] 御灵主属性设为 ").append(element.displayName()),
                                            false);
                                    return 1;
                                })))
                .then(Commands.literal("metal").executes(ctx -> {
                    final ILing ling = lingOf(ctx.getSource());
                    if (ling == null) {
                        return 0;
                    }
                    final StringBuilder builder = new StringBuilder("[hei] 金系操控");
                    builder.append(String.format("（熟练度 %.1f，金属片上限 %d，维持 %.2f/片/秒，发射 %.2f/片，收片 %.2f/片）",
                            ling.getMastery(MetalControl.MASTERY_KEY), MetalControl.maxShards(ling.getRadius()),
                            HeiTuning.d(HeiConfig.COMMON.metalUpkeepPerShardSecond, 0.2D),
                            HeiTuning.d(HeiConfig.COMMON.metalLaunchCostPerShard, 0.8D),
                            HeiTuning.d(HeiConfig.COMMON.metalCollectCostPerShard, 0.8D)));
                    for (final MetalControlMode mode : MetalControlMode.values()) {
                        builder.append(String.format(" %s[%s]", mode.id(), mode.unlocked(ling) ? "已领悟" : "未领悟"));
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal(builder.toString()), false);
                    return 1;
                }))
                .then(Commands.literal("settings").executes(ctx -> {
                    final ServerLevel level = ctx.getSource().getLevel();
                    final GameRules rules = level.getGameRules();
                    final StringBuilder b = new StringBuilder("[hei] 生效参数（GameRule 优先，0=跟随配置）");
                    b.append(String.format(" deathTree=%s(r=%d)", HeiSettings.deathTree(level), rules.getInt(HeiGameRules.DEATH_TREE)));
                    b.append(String.format(" deathTreeHuman=%s(r=%d)", HeiSettings.deathTreeForHumans(level), rules.getInt(HeiGameRules.DEATH_TREE_HUMAN)));
                    b.append(String.format(" auraScale=%.2f(r=%d)", HeiSettings.auraScale(level), rules.getInt(HeiGameRules.AURA_SCALE)));
                    b.append(String.format(" spaceAffinity=%.3f(r=%d)", HeiSettings.spaceAffinity(level), rules.getInt(HeiGameRules.SPACE_AFFINITY)));
                    b.append(String.format(" spaceDestruction=%s(r=%d)", HeiSettings.spaceDestruction(level), rules.getInt(HeiGameRules.SPACE_DESTRUCTION)));
                    b.append(String.format(" metalBlockBreak=%s(r=%d)", HeiSettings.metalBreakBlocks(level), rules.getInt(HeiGameRules.METAL_BLOCK_BREAK)));
                    ctx.getSource().sendSuccess(() -> Component.literal(b.toString()), false);
                    return 1;
                }))                .then(Commands.literal("mastery").executes(ctx -> {
                    final ILing ling = lingOf(ctx.getSource());
                    if (ling == null) {
                        return 0;
                    }
                    final StringBuilder builder = new StringBuilder("[hei] 熟练度");
                    for (final LingWork work : LingWorkRegistry.all()) {
                        final ResourceLocation id = LingWorkRegistry.idOf(work);
                        if (id != null) {
                            builder.append(String.format(" %s=%.1f", id.getPath(), ling.getMastery(id)));
                        }
                    }
                    builder.append(String.format(" perception=%.1f", ling.getMastery(Perception.MASTERY_KEY)));
                    builder.append(String.format(" metal_control=%.1f", ling.getMastery(MetalControl.MASTERY_KEY)));
                    ctx.getSource().sendSuccess(() -> Component.literal(builder.toString()), false);
                    return 1;
                })
                        .then(Commands.argument("work", StringArgumentType.word())
                                .requires(source -> source.hasPermission(2))
                                .suggests((ctx, builder) -> {
                                    for (final LingWork work : LingWorkRegistry.all()) {
                                        final ResourceLocation id = LingWorkRegistry.idOf(work);
                                        if (id != null) {
                                            builder.suggest(id.getPath());
                                        }
                                    }
                                    builder.suggest("perception");
                                    builder.suggest("metal_control");
                                    builder.suggest("all");
                                    return builder.buildFuture();
                                })
                                .then(Commands.argument("value", com.mojang.brigadier.arguments.FloatArgumentType.floatArg(0.0F, 100.0F))
                                        .executes(ctx -> {
                                            final ILing ling = lingOf(ctx.getSource());
                                            if (ling == null) {
                                                return 0;
                                            }
                                            final String raw = StringArgumentType.getString(ctx, "work");
                                            final java.util.List<ResourceLocation> keys = new java.util.ArrayList<>();
                                            for (final LingWork work : LingWorkRegistry.all()) {
                                                final ResourceLocation id = LingWorkRegistry.idOf(work);
                                                if (id != null) {
                                                    keys.add(id);
                                                }
                                            }
                                            keys.add(Perception.MASTERY_KEY);
                                            keys.add(MetalControl.MASTERY_KEY);
                                            final float value = com.mojang.brigadier.arguments.FloatArgumentType.getFloat(ctx, "value");
                                            if (raw.equalsIgnoreCase("all")) {
                                                for (final ResourceLocation key : keys) {
                                                    ling.addMastery(key, value - ling.getMastery(key));
                                                }
                                                ctx.getSource().sendSuccess(
                                                        () -> Component.literal("[hei] 所有熟练度设为 " + value), false);
                                                return 1;
                                            }
                                            final ResourceLocation key;
                                            if (raw.equalsIgnoreCase("metal") || raw.equalsIgnoreCase("metal_control")) {
                                                key = MetalControl.MASTERY_KEY;
                                            } else if (raw.equalsIgnoreCase("perception")) {
                                                key = Perception.MASTERY_KEY;
                                            } else if (raw.contains(":")) {
                                                key = ResourceLocation.tryParse(raw);
                                            } else {
                                                key = ResourceLocation.tryParse(HeiMod.MOD_ID + ":" + raw);
                                            }
                                            if (key == null || !keys.contains(key)) {
                                                ctx.getSource().sendFailure(Component.literal("[hei] 未知熟练度项：" + raw));
                                                return 0;
                                            }
                                            ling.addMastery(key, value - ling.getMastery(key));
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.literal("[hei] 熟练度 " + key + " = " + value), false);
                                            return 1;
                                        }))))
                .then(Commands.literal("radius")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("value", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 128))
                                .executes(ctx -> {
                                    final ILing ling = lingOf(ctx.getSource());
                                    if (ling == null) {
                                        return 0;
                                    }
                                    final int value = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "value");
                                    ling.setRadius(value);
                                    if (ling.getRadiusCap() < value) {
                                        ling.setRadiusCap(value);
                                    }
                                    final ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    net.ltdiamond.hei.ling.LingEvents.syncTo(player);
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("[hei] 空间半径设为 " + ling.getRadius()), false);
                                    return 1;
                                }))));
    }

    /** 邀请/撤销/访问的目标补全：@s 与在线玩家名。 */
    private static final com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> PLAYER_TARGET_SUGGESTIONS =
            (ctx, builder) -> {
                builder.suggest("@s");
                for (final ServerPlayer player : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                    builder.suggest(player.getGameProfile().getName());
                }
                return builder.buildFuture();
            };

    /**
     * 解析目标玩家：支持 @s/@p 与在线玩家名（不区分大小写）。
     *
     * <p>目标参数不用 {@code EntityArgument}：原版在玩家没有 OP 时会在解析阶段拒绝任何
     * 实体选择器（报 "Selector not allowed"），而访问/邀请需要普通玩家也能用 {@code @s}。</p>
     */
    private static ServerPlayer targetPlayer(final CommandSourceStack source, final String raw)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (raw.equalsIgnoreCase("@s") || raw.equalsIgnoreCase("@p")) {
            return source.getPlayerOrException();
        }
        final ServerPlayer online = source.getServer().getPlayerList().getPlayerByName(raw);
        if (online == null) {
            throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(
                    Component.literal("[hei] 找不到在线玩家：" + raw)).create();
        }
        return online;
    }

    /** 半径上限对应的天赋档（参照 docs/02 8.2：16/20/26/34/48）。 */
    private static String talentTier(final int cap) {
        if (cap >= 48) {
            return "天才";
        }
        if (cap >= 34) {
            return "优";
        }
        if (cap >= 26) {
            return "良";
        }
        if (cap >= 20) {
            return "常";
        }
        return "劣";
    }

    private static ILing lingOf(final CommandSourceStack source) {
        try {
            final ServerPlayer player = source.getPlayerOrException();
            final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
            if (ling == null) {
                source.sendFailure(Component.literal("[hei] 未找到灵数据"));
            }
            return ling;
        } catch (final Exception exception) {
            source.sendFailure(Component.literal("[hei] 需要玩家执行"));
            return null;
        }
    }
}
