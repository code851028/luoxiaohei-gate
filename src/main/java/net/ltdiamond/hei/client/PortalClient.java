package net.ltdiamond.hei.client;

import net.ltdiamond.hei.network.HeiNetwork;
import net.ltdiamond.hei.network.packet.PortalActionPacket;
import net.ltdiamond.hei.space.PortalManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 传送门的客户端预览（issue #2）。
 *
 * <p>状态机很简单：</p>
 * <ul>
 *     <li>按 Z/X/C → 进入预览，记录朝向；此时只显示轮廓，服务端还没有任何传送门实体；</li>
 *     <li>再按同一朝向的键 → 发 {@code ACTION_RELEASE}，退出预览；</li>
 *     <li>预览中按 G → 起点落在脚下；按 V → 落在面前方块表面；</li>
 *     <li>按 K → 关闭自己的传送门。</li>
 * </ul>
 *
 * <p>预览的可用/不可用是客户端本地算的（绿色/红色轮廓），服务端在真正落门时会再校验一次；
 * 轮廓只画给自己看，别人看不到。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class PortalClient {

    /** 客户端预览用的半径，与配置默认值一致；服务端会用真实配置校验。 */
    private static final float PREVIEW_RADIUS = 1.2F;

    private static boolean selecting;
    private static int orientation;
    private static Vec3 ghostPos;
    private static Vec3 ghostNormal = new Vec3(0.0D, 1.0D, 0.0D);
    private static boolean ghostValid;

    private PortalClient() {
    }

    public static boolean selecting() {
        return selecting;
    }

    public static int orientation() {
        return orientation;
    }

    public static Vec3 ghostPos() {
        return ghostPos;
    }

    public static Vec3 ghostNormal() {
        return ghostNormal;
    }

    public static boolean ghostValid() {
        return ghostValid;
    }

    /** 按下 Z/X/C。 */
    public static void pressOrientation(final int index) {
        if (!ClientLingCache.spaceAffinity()) {
            return;
        }
        if (!selecting) {
            selecting = true;
            orientation = index;
            return;
        }
        if (orientation == index) {
            HeiNetwork.CHANNEL.sendToServer(new PortalActionPacket(PortalActionPacket.ACTION_RELEASE, index));
            selecting = false;
        } else {
            orientation = index;
        }
    }

    /** 预览中按 G。 */
    public static void confirmStart() {
        HeiNetwork.CHANNEL.sendToServer(new PortalActionPacket(PortalActionPacket.ACTION_START_FEET, orientation));
        selecting = false;
    }

    /** 预览中按 V。 */
    public static void confirmEnd() {
        HeiNetwork.CHANNEL.sendToServer(new PortalActionPacket(PortalActionPacket.ACTION_END_FACE, orientation));
        selecting = false;
    }

    /** 按 K。 */
    public static void close() {
        HeiNetwork.CHANNEL.sendToServer(new PortalActionPacket(PortalActionPacket.ACTION_CLOSE, 0));
        selecting = false;
    }

    public static void cancel() {
        selecting = false;
    }

    /** 每 tick 重算预览位置。 */
    public static void tick(final Minecraft minecraft) {
        if (!selecting) {
            ghostPos = null;
            return;
        }
        if (minecraft.player == null || minecraft.level == null || !ClientLingCache.spaceAffinity()) {
            selecting = false;
            ghostPos = null;
            return;
        }

        final Vec3 eye = minecraft.player.getEyePosition();
        final Vec3 look = minecraft.player.getLookAngle();
        final HitResult hit = minecraft.hitResult;
        final Vec3 target = hit != null && hit.getType() == HitResult.Type.BLOCK
                ? ((BlockHitResult) hit).getLocation()
                : eye.add(look.scale(PortalManager.AIR_PLACE_DEPTH));

        final Vec3 normal = PortalManager.orientationNormal(look, orientation);
        final Vec3 center = target.add(normal.scale(0.1D));
        ghostPos = center;
        ghostNormal = normal;
        ghostValid = canPlaceLocal(minecraft, center, normal);
    }

    private static boolean canPlaceLocal(final Minecraft minecraft, final Vec3 center, final Vec3 normal) {
        final Vec3[] basis = PortalManager.basis(normal);
        final Vec3[] samples = {
                center,
                center.add(basis[0].scale(PREVIEW_RADIUS * 0.8D)),
                center.add(basis[0].scale(-PREVIEW_RADIUS * 0.8D)),
                center.add(basis[1].scale(PREVIEW_RADIUS * 0.8D)),
                center.add(basis[1].scale(-PREVIEW_RADIUS * 0.8D))
        };
        for (final Vec3 sample : samples) {
            if (!isFreeLocal(minecraft, sample)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isFreeLocal(final Minecraft minecraft, final Vec3 point) {
        if (minecraft.level == null) {
            return false;
        }
        final BlockPos pos = BlockPos.containing(point.x, point.y, point.z);
        if (!minecraft.level.isLoaded(pos)) {
            return false;
        }
        final BlockState state = minecraft.level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced();
    }
}
