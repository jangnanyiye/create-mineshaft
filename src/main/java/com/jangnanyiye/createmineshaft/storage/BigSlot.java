package com.jangnanyiye.createmineshaft.storage;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.BooleanSupplier;

/**
 * Menu slot for a {@link MineSlotContainer}. The filler supports insertion and extraction, ore
 * variant slots are withdrawal-only, and every user insertion/extraction is capped at one stack
 * (64 items).
 */
public final class BigSlot extends Slot {

    private final MineSlotContainer mine;
    private final BooleanSupplier stocked;

    public BigSlot(MineSlotContainer container, int x, int y, BooleanSupplier stocked) {
        // Every MineSlotContainer owns exactly one logical slot (index 0). The menu index is
        // assigned by AbstractContainerMenu.addSlot; passing the menu index here would make
        // getItem() ask the one-slot container for a nonexistent slot and return EMPTY.
        super(container, 0, x, y);
        this.mine = container;
        this.stocked = stocked;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        if (!mine.isFiller() || !MineStorage.isValidFiller(stack)) {
            return false;
        }
        if (!mine.isServerSide()) {
            return mine.clientFillerMatches(stack);
        }
        BigItemSlot filler = mine.serverStorage().filler();
        return !filler.hasKind() || filler.getItem() == stack.getItem();
    }

    @Override
    public boolean mayPickup(Player player) {
        // Empty slots hold no stock and cannot be picked up.
        return stocked.getAsBoolean() && !getItem().isEmpty();
    }

    @Override
    public boolean allowModification(Player player) {
        return mayPickup(player);
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return 64;
    }

    @Override
    public ItemStack safeInsert(ItemStack stack) {
        return safeInsert(stack, stack.getCount());
    }

    @Override
    public ItemStack safeInsert(ItemStack stack, int amount) {
        if (!mine.isFiller() || stack.isEmpty() || !mayPlace(stack)) {
            return super.safeInsert(stack, amount);
        }
        int request = Math.min(amount, stack.getCount());
        if (request <= 0) {
            return stack;
        }
        if (mine.isServerSide()) {
            BigItemSlot filler = mine.serverStorage().filler();
            long accepted = filler.insert(stack, Math.min(request, 64));
            if (accepted <= 0L) {
                return stack;
            }
            stack.shrink((int) accepted);
            setChanged();
            return stack;
        }
        mine.clientInsertFiller(stack, Math.min(request, 64));
        stack.shrink(Math.min(request, 64));
        return stack;
    }

    @Override
    public ItemStack remove(int amount) {
        return super.remove(Math.min(amount, 64));
    }

    @Override
    public void set(ItemStack stack) {
        // All changes go through container.setItem; an empty output update is a no-op.
        super.set(stack);
    }
}
