package com.kyroxova.storageplus.cabinets;

public enum CabinetType {
    UTILITY("utility_cabinet", "utility_cabinet", 5.0F, 10.0F, 108, false),
    GOLD_UTILITY("utility_cabinet_gold", "utility_cabinet_gold", 3.0F, 6.0F, 162, false),
    DIAMOND_UTILITY("utility_cabinet_diamond", "utility_cabinet_diamond", 5.0F, 12.0F, 324, false),
    ADVANCED_UTILITY("advanced_utility_cabinet", "advanced_utility_cabinet", 5.0F, 10.0F, 216, true),
    ADVANCED_GOLD_UTILITY("advanced_utility_cabinet_gold", "advanced_utility_cabinet_gold", 3.0F, 6.0F, 378, true),
    ADVANCED_DIAMOND_UTILITY("advanced_utility_cabinet_diamond", "advanced_utility_cabinet_diamond", 5.0F, 12.0F, 702, true);

    public static final int VISIBLE_ROWS = 6;
    public static final int VISIBLE_COLS = 9;
    public static final int VISIBLE_SLOTS = VISIBLE_ROWS * VISIBLE_COLS; // 54

    private final String name;
    private final String registryName;
    private final float hardness;
    private final float resistance;
    private final int maxCapacity;
    private final boolean advanced;

    CabinetType(String name, String registryName, float hardness, float resistance, int maxCapacity, boolean advanced) {
        this.name = name;
        this.registryName = registryName;
        this.hardness = hardness;
        this.resistance = resistance;
        this.maxCapacity = maxCapacity;
        this.advanced = advanced;
    }

    public String getName() {
        return name;
    }

    public String getRegistryName() {
        return registryName;
    }

    public float getHardness() {
        return hardness;
    }

    public float getResistance() {
        return resistance;
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }

    public boolean isAdvanced() {
        return advanced;
    }
}
