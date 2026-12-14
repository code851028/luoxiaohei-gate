package net.ltdiamond.hei.ling;

import net.ltdiamond.hei.work.Element;

/**
 * 拥有「御灵」属性的灵。
 *
 * <p>不是所有灵都有御灵分支：空间灵的核心是灵质空间，御灵灵才有金木水火土的偏向。
 * 所以属性不放在 {@link ILing} 上，而是放在这个子接口里，用
 * {@code ling instanceof YulingLing} 判断。</p>
 */
public interface YulingLing extends ILing {

    /** 御灵分支（永不为 null；默认金）。 */
    Element getElement();

    /** 设置御灵分支；传 null 时回落到金。 */
    void setElement(Element element);
}
