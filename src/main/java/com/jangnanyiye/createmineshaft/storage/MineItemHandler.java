package com.jangnanyiye.createmineshaft.storage;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Standard NeoForge item-handler view of a {@link MineStorage}.
 *
 * <p>Slot 0 is the filler slot and supports both insertion and extraction. Every following group
 * of ten slots is one ore page: slot 1..10 are page 0, slot 11..20 page 1, and so on. Each page
 * holds up to ten variants of one mineral kind and every slot can be extracted but never inserted
 * into. Every transfer is limited to one stack (64 items) per call. This is the interface used by
 * hoppers, funnels, chutes, packagers and other Create logistics blocks.</p>
 */
public final class MineItemHandler implements IItemHandler {

    private final MineStorage storage;

    public MineItemHandler(MineStorage storage) {
        this.storage = storage;
    }

    @Override
    public int getSlots() {
        return 1 + storage.pageCount() * MineStorage.PAGE_SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot == 0) {
            return storage.filler().displayStack(64);
        }
        BigItemSlot buffer = outputAt(slot - 1);
        return buffer == null ? ItemStack.EMPTY : buffer.displayStack(64);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (slot != 0 || stack.isEmpty() || !MineStorage.isValidFiller(stack)) {
            return stack;
        }
        BigItemSlot filler = storage.filler();
        if (filler.hasKind() && filler.getItem() != stack.getItem()) {
            return stack;
        }
        int requested = Math.min(stack.getCount(), 64);
        int accepted = (int) UnsignedAmounts.accepted(filler.getCount(), requested);
        if (accepted <= 0) {
            return stack;
        }
        if (!simulate) {
            filler.insert(stack, accepted);
            storage.changed();
        }
        return stack.copyWithCount(stack.getCount() - accepted);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        if (slot == 0) {
            BigItemSlot filler = storage.filler();
            if (filler.getCount() == 0L) {
                return ItemStack.EMPTY;
            }
            int requested = Math.min(amount, 64);
            int extracted = (int) UnsignedAmounts.taken(filler.getCount(), requested);
            if (simulate) {
                return extracted <= 0 ? ItemStack.EMPTY : filler.getPrototype().copyWithCount(extracted);
            }
            return storage.extractFiller(extracted);
        }
        BigItemSlot buffer = outputAt(slot - 1);
        if (buffer == null || buffer.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int requested = Math.min(amount, 64);
        int extracted = (int) UnsignedAmounts.taken(buffer.getCount(), requested);
        if (extracted <= 0) {
            return ItemStack.EMPTY;
        }
        if (simulate) {
            return buffer.getPrototype().copyWithCount(extracted);
        }
        int page = (slot - 1) / MineStorage.PAGE_SIZE;
        int variant = (slot - 1) % MineStorage.PAGE_SIZE;
        return storage.extractOutput(page, variant, extracted);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == 0 && MineStorage.isValidFiller(stack)
                && (!storage.filler().hasKind() || storage.filler().getItem() == stack.getItem());
    }

    private BigItemSlot outputAt(int outputSlot) {
        if (outputSlot < 0) {
            return null;
        }
        int page = outputSlot / MineStorage.PAGE_SIZE;
        int variant = outputSlot % MineStorage.PAGE_SIZE;
        return storage.pageSlot(page, variant);
    }
}
