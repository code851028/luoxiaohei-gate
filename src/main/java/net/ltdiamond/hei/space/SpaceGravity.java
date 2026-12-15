package net.ltdiamond.hei.space;

/**
 * 灵质空间的重力规则。
 *
 * <p>原作里空间主人可以自由制定规则、改变引力方向——M1 先做「强度」这一维，
 * 方向（反转/侧向）留给 M2 的规则面板。</p>
 */
public enum SpaceGravity {

    /** 正常重力。 */
    NORMAL(0.0D),
    /** 低重力：下落更慢。 */
    LOW(0.04D),
    /** 零重力：漂浮。 */
    ZERO(0.0D),
    /** 高重力：下落更快。 */
    HIGH(-0.06D);

    private final double lift;

    SpaceGravity(final double lift) {
        this.lift = lift;
    }

    /** 每 tick 施加的垂直补偿量（正为向上）。 */
    public double lift() {
        return this.lift;
    }

    /** 语言键，例如 {@code space.hei.grav.low}。 */
    public String key() {
        return "space.hei.grav." + this.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static SpaceGravity byName(final String name) {
        for (final SpaceGravity gravity : values()) {
            if (gravity.name().equalsIgnoreCase(name)) {
                return gravity;
            }
        }
        return NORMAL;
    }
}
