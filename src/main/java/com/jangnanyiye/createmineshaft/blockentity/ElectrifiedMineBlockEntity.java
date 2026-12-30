package com.jangnanyiye.createmineshaft.blockentity;

import com.jangnanyiye.createmineshaft.config.MineConfig;
import com.jangnanyiye.createmineshaft.compat.electroenergetics.ElectroContent;
import com.jangnanyiye.createmineshaft.menu.MineMenu;
import com.jangnanyiye.createmineshaft.mining.MineBlockEntity;
import com.jangnanyiye.createmineshaft.mining.MineLogic;
import com.jangnanyiye.createmineshaft.mining.MineMenuData;
import com.jangnanyiye.createmineshaft.storage.BigItemSlot;
import com.jangnanyiye.createmineshaft.storage.MineItemHandler;
import com.jangnanyiye.createmineshaft.storage.MineStorage;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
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

import java.util.List;

/** Mine powered by the AC network from Create: Electro Energetics. */
public final class ElectrifiedMineBlockEntity extends SmartBlockEntity implements MineBlockEntity, MenuProvider {

    private final MineLogic logic = new MineLogic();
    private final MineItemHandler itemHandler = new MineItemHandler(logic.storage());
    private final MineMenuData menuData = new MineMenuData(this::menuValue);
    private float voltage;
    private double suppliedWatts;

    public ElectrifiedMineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        logic.setChangedListener(this::setChanged);
    }

    public ElectrifiedMineBlockEntity(BlockPos pos, BlockState state) {
        this(ElectroContent.ELECTRIFIED_MINE_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    /** Called by the simulated electrical device after each grid solve. */
    public void updateElectrical(float rmsVoltage, double watts) {
        this.voltage = Float.isFinite(rmsVoltage) ? Math.max(0.0f, rmsVoltage) : 0.0f;
        this.suppliedWatts = Double.isFinite(watts) ? Math.max(0.0, watts) : 0.0;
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
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel serverLevel) || isRemoved()) {
            return;
        }
        double energyPerBlock = Math.max(1.0, MineConfig.ELECTRICAL_ENERGY_PER_BLOCK.get());
        double workCap = Math.max(1.0, MineConfig.ELECTRICAL_BUFFER_MULTIPLIER.get());
        boolean powered = voltage >= MineConfig.ELECTRICAL_MIN_VOLTAGE.get() && suppliedWatts > 0.0;
        double workPerTick = powered ? suppliedWatts / energyPerBlock : 0.0;
        logic.serverTick(serverLevel, worldPosition, powered, false, workPerTick, workCap);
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
            BigItemSlot slot = logic.storage().visibleSlot(offset / 2);
            long count = slot == null ? 0L : slot.getCount();
            return split(count, (offset & 1) == 0);
        }
        if (index == MineMenuData.EXTRA_A) {
            return (int) Math.min(Integer.MAX_VALUE, Math.round(suppliedWatts));
        }
        if (index == MineMenuData.EXTRA_B) {
            return Math.round(voltage * 10.0f);
        }
        if (index == MineMenuData.PROGRESS) {
            return (int) Math.max(0.0, Math.min(1000.0, logic.getWork() * 1000.0));
        }
        if (index == MineMenuData.FLAGS) {
            return 1;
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
        return Component.translatable("block.create_mineshaft.electrified_mine");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MineMenu(id, inventory, logic, menuData,
                ContainerLevelAccess.create(level, worldPosition));
    }
}
