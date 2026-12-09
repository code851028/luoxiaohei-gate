package net.ltdiamond.hei.metal;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.resources.ResourceLocation;

/**
 * 金系共用的常量与数值。
 */
public final class MetalControl {

    /** 金系熟练度在 {@code ILing} 中的键。键位解锁以此为准。 */
    public static final ResourceLocation MASTERY_KEY = new ResourceLocation(HeiMod.MOD_ID, "metal_control");

    /** 金属片总上限（原作：无限的八块金属片）。 */
    public static final int MAX_SHARDS = 8;

    /**
     * 当前可同时操控的金属片数量。
     *
     * <p>入门只有 <b>1 片</b>，随空间半径成长，到半径 42 时达到 8 片：</p>
     * <pre>
     *   shards = clamp(1 + 半径 / 6, 1, 8)
     * </pre>
     *
     * <table border="1">
     *     <caption>成长表</caption>
     *     <tr><th>半径</th><td>4–5</td><td>6–11</td><td>12–17</td><td>18–23</td><td>24–29</td><td>30–35</td><td>36–41</td><td>42+</td></tr>
     *     <tr><th>片数</th><td>1</td><td>2</td><td>3</td><td>4</td><td>5</td><td>6</td><td>7</td><td>8</td></tr>
     * </table>
     */
    public static int maxShards(final int radius) {
        return Math.max(1, Math.min(MAX_SHARDS, 1 + radius / 6));
    }

    private MetalControl() {
    }
}
