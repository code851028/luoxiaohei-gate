package net.ltdiamond.hei.scatter;

/**
 * 死后化树的规模分级。
 *
 * <p>原作：树的大小取决于死前灵的强度——风息化作的树可延展数百米、比肩大楼，
 * 而大多数妖精最终只是一株树苗。这里用空间半径作为「灵的强度」的代理量。</p>
 */
public enum TreeTier {

    /** 树苗：大多数人。 */
    SAPLING(0, 6, 1, 0),
    /** 小树。 */
    SMALL(7, 12, 4, 3),
    /** 大树。 */
    LARGE(13, 24, 10, 6),
    /** 巨树。 */
    GIANT(25, 36, 22, 10),
    /** 天树：比肩大楼（风息级）。 */
    /// 这里可以考虑使用主干、副干形成“伪森林”来从外观上美化
    SKY(37, 48, 36, 16);

    private final int minRadius;
    private final int maxRadius;
    private final int trunkHeight;
    private final int canopyRadius;

    TreeTier(final int minRadius, final int maxRadius, final int trunkHeight, final int canopyRadius) {
        this.minRadius = minRadius;
        this.maxRadius = maxRadius;
        this.trunkHeight = trunkHeight;
        this.canopyRadius = canopyRadius;
    }

    public int trunkHeight() {
        return this.trunkHeight;
    }

    public int canopyRadius() {
        return this.canopyRadius;
    }

    public static TreeTier of(final int radius) {
        for (final TreeTier tier : values()) {
            if (radius >= tier.minRadius && radius <= tier.maxRadius) {
                return tier;
            }
        }
        return radius < 0 ? SAPLING : SKY;
    }
}
