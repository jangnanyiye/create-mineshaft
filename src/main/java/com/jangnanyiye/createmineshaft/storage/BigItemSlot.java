package com.jangnanyiye.createmineshaft.storage;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A single-slot inventory that stores one item kind and an unsigned 64-bit count.
 *
 * <p>Vanilla {@link ItemStack} counts are signed 32-bit integers, so they cannot represent the
 * capacity these machines advertise. This class deliberately keeps the kind and the amount apart:
 * {@link #getCount()} returns the raw 64 bits and must be read with {@link Long#compareUnsigned}
 * or {@link Long#toUnsignedString}. The maximum amount is {@code 2^64 - 1}.</p>
 */
public final class BigItemSlot {

    /** The largest unsigned 64-bit value, used as the per-slot capacity. */
    public static final long CAPACITY = -1L;

    private ItemStack prototype = ItemStack.EMPTY;
    private long count;

    public boolean isEmpty() {
        return count == 0L;
    }

    public long getCount() {
        return count;
    }

    public Item getItem() {
        return prototype.getItem();
    }

    public ItemStack getPrototype() {
        return prototype;
    }

    /** Whether this slot is bound to an item kind, even when its stock is currently zero. */
    public boolean hasKind() {
        return !prototype.isEmpty();
    }

    /** The unused part of the unsigned capacity. */
    public long getFreeSpace() {
        return ~count;
    }

    public boolean holds(Item item) {
        return hasKind() && prototype.getItem() == item;
    }

    /**
     * Inserts up to {@code amount} items. Returns how many were accepted. If the slot is empty the
     * supplied stack becomes its prototype.
     */
    public long insert(ItemStack stack, long amount) {
        if (stack.isEmpty() || amount <= 0L) {
            return 0L;
        }
        if (hasKind() && prototype.getItem() != stack.getItem()) {
            return 0L;
        }
        long accepted = UnsignedAmounts.accepted(count, amount);
        if (accepted <= 0L) {
            return 0L;
        }
        if (!hasKind()) {
            prototype = stack.copyWithCount(1);
        }
        // Unsigned addition can never wrap because accepted <= ~count.
        count += accepted;
        return accepted;
    }

    public long insert(Item item, long amount) {
        return insert(new ItemStack(item), amount);
    }

    /** Removes up to {@code amount} items and returns the amount removed. */
    public long extract(long amount) {
        if (count == 0L || amount <= 0L) {
            return 0L;
        }
        long taken = UnsignedAmounts.taken(count, amount);
        count -= taken;
        // The owning page/filler clears the prototype once the stock reaches zero.
        return taken;
    }

    /**
     * A stack suitable for a vanilla slot or item handler. Its count is capped at {@code limit};
     * the real amount stays in this slot and is shown separately by the menu.
     */
    public ItemStack displayStack(int limit) {
        if (count == 0L) {
            return ItemStack.EMPTY;
        }
        int shown = UnsignedAmounts.displayCount(count, limit);
        return prototype.copyWithCount(shown);
    }

    public void clear() {
        count = 0L;
        prototype = ItemStack.EMPTY;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (hasKind()) {
            tag.put("Item", prototype.copyWithCount(1).save(registries));
            tag.putLong("Count", count);
        }
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        clear();
        if (!tag.contains("Item")) {
            return;
        }
        ItemStack stack = ItemStack.parseOptional(registries, tag.getCompound("Item"));
        if (stack.isEmpty()) {
            return;
        }
        prototype = stack.copyWithCount(1);
        count = tag.getLong("Count");
    }
}
