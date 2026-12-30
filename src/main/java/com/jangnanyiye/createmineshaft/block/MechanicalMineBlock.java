package com.jangnanyiye.createmineshaft.block;

import com.jangnanyiye.createmineshaft.blockentity.MechanicalMineBlockEntity;
import com.jangnanyiye.createmineshaft.registry.ModBlockEntities;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Kinetic machine block. A shaft enters from the side opposite its facing. */
public final class MechanicalMineBlock extends HorizontalKineticBlock
        implements IBE<MechanicalMineBlockEntity> {

    public MechanicalMineBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(HORIZONTAL_FACING).getOpposite();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (AllItems.WRENCH.isIn(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return openItemMenu(level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        // Let Create's wrench and other tool events handle a non-empty hand first.
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof MechanicalMineBlockEntity mine) {
            serverPlayer.openMenu(mine);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static ItemInteractionResult openItemMenu(Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof MechanicalMineBlockEntity mine) {
            serverPlayer.openMenu(mine);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public Class<MechanicalMineBlockEntity> getBlockEntityClass() {
        return MechanicalMineBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MechanicalMineBlockEntity> getBlockEntityType() {
        return ModBlockEntities.MECHANICAL_MINE.get();
    }
}
