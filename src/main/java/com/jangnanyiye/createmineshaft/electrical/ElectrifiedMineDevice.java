package com.jangnanyiye.createmineshaft.electrical;

import com.george_vi.electroenergetics.devices.device.DevicesSavedData;
import com.george_vi.electroenergetics.devices.device.SimulatedDeviceType;
import com.george_vi.electroenergetics.foundation.device.SimpleElectricalDevice;
import com.george_vi.electroenergetics.simulation.BridgeCollector;
import com.george_vi.electroenergetics.simulation.SimulationResults;
import com.jangnanyiye.createmineshaft.blockentity.ElectrifiedMineBlockEntity;
import com.jangnanyiye.createmineshaft.config.MineConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A two-terminal resistive load on the Electro Energetics simulated grid. The mine is modeled as
 * a resistor, so its draw is V^2/R at the RMS voltage between its two terminals.
 */
public final class ElectrifiedMineDevice extends SimpleElectricalDevice {

    private ElectrifiedMineBlockEntity mine;

    public ElectrifiedMineDevice(Level level, BlockPos pos, DevicesSavedData deviceSD,
                                 SimulatedDeviceType<?> type) {
        super(level, pos, deviceSD, type);
    }

    @Override
    public void preTick(BridgeCollector bridges) {
        bridges.builder(this.pos).resistor(0, 1, MineConfig.ELECTRICAL_RESISTANCE.get());
    }

    @Override
    public void postTick(SimulationResults results) {
        double resistance = Math.max(0.0001, MineConfig.ELECTRICAL_RESISTANCE.get());
        double voltage = Math.abs(results.getVoltageAt(this.pos, 0, 1));
        double watts = voltage * voltage / resistance;
        if (mine == null && level.isLoaded(this.pos)) {
            BlockEntity blockEntity = level.getBlockEntity(this.pos);
            if (blockEntity instanceof ElectrifiedMineBlockEntity found) {
                mine = found;
            }
        }
        if (mine != null) {
            if (mine.isRemoved()) {
                mine = null;
            } else {
                mine.updateElectrical((float) voltage, watts);
            }
        }
    }
}
