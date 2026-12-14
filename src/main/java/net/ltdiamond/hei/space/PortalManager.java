package net.ltdiamond.hei.space;

import net.ltdiamond.hei.HeiConfig;
import net.ltdiamond.hei.config.HeiTuning;
import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.ling.SpaceLing;
import net.ltdiamond.hei.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 传送门的放置与关闭（issue #2）。
 *
 * <p>操作约定：</p>
 * <ul>
 *     <li>{@code Z / X / C}：第一次按下进入「预览」——门只能看到自己的绿色/红色轮廓
 *         （客户端渲染，别人看不见），不生成实体；</li>
 *     <li>再按一次同一朝向的键：在准星所指位置<b>释放</b>这扇门；第一扇是起点，
 *         第二扇是终点（默认双向，由配置 {@code portalBidirectional} 决定）；</li>
 *     <li>{@code G}（预览状态下）：在脚下生成起点，单向（起点 → 终点）；</li>
 *     <li>{@code V}（预览状态下）：在面向的方块表面生成门（与面向的面平行），
 *         若还没有起点则这扇门是单门，出口自动取「方块后最近的空气」；</li>
 *     <li>{@code K}：关闭自己的传送门；关闭时正接触着门的实体会立刻被送过去。</li>
 * </ul>
 *
 * <p>朝向：</p>
 * <ul>
 *     <li>Z：法向量与视线共线（门面正对着自己）；</li>
 *     <li>X：法向量水平、且与视线水平垂直；</li>
 *     <li>C：法向量竖直（门面平躺在地上）。</li>
 * </ul>
 *
 * <p>所有坐标与判定都在服务端做；客户端只发「我要按哪个键」。</p>
 */
public final class PortalManager {

    /** 预览与释放的最远距离（格）。客户端也用这个值做本地预览。 */
    public static final double REACH = 6.0D;
    /** 落点在空气里时，默认放多远。 */
    public static final double AIR_PLACE_DEPTH = 4.0D;
    /** 传送后的冷却（tick），避免刚出来又被吸回去。 */
    public static final int TELEPORT_COOLDOWN = 20;

    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();

    private PortalManager() {
    }

    // ---- 配置 ----

    public static boolean enabled() {
        return HeiTuning.b(HeiConfig.COMMON.portalEnabled, true);
    }

    public static float radius() {
        return (float) HeiTuning.d(HeiConfig.COMMON.portalRadius, 1.2D);
    }

    public static int contactTicks() {
        return HeiTuning.i(HeiConfig.COMMON.portalContactTicks, 10);
    }

    public static boolean bidirectional() {
        return HeiTuning.b(HeiConfig.COMMON.portalBidirectional, true);
    }

    // ---- 冷却 ----

    public static boolean cooling(final Entity entity, final long now) {
        final Long until = COOLDOWN.get(entity.getUUID());
        return until != null && until > now;
    }

    public static void markTeleported(final Entity entity, final long now) {
        COOLDOWN.put(entity.getUUID(), now + TELEPORT_COOLDOWN);
    }

    // ---- 判定 ----

    public static boolean canTravel(final Entity entity) {
        return entity != null && entity.isAlive() && !entity.isSpectator() && !(entity instanceof PortalEntity);
    }

