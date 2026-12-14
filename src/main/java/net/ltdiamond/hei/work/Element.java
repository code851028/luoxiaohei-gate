package net.ltdiamond.hei.work;

import net.ltdiamond.hei.HeiMod;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 御灵系的属性分支。
 *
 * <p>原作：古法御灵分为金、木、水、火、土五系。但「五系」是**原作已给出的五个**，
 * 不是「只能有五个」——附属模组或后续内容完全可能引入新的御灵分支。
 * 所以这里不再是 {@code enum}，而是一个带注册入口的不可变值对象：</p>
 *
 * <pre>{@code
 * // 别的模组可以在自己的构造期追加属性
 * Element.register(new ResourceLocation("othermod", "wind"),
 *                  "element.othermod.wind");
 * }</pre>
 *
 * <p>身份按 {@link ResourceLocation} 比较；{@link #name()} 返回短名，
 * 旧代码里写 {@code Element.METAL.name()} 的地方仍得到 {@code "metal"}。</p>
 *
 * <p>注意：这不是 Forge 注册表，而是进程内的静态表。原因见 docs/08：
 * 自定义 Forge 注册表必须自建表，而属性是纯数据、不需要网络同步与数据包重载；
 * 若以后需要数据包定义属性，再迁到注册表也不迟。</p>
 */
public final class Element {

    private static final Map<ResourceLocation, Element> BY_ID = new LinkedHashMap<>();
    private static final List<Element> VALUES = new ArrayList<>();

    /** 金。 */
    public static final Element METAL = register("metal", "element.hei.metal");
    /** 木。 */
    public static final Element WOOD = register("wood", "element.hei.wood");
    /** 水。 */
    public static final Element WATER = register("water", "element.hei.water");
    /** 火。 */
    public static final Element FIRE = register("fire", "element.hei.fire");
    /** 土。 */
    public static final Element EARTH = register("earth", "element.hei.earth");

    private final ResourceLocation id;
    private final String nameKey;

    private Element(final ResourceLocation id, final String nameKey) {
        this.id = id;
        this.nameKey = nameKey;
    }

    /** 在本模组命名空间下登记一个属性。 */
    public static synchronized Element register(final String path, final String nameKey) {
        return register(new ResourceLocation(HeiMod.MOD_ID, path), nameKey);
    }

    /**
     * 登记一个属性。
     *
     * <p>同一个 id 重复登记返回已有实例，不会产生「两个同名但不等」的属性——
     * 否则 NBT 比对与 switch 判断都会悄悄失配。</p>
     */
    public static synchronized Element register(final ResourceLocation id, final String nameKey) {
        final Element existing = BY_ID.get(id);
        if (existing != null) {
            return existing;
        }
        final Element element = new Element(id, nameKey);
        BY_ID.put(id, element);
        VALUES.add(element);
        return element;
    }

    /** 完整 id，例如 {@code hei:metal}。 */
    public ResourceLocation id() {
        return this.id;
    }

    /** 语言键，例如 {@code element.hei.metal}。 */
    public String nameKey() {
        return this.nameKey;
    }

    /** 短名，旧代码里的 {@code Element.METAL.name()} 兼容。 */
    public String name() {
        return this.id.getPath();
    }

    public Component displayName() {
        return Component.translatable(this.nameKey);
    }

    /** 按完整 id 查。 */
    public static Element byId(final ResourceLocation id) {
        return id == null ? null : BY_ID.get(id);
    }

    /**
     * 按名字查，兼容多种写法：
     * {@code hei:metal}、{@code metal}、{@code METAL}，以及旧存档里的枚举名 {@code METAL}。
     *
     * @return 找不到时返回 null
     */
    public static Element byName(final String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        final String trimmed = raw.trim();
        final ResourceLocation direct = ResourceLocation.tryParse(trimmed);
        if (direct != null) {
            final Element found = BY_ID.get(direct);
            if (found != null) {
                return found;
            }
            // "metal" 会被解析成 minecraft:metal，这里退回本模组命名空间
            if ("minecraft".equals(direct.getNamespace())) {
                final Element fallback = BY_ID.get(
                        new ResourceLocation(HeiMod.MOD_ID, direct.getPath().toLowerCase(Locale.ROOT)));
                if (fallback != null) {
                    return fallback;
                }
            }
        }
        // 旧存档：NBT 里存的是枚举名 "METAL"
        return BY_ID.get(new ResourceLocation(HeiMod.MOD_ID, trimmed.toLowerCase(Locale.ROOT)));
    }

    /** 全部已登记属性，按登记顺序。 */
    public static List<Element> values() {
        return Collections.unmodifiableList(VALUES);
    }

    @Override
    public String toString() {
        return this.id.toString();
    }
}
