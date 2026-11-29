package com.templenihility.world;

import java.util.Locale;

public enum TempleType {
    SHRINE(1, 8, 12, "神龛"),
    WAYSTATION(1, 10, 16, "守望哨塔"),
    CRYPT(2, 12, 18, "虚空地窖"),
    OBSERVATORY(2, 14, 18, "星盘观星台"),
    TEMPLE(2, 16, 26, "圣殿"),
    TEMPLE_COMPLEX(3, 30, 50, "圣殿群");

    private final int tier;
    private final int minSize;
    private final int maxSize;
    private final String chineseName;

    TempleType(int tier, int minSize, int maxSize, String chineseName) {
        this.tier = tier;
        this.minSize = minSize;
        this.maxSize = maxSize;
        this.chineseName = chineseName;
    }

    public int getTier() { return tier; }
    public int getMinSize() { return minSize; }
    public int getMaxSize() { return maxSize; }
    public String getChineseName() { return chineseName; }

    public static TempleType byNameOrDefault(String name, TempleType fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        try {
            return TempleType.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
