package com.jangnanyiye.createmineshaft.registry;

import com.jangnanyiye.createmineshaft.CreateMineshaft;
import com.jangnanyiye.createmineshaft.block.MechanicalMineBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(BuiltInRegistries.BLOCK, CreateMineshaft.MOD_ID);

    public static final DeferredHolder<Block, MechanicalMineBlock> MECHANICAL_MINE =
            BLOCKS.register("mechanical_mine", () -> new MechanicalMineBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f, 6.0f)
                            .sound(SoundType.METAL)));

    private ModBlocks() {}
}
