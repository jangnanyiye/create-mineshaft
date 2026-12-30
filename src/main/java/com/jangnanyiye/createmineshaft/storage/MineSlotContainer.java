package com.jangnanyiye.createmineshaft.storage;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The one-slot view behind a menu slot. On the server every operation is routed to the long
 * storage; on the client it simply holds the last stack sent by the server so vanilla slot
 * prediction and rendering keep working.
 */
public final class MineSlotContainer implements Container {

    /** {@code -1} for the filler, otherwise the zero-based slot on the current ore page. */
    private final int outputIndex;
    private final MineStorage storage;
    private ItemStack clientStack = ItemStack.EMPTY;

    public MineSlotContainer(int outputIndex, MineStorage storage) {
        this.outputIndex = outputIndex;
        this.storage = storage;
    }

    public boolean isFiller() {
        return outputIndex < 0;
    }

    public boolean isServerSide() {
        return storage != null;
    }

    /** Non-null only on the logical server. */
    public MineStorage serverStorage() {
        return storage;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return getItem(0).isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        if (slot != 0) {
            return ItemStack.EMPTY;
        }
        if (storage == null) {
            return clientStack;
        }
        if (outputIndex < 0) {
            return storage.filler().displayStack(64);
        }
        BigItemSlot buffer = storage.visibleSlot(outputIndex);
        return buffer == null ? ItemStack.EMPTY : buffer.displayStack(64);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot != 0 || amount <= 0) {
            return ItemStack.EMPTY;
        }
        if (storage == null) {
            int taken = Math.min(amount, clientStack.getCount());
            if (taken <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack result = clientStack.copyWithCount(taken);
            clientStack.shrink(taken);
            if (clientStack.isEmpty()) {
                clientStack = ItemStack.EMPTY;
            }
            return result;
        }
        if (outputIndex < 0) {
            return storage.extractFiller(amount);
        }
        return storage.extractVisible(outputIndex, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, 64);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot != 0) {
            return;
        }
        if (storage == null) {
            clientStack = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
            return;
        }
        if (outputIndex < 0 && !stack.isEmpty() && MineStorage.isValidFiller(stack)) {
            storage.filler().insert(stack, stack.getCount());
            storage.changed();
        }
        // Output buffers are supplied only by mining; the filler is handled above.
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public void setChanged() {
        if (storage != null) {
            storage.changed();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return outputIndex < 0 && MineStorage.isValidFiller(stack);
    }

    @Override
    public boolean canTakeItem(Container target, int slot, ItemStack stack) {
        return true;
    }

    @Override
    public void clearContent() {
        if (storage == null) {
            clientStack = ItemStack.EMPTY;
        }
    }

    /** Client-side prediction: add to the displayed filler stack without knowing the real count. */
    public void clientInsertFiller(ItemStack stack, int amount) {
        if (storage != null || amount <= 0) {
            return;
        }
        if (clientStack.isEmpty()) {
            clientStack = stack.copyWithCount(Math.min(64, amount));
        } else if (ItemStack.isSameItemSameComponents(clientStack, stack)) {
            clientStack.grow(Math.min(amount, 64 - clientStack.getCount()));
        }
    }

    public boolean clientFillerIsEmpty() {
        return clientStack.isEmpty();
    }

    public boolean clientFillerMatches(ItemStack stack) {
        return clientStack.isEmpty() || ItemStack.isSameItemSameComponents(clientStack, stack);
    }
}
