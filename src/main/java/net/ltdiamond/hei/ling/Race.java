package net.ltdiamond.hei.ling;

/**
 * 种族。
 *
 * <p>妖精：聚灵而生，天生御灵，死后化树。
 * 人类：需要觉醒才有灵，不受铁器克制。</p>
 */
public enum Race {

    /** 妖精。 */
    SPIRIT("race.hei.spirit"),
    /** 人类（觉醒者或未觉者）。 */
    HUMAN("race.hei.human");

    private final String key;

    Race(final String key) {
        this.key = key;
    }

    public String key() {
        return this.key;
    }

    public static Race byName(final String name) {
        // 旧存档里种族存的是 YAOLING（改名前的枚举名），这里兼容一下
        if ("yaoling".equalsIgnoreCase(name)) {
            return SPIRIT;
        }
        for (final Race race : values()) {
            if (race.name().equalsIgnoreCase(name)) {
                return race;
            }
        }
        return HUMAN;
    }
}
