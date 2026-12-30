package com.jangnanyiye.createmineshaft.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server-side balance, harvest and lazy chunk-loading settings. */
public final class MineConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue PREFETCH_CHUNKS;
    public static final ModConfigSpec.BooleanValue OUTPUT_ORE_BLOCKS;
    public static final ModConfigSpec.DoubleValue MECHANICAL_STRESS_IMPACT;
    public static final ModConfigSpec.IntValue MECHANICAL_TICKS_PER_BLOCK;
    public static final ModConfigSpec.DoubleValue ELECTRICAL_MIN_VOLTAGE;
    public static final ModConfigSpec.DoubleValue ELECTRICAL_RESISTANCE;
    public static final ModConfigSpec.DoubleValue ELECTRICAL_ENERGY_PER_BLOCK;
    public static final ModConfigSpec.DoubleValue ELECTRICAL_BUFFER_MULTIPLIER;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("veinSearch");
        OUTPUT_ORE_BLOCKS = builder
                .comment("When true (default) the mine harvests with Silk Touch and stores the ore block itself.",
                        "This leaves Fortune, experience and byproduct handling to downstream processing machines.",
                        "Set to false to use the old no-Fortune loot drops (raw metals, nuggets, gems, coal, etc.).")
                .define("outputOreBlocks", true);
        PREFETCH_CHUNKS = builder
                .comment("How many upcoming chunks in the region order are loaded ahead of the current one.",
                        "The current chunk is always loaded; 0 disables preloading, 1 (default) keeps at most",
                        "two chunks loaded per working mine. Chunks are processed strictly in X-then-Z order.")
                .defineInRange("prefetchChunks", 1, 0, 4);
        builder.pop();

        builder.push("mechanicalMine");
        MECHANICAL_STRESS_IMPACT = builder
                .comment("Create stress impact in SU per RPM. At 32 RPM this is 32 times this value.")
                .defineInRange("stressImpact", 8.0, 0.0, 1024.0);
        MECHANICAL_TICKS_PER_BLOCK = builder
                .comment("Ticks needed to remove one ore at 32 RPM. Higher RPM scales the work linearly.")
                .defineInRange("ticksPerBlockAt32Rpm", 40, 2, 1200);
        builder.pop();

        builder.push("electrifiedMine");
        ELECTRICAL_MIN_VOLTAGE = builder
                .comment("Minimum RMS voltage at which the Electrified Mine operates.")
                .defineInRange("minimumVoltage", 24.0, 1.0, 100000.0);
        ELECTRICAL_RESISTANCE = builder
                .comment("Internal resistance in ohms. The load drawing from the grid is V^2 / R watts.")
                .defineInRange("resistanceOhms", 8.0, 0.1, 10000.0);
        ELECTRICAL_ENERGY_PER_BLOCK = builder
                .comment("Electrical energy needed to remove one ore, in joule-equivalents (watt-ticks).")
                .defineInRange("energyPerBlock", 4800.0, 20.0, 10000000.0);
        ELECTRICAL_BUFFER_MULTIPLIER = builder
                .comment("Internal energy buffer size as a multiple of energyPerBlock.")
                .defineInRange("energyBufferMultiplier", 2.0, 1.0, 8.0);
        builder.pop();

        SPEC = builder.build();
    }

    private MineConfig() {}
}
