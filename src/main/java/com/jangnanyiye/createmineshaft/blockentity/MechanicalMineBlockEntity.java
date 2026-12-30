package com.jangnanyiye.createmineshaft.blockentity;

import com.jangnanyiye.createmineshaft.config.MineConfig;
import com.jangnanyiye.createmineshaft.menu.MineMenu;
import com.jangnanyiye.createmineshaft.mining.MineBlockEntity;
import com.jangnanyiye.createmineshaft.mining.MineLogic;
import com.jangnanyiye.createmineshaft.mining.MineMenuData;
import com.jangnanyiye.createmineshaft.mining.MineStatus;
import com.jangnanyiye.createmineshaft.registry.ModBlockEntities;
import com.jangnanyiye.createmineshaft.storage.BigItemSlot;
import com.jangnanyiye.createmineshaft.storage.MineItemHandler;
import com.jangnanyiye.createmineshaft.storage.MineStorage;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Rotational mine driven by Create's kinetic network. */
public final class MechanicalMineBlockEntity extends KineticBlockEntity implements MineBlockEntity, MenuProvider {

    private final MineLogic logic = new MineLogic();
    private final MineItemHandler itemHandler = new MineItemHandler(logic.storage());
    private final MineMenuData menuData = new MineMenuData(this::menuValue);
    private int lastGuiWatts;

    public MechanicalMineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        logic.setChangedListener(this::setChanged);
    }

    public MechanicalMineBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.MECHANICAL_MINE.get(), pos, state);
    }

    public MineItemHandler getItemHandler() {
        return itemHandler;
    }

    @Override
    public MineLogic mineLogic() {
        return logic;
    }

    @Override
    public boolean canInteract(Player player) {
        return !player.isSpectator() && player.distanceToSqr(worldPosition.getX() + 0.5,
                worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public float calculateStressApplied() {
        float impact = MineConfig.MECHANICAL_STRESS_IMPACT.get().floatValue();
        this.lastStressApplied = impact;
        return impact;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel serverLevel) || isRemoved()) {
            return;
        }
        float speed = getSpeed();
        boolean overStressed = isOverStressed();
        boolean powered = !overStressed && Math.abs(speed) > 1.0E-4f;
        int ticksPerBlock = Math.max(1, MineConfig.MECHANICAL_TICKS_PER_BLOCK.get());
        double workPerTick = powered ? Math.abs(speed) / 32.0 / ticksPerBlock : 0.0;
        logic.serverTick(serverLevel, worldPosition, powered, overStressed, workPerTick, 1.0);
        lastGuiWatts = Math.round(Math.abs(speed));
    }

    private int menuValue(int index) {
        if (index == MineMenuData.STATUS) {
            return logic.status().ordinal();
        }
        if (index == MineMenuData.REMAINING) {
            return logic.completedChunks();
        }
        if (index == MineMenuData.TARGET_TOTAL) {
            return logic.totalChunks();
        }
        if (index == MineMenuData.VISIBLE_BUFFERS) {
            return logic.storage().visibleBuffers();
        }
        if (index == MineMenuData.ACTIVE_BUFFERS) {
            return logic.storage().storedVariantCount();
        }
        if (index == MineMenuData.FILLER_LO || index == MineMenuData.FILLER_HI) {
            return split(logic.storage().filler().getCount(), index == MineMenuData.FILLER_LO);
        }
        if (index >= MineMenuData.BUFFER_LO && index < MineMenuData.BUFFER_LO + MineStorage.PAGE_SIZE * 2) {
            int offset = index - MineMenuData.BUFFER_LO;
            int buffer = offset / 2;
            BigItemSlot slot = logic.storage().visibleSlot(buffer);
            long count = slot == null ? 0L : slot.getCount();
            return split(count, (offset & 1) == 0);
        }
        if (index == MineMenuData.EXTRA_A) {
            return lastGuiWatts;
        }
        if (index == MineMenuData.EXTRA_B) {
            return capacity > 0.0f ? Math.round(Math.min(1.0f, stress / capacity) * 1000.0f) : 0;
        }
        if (index == MineMenuData.PROGRESS) {
            return (int) Math.max(0.0, Math.min(1000.0, logic.getWork() * 1000.0));
        }
        if (index == MineMenuData.FLAGS) {
            return 0;
        }
        if (index == MineMenuData.PAGE) {
            return logic.storage().currentPage();
        }
        if (index == MineMenuData.PAGE_COUNT) {
            return logic.storage().pageCount();
        }
        return 0;
    }

    private static int split(long value, boolean low) {
        return low ? (int) value : (int) (value >>> 32);
    }

    @Override
    public void invalidate() {
        if (level instanceof ServerLevel serverLevel) {
            logic.releaseTickets(serverLevel, worldPosition);
        }
        super.invalidate();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (!clientPacket) {
            CompoundTag mine = new CompoundTag();
            logic.save(mine, registries);
            tag.put("VeinMine", mine);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (!clientPacket && tag.contains("VeinMine")) {
            logic.load(tag.getCompound("VeinMine"), registries);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.create_mineshaft.mechanical_mine");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MineMenu(id, inventory, logic, menuData,
                ContainerLevelAccess.create(level, worldPosition));
    }
}
