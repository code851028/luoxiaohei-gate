package net.ltdiamond.hei.work;

import com.mojang.logging.LogUtils;
import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.work.impl.CutWork;
import net.ltdiamond.hei.work.impl.DevourWork;
import net.ltdiamond.hei.work.impl.DomainWork;
import net.ltdiamond.hei.work.impl.GrowWoodWork;
import net.ltdiamond.hei.work.impl.LiftWork;
import net.ltdiamond.hei.work.impl.PushWork;
import net.ltdiamond.hei.work.impl.TeleportWork;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.NewRegistryEvent;
import net.minecraftforge.registries.RegistryBuilder;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 灵做功注册器。
 *
 * <p>使用独立的 {@code hei:ling_work} 注册表，而不是硬编码枚举：
 * 后续可以通过数据包或附属模组追加新的做功方式。注册项在
 * {@code FMLCommonSetupEvent} 后由 {@link #bake()} 建立索引。</p>
 *
 * <p>每个做功都必须实现 {@link LingWork}，并通过 {@link #WORKS} 注册。</p>
 */
public final class LingWorkRegistry {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** 注册表键：{@code hei:ling_work}。 */
    public static final ResourceKey<Registry<LingWork>> KEY =
            ResourceKey.createRegistryKey(new ResourceLocation(HeiMod.MOD_ID, "ling_work"));

    public static final DeferredRegister<LingWork> WORKS =
            DeferredRegister.create(KEY, HeiMod.MOD_ID);

    /** 御灵系：托物。 */
    public static final RegistryObject<LingWork> LIFT = WORKS.register("lift", LiftWork::new);
    /** 御灵系：切割。 */
    public static final RegistryObject<LingWork> CUT = WORKS.register("cut", CutWork::new);
    /** 御灵系：推物。 */
    public static final RegistryObject<LingWork> PUSH = WORKS.register("push", PushWork::new);
    /** 御灵·木：生成木制方块。 */
    public static final RegistryObject<LingWork> GROW_WOOD = WORKS.register("grow_wood", GrowWoodWork::new);
    /** 空间系：传送。 */
    public static final RegistryObject<LingWork> TELEPORT = WORKS.register("teleport", TeleportWork::new);
    /** 空间系：吞噬。 */
    public static final RegistryObject<LingWork> DEVOUR = WORKS.register("devour", DevourWork::new);
    /** 空间系：领域。 */
    public static final RegistryObject<LingWork> DOMAIN = WORKS.register("domain", DomainWork::new);

    private static final Map<ResourceLocation, LingWork> BY_ID = new LinkedHashMap<>();

    private LingWorkRegistry() {
    }

    /**
     * 创建 {@code hei:ling_work} 注册表本身。
     *
     * <p><b>必须</b>在 {@link NewRegistryEvent} 里创建：Forge 只有在事件流里才会
     * 把自定义注册表塞进 {@code RegistryManager}，而 {@link RegistryObject}
     * 的「注册表是否存在」校验是在注册事件结束后统一跑的。少了这一步，
     * 客户端启动会直接崩在 {@code GameData.postRegisterEvents}，
     * 报 “Unable to find registry with key hei:ling_work”。</p>
     */
    public static void newRegistry(final NewRegistryEvent event) {
        event.create(RegistryBuilder.of(KEY.location()));
    }

    /** 在注册事件之后建立 id → 实例的索引。 */
    public static void bake() {
        BY_ID.clear();
        for (final RegistryObject<LingWork> object : WORKS.getEntries()) {
            BY_ID.put(object.getId(), object.get());
        }
        LOGGER.info("[hei] 灵做功注册完成：{} 项", BY_ID.size());
    }

    public static Collection<LingWork> all() {
        return BY_ID.values();
    }

    public static Optional<LingWork> byId(final ResourceLocation id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    @Nullable
    public static ResourceLocation idOf(final LingWork work) {
        for (final Map.Entry<ResourceLocation, LingWork> entry : BY_ID.entrySet()) {
            if (entry.getValue() == work) {
                return entry.getKey();
            }
        }
        return null;
    }
}
