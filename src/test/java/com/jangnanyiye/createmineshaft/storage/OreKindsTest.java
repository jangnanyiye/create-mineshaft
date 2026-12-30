package com.jangnanyiye.createmineshaft.storage;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OreKindsTest {

    private static ResourceLocation id(String value) {
        return ResourceLocation.tryParse(value);
    }

    @Test
    void commonMineralTagWinsOverLegacyGoldOresTag() {
        String kind = OreKinds.pick(List.of(
                id("minecraft:gold_ores"),
                id("c:ores/gold"),
                id("c:ores")), id("fts_geology:gold_quartz"));
        assertEquals("tag:c:ores/gold", kind);
    }

    @Test
    void legacyGoldOresTagIsUsedWhenNoCommonTagExists() {
        String kind = OreKinds.pick(List.of(id("minecraft:gold_ores")), id("mod:gold"));
        assertEquals("tag:minecraft:gold_ores", kind);
    }

    @Test
    void unrelatedTagsFallBackToTheItemId() {
        String kind = OreKinds.pick(List.of(
                id("c:ores"),
                id("c:ores_in_ground/stone"),
                id("minecraft:mineable/pickaxe")), id("minecraft:raw_gold"));
        assertEquals("item:minecraft:raw_gold", kind);
    }
}
