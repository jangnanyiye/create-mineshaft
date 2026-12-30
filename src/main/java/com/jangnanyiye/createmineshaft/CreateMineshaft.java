package com.jangnanyiye.createmineshaft;

import com.jangnanyiye.createmineshaft.compat.electroenergetics.ElectroContent;
import com.jangnanyiye.createmineshaft.config.MineConfig;
import com.jangnanyiye.createmineshaft.registry.ModBlockEntities;
import com.jangnanyiye.createmineshaft.registry.ModBlocks;
import com.jangnanyiye.createmineshaft.registry.ModCreativeTabs;
import com.jangnanyiye.createmineshaft.registry.ModItems;
import com.jangnanyiye.createmineshaft.registry.ModMenus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Create: Mineshaft.
 *
 * <p>The Mechanical Mine only needs Create. When FT's Geology is installed the same mine gains
 * its ore classification and large-outcrop region discovery. When Create: Electro Energetics is
 * installed, the Electrified Mine is registered as an additional machine.</p>
 */
@Mod(CreateMineshaft.MOD_ID)
public final class CreateMineshaft {

    public static final String MOD_ID = "create_mineshaft";

    public CreateMineshaft(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        if (ModList.get().isLoaded("electroenergetics")) {
            ElectroContent.register(modEventBus);
            ModCreativeTabs.setOptionalElectrifiedItem(ElectroContent.ELECTRIFIED_MINE_ITEM::get);
        }

        modEventBus.addListener(this::registerCapabilities);
        modContainer.registerConfig(ModConfig.Type.SERVER, MineConfig.SPEC,
                "create-mineshaft-server.toml");
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.MECHANICAL_MINE.get(),
                (mine, side) -> mine.getItemHandler());
        if (ModList.get().isLoaded("electroenergetics")) {
            ElectroContent.registerCapabilities(event);
        }
    }
}
