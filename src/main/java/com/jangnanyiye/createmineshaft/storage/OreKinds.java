package com.jangnanyiye.createmineshaft.storage;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Resolves the storage page kind of an ore.
 *
 * <p>The common {@code c:ores/<mineral>} tag is preferred first. For FT's Geology this groups
 * every gold-bearing rock and reef variant ({@code c:ores/gold}) on one page. Tags such as
 * {@code minecraft:gold_ores} or old-style {@code c:gold_ores} are used when no common group
 * exists. Anything untagged falls back to its own item (or block) id, so modded ores never need
 * to be listed in this addon.</p>
 */
public final class OreKinds {

    private OreKinds() {}

    /** The page kind of the block that is being mined, so raw-metal drops stay on its page too. */
    public static String kindFor(BlockState state) {
        Item item = state.getBlock().asItem();
        if (item == Items.AIR) {
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            return "block:" + blockId;
        }
        return kindFor(new ItemStack(item));
    }

    public static String kindFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return "item:minecraft:air";
        }
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return pick(stack.getTags().map(tag -> tag.location()).toList(), itemId);
    }

    /**
     * Chooses a stable group key from the item's tags. Kept separate from registry access so the
     * precedence rules can be unit tested directly.
     */
    public static String pick(List<ResourceLocation> tags, ResourceLocation itemId) {
        ResourceLocation common = null;
        ResourceLocation legacy = null;
        for (ResourceLocation tag : tags) {
            String path = tag.getPath();
            if ("c".equals(tag.getNamespace()) && path.startsWith("ores/") && path.length() > 5) {
                if (common == null || tag.toString().compareTo(common.toString()) < 0) {
                    common = tag;
                }
            } else if (path.endsWith("_ores")) {
                if (legacy == null || tag.toString().compareTo(legacy.toString()) < 0) {
                    legacy = tag;
                }
            }
        }
        if (common != null) {
            return "tag:" + common;
        }
        if (legacy != null) {
            return "tag:" + legacy;
        }
        return "item:" + itemId;
    }
}
