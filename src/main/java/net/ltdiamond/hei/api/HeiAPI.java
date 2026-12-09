package net.ltdiamond.hei.api;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.metal.MetalControl;
import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.LingWorkRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.Optional;

/**
 * 对外门面（API）。
 *
 * <p>附属模组只需要依赖这个类，而不必了解内部的 Capability、注册表与公式细节。
 * 这里的签名视为<b>稳定契约</b>：改动会尽量保持向后兼容。</p>
 *
 * <p>当前提供：</p>
 * <ul>
 *     <li>取玩家的灵数据；</li>
 *     <li>查询/遍历所有灵做功；</li>
 *     <li>查询由空间半径推导的派生数值（灵力上限、金属片数量）。</li>
 * </ul>
 */
public final class HeiAPI {

    public static final String MOD_ID = HeiMod.MOD_ID;

    private HeiAPI() {
    }

    /** 取玩家的灵数据；玩家未挂载时返回空。 */
    public static Optional<ILing> ling(final Player player) {
        return player.getCapability(LingCapability.LING).resolve();
    }

    /** 是否存在指定 id 的灵做功。 */
    public static Optional<LingWork> work(final ResourceLocation id) {
        return LingWorkRegistry.byId(id);
    }

    /** 所有已注册的灵做功。 */
    public static Collection<LingWork> works() {
        return LingWorkRegistry.all();
    }

    /** 灵做功的注册 id。 */
    public static ResourceLocation idOf(final LingWork work) {
        return LingWorkRegistry.idOf(work);
    }

    /** 由空间半径推导灵力上限，与 {@link ILing#getMaxLing()} 保持一致。 */
    public static float maxLing(final int radius) {
        return 60.0F + 6.0F * radius;
    }

    /** 由空间半径推导可操控的金属片数量。 */
    public static int metalShards(final int radius) {
        return MetalControl.maxShards(radius);
    }
}
