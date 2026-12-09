package net.ltdiamond.hei.work;

/**
 * 御灵系的五行分支。
 *
 * <p>原作：古法御灵分为金、木、水、火、土五系，其中金土相近甚至互通，
 * 水柔和多变，火最难控制，木则与生灵息息相关。非御灵系的工作不填此字段。</p>
 */
public enum Element {

    METAL("element.hei.metal"),
    WOOD("element.hei.wood"),
    WATER("element.hei.water"),
    FIRE("element.hei.fire"),
    EARTH("element.hei.earth");

    private final String key;

    Element(final String key) {
        this.key = key;
    }

    public String key() {
        return this.key;
    }
}
