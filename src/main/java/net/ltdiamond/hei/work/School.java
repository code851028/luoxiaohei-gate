package net.ltdiamond.hei.work;

import net.minecraft.network.chat.Component;

/**
 * 六大系。
 *
 * <p>依据设定集：御灵、锁御、造物、生灵、心灵、空间。
 * 金木水火土属于 {@link Element}，是御灵系的分支，不是独立的系。</p>
 */
public enum School {

    /** 御灵系：控制物质灵，最基础最普遍。 */
    YULING("school.hei.yuling"),
    /** 锁御系：以御灵系为依托，制作法宝、灵器、灵阵。 */
    SUOYU("school.hei.suoyu"),
    /** 造物系：以御灵系为依托，重构物体、无中生有。 */
    ZAOWU("school.hei.zaowu"),
    /** 生灵系：控制生灵，强化常见、治愈稀有。 */
    SHENGLING("school.hei.shengling"),
    /** 心灵系：控制生灵，对应魂灵与思维。 */
    XINLING("school.hei.xinling"),
    /** 空间系：基于灵质空间，无法通过修炼获得。 */
    KONGJIAN("school.hei.kongjian");

    private final String key;

    School(final String key) {
        this.key = key;
    }

    public Component displayName() {
        return Component.translatable(this.key);
    }
}
