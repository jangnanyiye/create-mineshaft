package com.jangnanyiye.createmineshaft.registry;

import com.jangnanyiye.createmineshaft.CreateMineshaft;
import com.jangnanyiye.createmineshaft.blockentity.MechanicalMineBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateMineshaft.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MechanicalMineBlockEntity>> MECHANICAL_MINE =
            BLOCK_ENTITIES.register("mechanical_mine", () -> BlockEntityType.Builder.of(
                    MechanicalMineBlockEntity::new, ModBlocks.MECHANICAL_MINE.get()).build(null));

    private ModBlockEntities() {}
}
