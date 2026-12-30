package com.jangnanyiye.createmineshaft.menu;

import com.jangnanyiye.createmineshaft.mining.MineBlockEntity;
import com.jangnanyiye.createmineshaft.mining.MineLogic;
import com.jangnanyiye.createmineshaft.mining.MineMenuData;
import com.jangnanyiye.createmineshaft.registry.ModMenus;
import com.jangnanyiye.createmineshaft.storage.BigSlot;
import com.jangnanyiye.createmineshaft.storage.MineSlotContainer;
import com.jangnanyiye.createmineshaft.storage.MineStorage;
import com.jangnanyiye.createmineshaft.storage.OrePage;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Shared menu for both mines. The layout has one filler slot and a fixed ten-slot view of the
 * currently viewed ore page in two rows of five, followed by the player's inventory. Each ore
 * page belongs to one mineral kind and holds up to ten ore variants; page arrows are handled by
 * {@link #clickMenuButton}.
 */
public final class MineMenu extends AbstractContainerMenu {

    public static final int FILLER_SLOT = 0;
    public static final int BUFFER_START = 1;
    public static final int PLAYER_START = BUFFER_START + MineStorage.PAGE_SIZE; // 11
    public static final int HOTBAR_START = PLAYER_START + 27; // 38
    public static final int TOTAL_SLOTS = HOTBAR_START + 9; // 47
    public static final int BUTTON_PREV_PAGE = 0;
    public static final int BUTTON_NEXT_PAGE = 1;

    public static final int GUI_WIDTH = 176;
    public static final int OUTPUT_TOP = 52;
    public static final int INVENTORY_Y = OUTPUT_TOP + 36 + 8; // 96

    private final MineLogic logic;
    private final MineMenuData data;
    private final ContainerLevelAccess access;

    /** Client-side factory used by the menu type. */
    public MineMenu(int id, Inventory inventory) {
        this(id, inventory, null, new MineMenuData(), ContainerLevelAccess.NULL);
    }

    /** Server-side constructor. The client receives the same slot layout through the menu packet. */
    public MineMenu(int id, Inventory inventory, MineLogic logic, MineMenuData data,
                    ContainerLevelAccess access) {
        super(ModMenus.MINE.get(), id);
        this.logic = logic;
        this.data = data;
        this.access = access;

        MineStorage storage = logic == null ? null : logic.storage();
        this.addSlot(new BigSlot(new MineSlotContainer(-1, storage),
                80, 20, () -> data.fillerCount() != 0L));
        for (int i = 0; i < MineStorage.PAGE_SIZE; i++) {
            final int buffer = i;
            this.addSlot(new BigSlot(new MineSlotContainer(i, storage),
                    43 + (i % 5) * 18, OUTPUT_TOP + (i / 5) * 18,
                    () -> data.bufferCount(buffer) != 0L));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, 9 + row * 9 + col,
                        8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
        this.addDataSlots(data);
    }

    public MineMenuData data() {
        return data;
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof MineBlockEntity
                && !player.isSpectator()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0,
                true);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot sourceSlot = this.slots.get(index);
        ItemStack source = sourceSlot.getItem();
        if (source.isEmpty()) {
            return ItemStack.EMPTY;
        }

        // Shift-clicking the filler moves at most one stack back to the player.
        if (index == FILLER_SLOT) {
            if (logic == null) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = logic.storage().extractFiller(64);
            if (taken.isEmpty()) {
                return ItemStack.EMPTY;
            }
            moveItemStackTo(taken, PLAYER_START, this.slots.size(), false);
            if (!taken.isEmpty()) {
                ItemStack leftover = logic.storage().insertFiller(taken);
                if (!leftover.isEmpty()) {
                    player.drop(leftover, false);
                }
            }
            sourceSlot.setChanged();
            return ItemStack.EMPTY;
        }

        // Shift-clicking an ore buffer moves at most one stack to the player.
        if (index >= BUFFER_START && index < BUFFER_START + MineStorage.PAGE_SIZE) {
            if (logic == null) {
                return ItemStack.EMPTY;
            }
            int pageIndex = logic.storage().currentPage();
            OrePage page = logic.storage().page(pageIndex);
            String kind = page == null ? null : page.kind();
            ItemStack taken = logic.storage().extractVisible(index - BUFFER_START, 64);
            if (taken.isEmpty()) {
                return ItemStack.EMPTY;
            }
            moveItemStackTo(taken, PLAYER_START, this.slots.size(), false);
            if (!taken.isEmpty()) {
                if (kind == null || !logic.storage().addDrops(List.of(taken), kind)) {
                    player.drop(taken, false);
                }
            }
            sourceSlot.setChanged();
            return ItemStack.EMPTY;
        }

        if (index >= PLAYER_START) {
            // Shift-clicking a valid filler block puts one stack into the filler slot.
            if (logic != null && MineStorage.isValidFiller(source)) {
                int request = Math.min(source.getCount(), 64);
                ItemStack copy = source.copyWithCount(request);
                ItemStack leftover = logic.storage().insertFiller(copy);
                int moved = request - leftover.getCount();
                if (moved > 0) {
                    sourceSlot.remove(moved);
                    return ItemStack.EMPTY;
                }
            }
            // Everything else behaves like a normal player inventory: main <-> hotbar.
            if (index >= HOTBAR_START) {
                moveItemStackTo(source, PLAYER_START, HOTBAR_START, false);
            } else {
                moveItemStackTo(source, HOTBAR_START, TOTAL_SLOTS, false);
            }
            return ItemStack.EMPTY;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (logic != null && (id == BUTTON_PREV_PAGE || id == BUTTON_NEXT_PAGE)) {
            boolean changed = logic.storage().turnPage(id == BUTTON_PREV_PAGE ? -1 : 1);
            if (changed) {
                this.broadcastChanges();
            }
            return changed;
        }
        return super.clickMenuButton(player, id);
    }
}
