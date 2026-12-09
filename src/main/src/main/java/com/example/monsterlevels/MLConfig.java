package com.example.monsterlevels;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public class MLConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue MOB_XP_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue ITEM_REQ_DIVISOR;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> EXCLUDED_MODS;
    public static final ForgeConfigSpec.DoubleValue MINING_SPEED_PER_LEVEL;
    public static final ForgeConfigSpec.DoubleValue COMBAT_DAMAGE_PER_LEVEL;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("general");
        MOB_XP_MULTIPLIER = b
                .comment("How many times more XP orbs monsters drop")
                .defineInRange("mobXpMultiplier", 3, 1, 1000);
        ITEM_REQ_DIVISOR = b
                .comment("Item durability divided by this = skill level needed to use the item")
                .defineInRange("itemRequirementDivisor", 50, 1, 100000);
        EXCLUDED_MODS = b
                .comment("Mod ids whose items ignore skill requirements, for example a magic mod")
                .defineList("excludedModIds", List.<String>of(), o -> o instanceof String);
        b.pop();

        b.push("skills");
        MINING_SPEED_PER_LEVEL = b
                .comment("Mining speed bonus per Mining level (0.005 = 0.5%)")
                .defineInRange("miningSpeedPerLevel", 0.005, 0.0, 10.0);
        COMBAT_DAMAGE_PER_LEVEL = b
                .comment("Damage bonus per Combat level (0.005 = 0.5%)")
                .defineInRange("combatDamagePerLevel", 0.005, 0.0, 10.0);
        b.pop();

        SPEC = b.build();
    }
}
