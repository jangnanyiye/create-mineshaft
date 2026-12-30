package com.jangnanyiye.createmineshaft.storage;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * One page of ore storage: ten variant slots belonging to a single ore kind (for example
 * {@code c:ores/gold}). Each variant slot keeps the full unsigned 64-bit count of one item.
 */
public final class OrePage {

    public static final int SIZE = 10;

    private final String kind;
    private final BigItemSlot[] slots = new BigItemSlot[SIZE];

    public OrePage(String kind) {
        if (kind == null || kind.isEmpty()) {
            throw new IllegalArgumentException("Ore page kind must not be empty");
        }
        this.kind = kind;
        for (int i = 0; i < SIZE; i++) {
            slots[i] = new BigItemSlot();
        }
    }

    public String kind() {
        return kind;
    }

    public BigItemSlot slot(int index) {
        return index >= 0 && index < SIZE ? slots[index] : null;
    }

    public BigItemSlot find(Item item) {
        for (BigItemSlot slot : slots) {
            if (slot.holds(item)) {
                return slot;
            }
        }
        return null;
    }

    public int usedSlots() {
        int used = 0;
        for (BigItemSlot slot : slots) {
            if (!slot.isEmpty()) {
                used++;
            }
        }
        return used;
    }

    public int freeSlots() {
        return SIZE - usedSlots();
    }

    public boolean isFull() {
        return freeSlots() == 0;
    }

    public boolean isEmpty() {
        for (BigItemSlot slot : slots) {
            if (!slot.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Adds to the item's variant slot, or takes the first empty variant slot for a new item.
     * Returns the number accepted; zero means this page has no slot for the item.
     */
    public long insert(ItemStack stack, long amount) {
        if (stack.isEmpty() || amount <= 0L) {
            return 0L;
        }
        BigItemSlot target = find(stack.getItem());
        if (target == null) {
            for (BigItemSlot slot : slots) {
                if (!slot.hasKind()) {
                    target = slot;
                    break;
                }
            }
        }
        return target == null ? 0L : target.insert(stack, amount);
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Kind", kind);
        ListTag list = new ListTag();
        for (BigItemSlot slot : slots) {
            list.add(slot.save(registries));
        }
        tag.put("Slots", list);
        return tag;
    }

    public static OrePage load(CompoundTag tag, HolderLookup.Provider registries) {
        String kind = tag.getString("Kind");
        if (kind.isEmpty()) {
            return null;
        }
        OrePage page = new OrePage(kind);
        ListTag list = tag.getList("Slots", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(SIZE, list.size()); i++) {
            page.slots[i].load(list.getCompound(i), registries);
            if (page.slots[i].isEmpty()) {
                page.slots[i].clear();
            }
        }
        return page;
    }
}
