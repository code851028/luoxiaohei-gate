package net.ltdiamond.hei.ling;

/**
 * 拥有「空间」属性的灵。
 *
 * <p>空间系先天且极稀有（默认 1%），它的核心是灵质空间：半径、空间亲和、无主空间。
 * 这些能力不属于所有灵，所以放在子接口而不是 {@link ILing}。</p>
 */
public interface SpaceLing extends ILing {

    /** 是否拥有空间系亲和（先天，稀有）。 */
    boolean hasSpaceAffinity();

    void setSpaceAffinity(boolean value);
}
