package net.ltdiamond.hei.metal;

import net.ltdiamond.hei.ling.ILing;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * 金属片的集合操作。
 *
 * <p>金属片不是存档里的「列表」，而是世界里的实体；查询一律按「主人 + 附近」找，
 * 这样服务器重启、区块卸载之后也不会出现「幽灵金属片」。</p>
 */
public final class MetalShards {

    /** 查找半径（格）。超出这个距离的片会被当成丢失。 */
    public static final double SCAN_RADIUS = 48.0D;

    private MetalShards() {
    }

    /** 某个玩家正在操控的所有金属片。 */
    public static List<MetalShardEntity> ownedBy(final Player player) {
        return player.level().getEntitiesOfClass(MetalShardEntity.class,
                player.getBoundingBox().inflate(SCAN_RADIUS),
                shard -> shard.getOwner() == player);
    }

    /** 取一个空闲的环绕序号，让金属片均匀铺在主人身侧。 */
    public static int nextIndex(final List<MetalShardEntity> shards) {
        final boolean[] used = new boolean[MetalControl.MAX_SHARDS];
        for (final MetalShardEntity shard : shards) {
            final int index = shard.orbitIndex();
            if (index >= 0 && index < used.length) {
                used[index] = true;
            }
        }
        for (int index = 0; index < used.length; index++) {
            if (!used[index]) {
                return index;
            }
        }
        return 0;
    }

    /**
     * 单片伤害 = 2 + 半径 / 8。
     *
     * <p>半径 4（新手）每片 2.5，八片全中也只有 20 点；半径 42 每片 7.25。
     * 这样金系的强度上限由「片数 × 单发」，而不是靠某一片特别强。</p>
     */
    public static float damageFor(final ILing ling) {
        return 2.0F + ling.getRadius() / 8.0F;
    }
}
