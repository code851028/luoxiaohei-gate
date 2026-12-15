package net.ltdiamond.hei.space;

import net.minecraft.world.phys.Vec3;

/**
 * 灵质空间的重力方向（docs/01 第 5.4 节：正常 / 反转 / 四向）。
 *
 * <p>主人的规则面板里可切换；方向与强度（{@link SpaceGravity}）相互独立。</p>
 */
public enum SpaceGravityDirection {

    /** 向下（原版重力方向）。 */
    DOWN(0, -1, 0),
    /** 向上（反转）。 */
    UP(0, 1, 0),
    /** 向北（-Z）。 */
    NORTH(0, 0, -1),
    /** 向南（+Z）。 */
    SOUTH(0, 0, 1),
    /** 向西（-X）。 */
    WEST(-1, 0, 0),
    /** 向东（+X）。 */
    EAST(1, 0, 0);

    private final int x;
    private final int y;
    private final int z;

    SpaceGravityDirection(final int x, final int y, final int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /** 下落方向向量（单位向量）。 */
    public Vec3 vector() {
        return new Vec3(this.x, this.y, this.z);
    }

    public String key() {
        return "space.hei.dir." + this.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static SpaceGravityDirection byName(final String name) {
        for (final SpaceGravityDirection direction : values()) {
            if (direction.name().equalsIgnoreCase(name)) {
                return direction;
            }
        }
        return DOWN;
    }
}