    /** 平面基：{u, v} 与法向量正交。 */
    public static Vec3[] basis(final Vec3 normal) {
        final Vec3 reference = Math.abs(normal.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 u = cross(normal, reference).normalize();
        Vec3 v = cross(normal, u).normalize();
        return new Vec3[]{u, v};
    }

    private static Vec3 cross(final Vec3 a, final Vec3 b) {
        return new Vec3(
                a.y * b.z - a.z * b.y,
                a.z * b.x - a.x * b.z,
                a.x * b.y - a.y * b.x
        );
    }

    /** 门的位置有没有足够空间（门面中心与四个边缘都不被实心方块占据）。 */
    public static boolean canPlace(final ServerLevel level, final Vec3 center, final Vec3 normal, final float radius) {
        final Vec3[] basis = basis(normal);
        final Vec3[] samples = {
                center,
                center.add(basis[0].scale(radius * 0.8D)),
                center.add(basis[0].scale(-radius * 0.8D)),
                center.add(basis[1].scale(radius * 0.8D)),
                center.add(basis[1].scale(-radius * 0.8D))
        };
        for (final Vec3 sample : samples) {
            if (!isFree(level, sample)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isFree(final ServerLevel level, final Vec3 point) {
        final BlockPos pos = BlockPos.containing(point.x, point.y, point.z);
        if (!level.isLoaded(pos)) {
            return false;
        }
        final BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced();
    }

    // ---- 放置 ----

    /** 远端操作：{@code Z/X/C} 在准星位置释放一扇门。 */
    public static void release(final ServerPlayer player, final int orientation) {
        if (!check(player)) {
            return;
        }
        final ServerLevel level = player.serverLevel();
        final List<PortalEntity> owned = owned(player);
        if (owned.size() >= 2) {
            fail(player, "portal.hei.exists");
            return;
        }

        final Vec3 look = player.getLookAngle();
        final Vec3 target = aimPoint(player);
        final Vec3 normal = orientationNormal(look, orientation);
        final Vec3 center = target.add(normal.scale(0.1D));
        if (!canPlace(level, center, normal, radius())) {
            fail(player, "portal.hei.no_room");
            return;
        }

        if (owned.isEmpty()) {
            spawn(level, player, center, normal, PortalEntity.ROLE_START, bidirectional(), null);
            message(player, "portal.hei.start_placed");
        } else {
            final PortalEntity start = owned.get(0);
            if (start.role() != PortalEntity.ROLE_START) {
                fail(player, "portal.hei.exists");
                return;
            }
            final PortalEntity end = spawn(level, player, center, normal, PortalEntity.ROLE_END,
                    start.bidirectional(), null);
            link(start, end);
            message(player, "portal.hei.pair_placed");
        }
    }

    /** {@code G}：在脚下生成起点（单向）。 */
    public static void startAtFeet(final ServerPlayer player) {
        if (!check(player)) {
            return;
        }
        final List<PortalEntity> owned = owned(player);
        if (!owned.isEmpty()) {
            fail(player, "portal.hei.exists");
            return;
        }
        final ServerLevel level = player.serverLevel();
        final Vec3 center = player.position().add(0.0D, 0.15D, 0.0D);
        final Vec3 normal = new Vec3(0.0D, 1.0D, 0.0D);
        if (!canPlace(level, center, normal, radius())) {
            fail(player, "portal.hei.no_room");
            return;
        }
        spawn(level, player, center, normal, PortalEntity.ROLE_START, false, null);
        message(player, "portal.hei.start_placed");
    }

    /** {@code V}：在面向的方块表面生成门；没有起点时是一扇通往方块后空气的单门。 */
    public static void endAtFace(final ServerPlayer player) {
        if (!check(player)) {
            return;
        }
        final List<PortalEntity> owned = owned(player);
        if (owned.size() >= 2) {
            fail(player, "portal.hei.exists");
            return;
        }
        final HitResult hit = player.pick(REACH, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit)) {
            fail(player, "portal.hei.need_block");
            return;
        }

        final ServerLevel level = player.serverLevel();
        final Direction direction = blockHit.getDirection();
        final Vec3 normal = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
        final BlockPos hitPos = blockHit.getBlockPos();
        final Vec3 center = Vec3.atCenterOf(hitPos).add(normal.scale(0.55D));
        if (!canPlace(level, center, normal, radius())) {
            fail(player, "portal.hei.no_room");
            return;
        }

        if (owned.isEmpty()) {
            final BlockPos exitBlock = findExit(level, hitPos, direction);
            if (exitBlock == null) {
                fail(player, "portal.hei.no_exit");
                return;
            }
            final Vec3 exitPos = new Vec3(exitBlock.getX() + 0.5D, exitBlock.getY(), exitBlock.getZ() + 0.5D);
            spawn(level, player, center, normal, PortalEntity.ROLE_SINGLE, false, exitPos);
            message(player, "portal.hei.wall_placed");
        } else {
            final PortalEntity start = owned.get(0);
            if (start.role() != PortalEntity.ROLE_START) {
                fail(player, "portal.hei.exists");
                return;
            }
            final PortalEntity end = spawn(level, player, center, normal, PortalEntity.ROLE_END,
                    start.bidirectional(), null);
            link(start, end);
            message(player, "portal.hei.pair_placed");
        }
    }

    /** {@code K}：关闭自己的传送门；正贴着门（还没攒够 0.5 秒）的实体立刻被送过去。 */
    public static void close(final ServerPlayer player) {
        final ServerLevel level = player.serverLevel();
        final List<PortalEntity> owned = owned(player);
        if (owned.isEmpty()) {
            message(player, "portal.hei.none");
            return;
        }
        // 先全部传送，再统一移除：否则先移除的那扇门会让另一扇的 partner 解析失败
        for (final PortalEntity portal : owned) {
            for (final Entity entity : portal.touching()) {
                if (canTravel(entity)) {
                    portal.teleport(level, entity);
                }
            }
        }
        for (final PortalEntity portal : owned) {
            portal.discard();
        }
        message(player, "portal.hei.closed");
    }

    // ---- 内部 ----

    private static List<PortalEntity> owned(final ServerPlayer player) {
        final List<PortalEntity> result = new ArrayList<>();
        if (!(player.level() instanceof ServerLevel level)) {
            return result;
        }
        for (final Entity entity : level.getAllEntities()) {
            if (entity instanceof PortalEntity portal && player.getUUID().equals(portal.getOwnerId())) {
                result.add(portal);
            }
        }
        return result;
    }

    private static boolean check(final ServerPlayer player) {
        if (!enabled()) {
            fail(player, "portal.hei.disabled");
            return false;
        }
        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        if (!(ling instanceof SpaceLing space) || !space.hasSpaceAffinity()) {
            fail(player, "portal.hei.no_space");
            return false;
        }
        return true;
    }

    /** 准星所指的位置：方块表面就用命中点，空气就在视线前方 4 格处。 */
    public static Vec3 aimPoint(final ServerPlayer player) {
        final HitResult hit = player.pick(REACH, 0.0F, false);
        if (hit.getType() == HitResult.Type.BLOCK) {
            return ((BlockHitResult) hit).getLocation();
        }
        return player.getEyePosition().add(player.getLookAngle().scale(AIR_PLACE_DEPTH));
    }

    /** 按 Z/X/C 求门的法向量。 */
    public static Vec3 orientationNormal(final Vec3 look, final int orientation) {
        if (orientation == PORTAL_X) {
            final Vec3 horizontal = new Vec3(look.z, 0.0D, -look.x);
            if (horizontal.lengthSqr() < 1.0E-4D) {
                return new Vec3(0.0D, 0.0D, 1.0D);
            }
            return horizontal.normalize();
        }
        if (orientation == PORTAL_C) {
            return new Vec3(0.0D, 1.0D, 0.0D);
        }
        // PORTAL_Z：法向量与视线共线
        return look.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : look.normalize();
    }

    public static final int PORTAL_Z = 0;
    public static final int PORTAL_X = 1;
    public static final int PORTAL_C = 2;

    /** 方块后面最近的空气：沿门面法向的反方向找。 */
    @Nullable
    private static BlockPos findExit(final ServerLevel level, final BlockPos hitPos, final Direction faceNormal) {
        for (int step = 1; step <= 16; step++) {
            final BlockPos pos = hitPos.relative(faceNormal.getOpposite(), step);
            if (!level.isLoaded(pos)) {
                return null;
            }
            final BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.canBeReplaced()) {
                return pos;
            }
        }
        return null;
    }

    private static PortalEntity spawn(final ServerLevel level, final ServerPlayer player,
                                      final Vec3 center, final Vec3 normal, final int role,
                                      final boolean bidirectional, @Nullable final Vec3 exitPos) {
        final PortalEntity portal = new PortalEntity(ModEntities.PORTAL.get(), level);
        portal.setOwnerId(player.getUUID());
        portal.setRole(role);
        portal.setPortalNormal(normal);
        portal.setPortalRadius(radius());
        portal.setBidirectional(bidirectional);
        portal.setExitPos(exitPos);
        portal.setPos(center.x, center.y, center.z);
        level.addFreshEntity(portal);
        return portal;
    }

    private static void link(final PortalEntity start, final PortalEntity end) {
        start.setPartnerId(end.getUUID());
        end.setPartnerId(start.getUUID());
    }

    private static void fail(final ServerPlayer player, final String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    private static void message(final ServerPlayer player, final String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }
}
