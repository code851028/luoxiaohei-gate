package net.ltdiamond.hei.work;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 一次「灵做功」的执行上下文。
 *
 * <p>由服务端构造，客户端不可伪造。{@code targetBlock} / {@code targetEntity}
 * 由服务端自行射线检测得出，不信任客户端上报的坐标。</p>
 *
 * @param level        执行位面
 * @param player       执行者
 * @param origin       视线起点（通常是眼睛位置）
 * @param look         视线方向（单位向量）
 * @param targetBlock  命中的方块，可为 null
 * @param targetEntity 命中的实体，可为 null
 * @param aura         起点处的灵气浓度
 * @param mastery      执行者对该做功的熟练度（0–100）
 */
public record LingWorkContext(
        ServerLevel level,
        ServerPlayer player,
        BlockPos origin,
        Vec3 originVec,
        Vec3 look,
        @Nullable BlockPos targetBlock,
        @Nullable Entity targetEntity,
        float aura,
        float mastery
) {

    /** 熟练度归一化到 0–1。 */
    public float mastery01() {
        return Math.min(1.0F, Math.max(0.0F, this.mastery / 100.0F));
    }

    /** 视线前方的某个距离点。 */
    public Vec3 ahead(final double distance) {
        return this.originVec.add(this.look.scale(distance));
    }
}
