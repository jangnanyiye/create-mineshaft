package com.jangnanyiye.createmineshaft.compat.electroenergetics;

import com.george_vi.electroenergetics.CEERegistries;
import com.george_vi.electroenergetics.devices.device.SimulatedDeviceType;
import com.jangnanyiye.createmineshaft.CreateMineshaft;
import com.jangnanyiye.createmineshaft.block.ElectrifiedMineBlock;
import com.jangnanyiye.createmineshaft.blockentity.ElectrifiedMineBlockEntity;
import com.jangnanyiye.createmineshaft.electrical.ElectrifiedMineDevice;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * All Create: Electro Energetics registrations live here. This class is only loaded when the
 * {@code electroenergetics} mod is present, so its block, item, block entity and simulated device
 * disappear cleanly in an instance without that optional dependency.
 */
public final class ElectroContent {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(BuiltInRegistries.BLOCK, CreateMineshaft.MOD_ID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.createItems(CreateMineshaft.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateMineshaft.MOD_ID);
    public static final DeferredRegister<SimulatedDeviceType<?>> DEVICE_TYPES =
            DeferredRegister.create(CEERegistries.SIMULATED_DEVICE_TYPE, CreateMineshaft.MOD_ID);

    public static final DeferredHolder<Block, ElectrifiedMineBlock> ELECTRIFIED_MINE =
            BLOCKS.register("electrified_mine", () -> new ElectrifiedMineBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f, 6.0f)
                            .sound(SoundType.METAL)));

    public static final DeferredHolder<Item, BlockItem> ELECTRIFIED_MINE_ITEM =
            ITEMS.register("electrified_mine", () -> new BlockItem(ELECTRIFIED_MINE.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectrifiedMineBlockEntity>>
            ELECTRIFIED_MINE_BLOCK_ENTITY = BLOCK_ENTITIES.register("electrified_mine",
            () -> BlockEntityType.Builder.of(ElectrifiedMineBlockEntity::new,
                    ELECTRIFIED_MINE.get()).build(null));

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final DeferredHolder<SimulatedDeviceType<?>, SimulatedDeviceType<ElectrifiedMineDevice>>
            ELECTRIFIED_MINE_DEVICE = DEVICE_TYPES.register("electrified_mine", () -> new SimulatedDeviceType(
            ResourceLocation.fromNamespaceAndPath(CreateMineshaft.MOD_ID, "electrified_mine"),
            (type, level, pos, savedData) -> new ElectrifiedMineDevice(level, pos, savedData, type),
            List.of(ELECTRIFIED_MINE.get())));

    private ElectroContent() {}

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        DEVICE_TYPES.register(modEventBus);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ELECTRIFIED_MINE_BLOCK_ENTITY.get(),
                (mine, side) -> mine.getItemHandler());
    }
}
