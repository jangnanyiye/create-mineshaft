package com.jangnanyiye.createmineshaft.registry;

import com.jangnanyiye.createmineshaft.CreateMineshaft;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.createItems(CreateMineshaft.MOD_ID);

    public static final DeferredHolder<Item, BlockItem> MECHANICAL_MINE =
            ITEMS.register("mechanical_mine", () -> new BlockItem(ModBlocks.MECHANICAL_MINE.get(), new Item.Properties()));

    private ModItems() {}
}
