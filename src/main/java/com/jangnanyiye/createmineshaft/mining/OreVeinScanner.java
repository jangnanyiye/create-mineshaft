package com.jangnanyiye.createmineshaft.mining;

import com.jangnanyiye.createmineshaft.compat.ftsgeology.FtsGeologyCompat;
import com.jangnanyiye.createmineshaft.config.MineConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.Tags;

import java.util.List;

/**
 * Ore classification and harvest rules shared by the region traversal.
 *
 * <p>With FT's Geology installed its classifier recognises the mod's own minerals as well as
 * every ore carrying the common {@code c:ores} tag, and excludes loose pieces carried downstream
 * by a large ore body. Without FT's Geology the common {@code c:ores} block tag is used instead.
 * No block ids are hard-coded for either path.</p>
 */
public final class OreVeinScanner {

    private OreVeinScanner() {}

    public static boolean isOre(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        if (ModList.get().isLoaded("fts_geology")) {
            return FtsGeologyCompat.isOre(state);
        }
        return state.is(Tags.Blocks.ORES);
    }

    /**
     * The machine's harvest. By default a Silk Touch pickaxe is supplied, so an ore block is
     * stored as the raw ore block itself and all Fortune / experience / byproduct decisions are
     * left to downstream processing machines. With {@code outputOreBlocks = false} the old plain
     * pickaxe drops (no Fortune, no Silk Touch) are used instead.
     */
    public static List<ItemStack> dropsFor(ServerLevel level, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        if (MineConfig.OUTPUT_ORE_BLOCKS.get()) {
            tool.enchant(level.registryAccess().holderOrThrow(Enchantments.SILK_TOUCH), 1);
        }
        return Block.getDrops(state, level, pos, blockEntity, null, tool);
    }
}
