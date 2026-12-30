package com.jangnanyiye.createmineshaft.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Item storage shared by both mines.
 *
 * <p>Slot 0 is the filler slot. Ore storage is organised into pages: one page per ore kind (a
 * mineral tag such as {@code c:ores/gold}) and ten variant slots per page. Every variant slot
 * keeps an unsigned 64-bit stock count. Pages are opened when the first real drop of a kind
 * arrives and are removed as soon as all ten slots have been emptied.</p>
 */
public final class MineStorage {

    /** The ten variant slots on one ore page. */
    public static final int PAGE_SIZE = OrePage.SIZE;

    private final BigItemSlot filler = new BigItemSlot();
    private final List<OrePage> pages = new ArrayList<>();
    private int currentPage;
    private Runnable changed = () -> {};

    public void setChangedListener(Runnable changed) {
        this.changed = changed == null ? () -> {} : changed;
    }

    public void changed() {
        changed.run();
    }

    public BigItemSlot filler() {
        return filler;
    }

    public List<OrePage> pages() {
        return pages;
    }

    public int pageCount() {
        return pages.size();
    }

    public int currentPage() {
        return currentPage;
    }

    public OrePage page(int index) {
        return index >= 0 && index < pages.size() ? pages.get(index) : null;
    }

    public BigItemSlot pageSlot(int pageIndex, int slotIndex) {
        OrePage page = page(pageIndex);
        return page == null ? null : page.slot(slotIndex);
    }

    /** The slot on the currently displayed page, used by the fixed ten-slot menu view. */
    public BigItemSlot visibleSlot(int slotIndex) {
        return pageSlot(currentPage, slotIndex);
    }

    public int visibleBuffers() {
        return PAGE_SIZE;
    }

    public int storedVariantCount() {
        int count = 0;
        for (OrePage page : pages) {
            count += page.usedSlots();
        }
        return count;
    }

    /** Turns the viewed page by the given direction, clamped to the existing pages. */
    public boolean turnPage(int delta) {
        if (delta == 0 || pages.isEmpty()) {
            return false;
        }
        int target = Math.max(0, Math.min(pages.size() - 1, currentPage + delta));
        if (target == currentPage) {
            return false;
        }
        currentPage = target;
        changed.run();
        return true;
    }

    public void setCurrentPage(int index) {
        currentPage = Math.max(0, Math.min(Math.max(0, pages.size() - 1), index));
    }

    private void clampPage() {
        if (currentPage >= pages.size()) {
            currentPage = Math.max(0, pages.size() - 1);
        }
        if (currentPage < 0) {
            currentPage = 0;
        }
    }

    public static boolean isValidFiller(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
            return false;
        }
        Block block = blockItem.getBlock();
        if (block instanceof FallingBlock || block instanceof LiquidBlock) {
            return false;
        }
        BlockState state = block.defaultBlockState();
        if (state.hasBlockEntity() || state.getFluidState().isSource()) {
            return false;
        }
        // A full collision cube is what makes the filler actually close a one-block shaft.
        return Block.isShapeFullBlock(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }

    /**
     * Inserts filler in one-stack units (at most 64 items per call). Returns the portion that did
     * not fit. A slot can only hold one kind at a time until it is completely emptied.
     */
    public ItemStack insertFiller(ItemStack stack) {
        if (!isValidFiller(stack)) {
            return stack;
        }
        int request = Math.min(stack.getCount(), 64);
        long accepted = filler.insert(stack, request);
        if (accepted <= 0L) {
            return stack;
        }
        changed.run();
        return stack.copyWithCount(stack.getCount() - (int) accepted);
    }

    /** Removes at most one stack (64 items) from the filler slot. */
    public ItemStack extractFiller(int amount) {
        if (amount <= 0 || filler.getCount() == 0L) {
            return ItemStack.EMPTY;
        }
        int requested = Math.min(amount, 64);
        ItemStack prototype = filler.getPrototype();
        long taken = filler.extract(requested);
        if (taken == 0L) {
            return ItemStack.EMPTY;
        }
        if (filler.isEmpty()) {
            filler.clear();
        }
        changed.run();
        return prototype.copyWithCount((int) taken);
    }

    /** Removes filler for backfilling one or more blocks, resetting the kind when it runs out. */
    public long consumeFiller(long amount) {
        long taken = filler.extract(amount);
        if (taken > 0L && filler.isEmpty()) {
            filler.clear();
        }
        return taken;
    }

    public boolean hasFiller() {
        return !filler.isEmpty();
    }

    public int takeFillerForBlock() {
        return consumeFiller(1L) > 0L ? 1 : 0;
    }

    private OrePage findPage(String kind) {
        for (OrePage page : pages) {
            if (page.kind().equals(kind)) {
                return page;
            }
        }
        return null;
    }

    private OrePage ensurePage(String kind) {
        OrePage existing = findPage(kind);
        if (existing != null) {
            return existing;
        }
        OrePage created = new OrePage(kind);
        pages.add(created);
        return created;
    }

    /**
     * Whether every drop can be inserted into its ore's page without losing an item. A new ore
     * kind always opens a new page; only filling all ten variant slots of an existing page can
     * reject an input.
     */
    public boolean canAccept(List<ItemStack> drops, String kind) {
        if (kind == null || kind.isEmpty()) {
            return false;
        }
        Map<Item, Long> needed = aggregate(drops);
        if (needed.isEmpty()) {
            return true;
        }
        OrePage existing = findPage(kind);
        int newVariants = 0;
        for (Map.Entry<Item, Long> entry : needed.entrySet()) {
            BigItemSlot slot = existing == null ? null : existing.find(entry.getKey());
            if (slot == null) {
                newVariants++;
            } else if (Long.compareUnsigned(slot.getFreeSpace(), entry.getValue()) < 0) {
                return false;
            }
        }
        return existing == null
                ? newVariants <= PAGE_SIZE
                : existing.usedSlots() + newVariants <= PAGE_SIZE;
    }

    /** Adds the drops to their ore page, creating that page on demand. */
    public boolean addDrops(List<ItemStack> drops, String kind) {
        if (!canAccept(drops, kind)) {
            return false;
        }
        if (aggregate(drops).isEmpty()) {
            return true;
        }
        OrePage page = ensurePage(kind);
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) {
                continue;
            }
            long accepted = page.insert(drop, drop.getCount());
            if (accepted < drop.getCount()) {
                return false;
            }
        }
        changed.run();
        return true;
    }

    private static Map<Item, Long> aggregate(List<ItemStack> drops) {
        Map<Item, Long> needed = new LinkedHashMap<>();
        for (ItemStack drop : drops) {
            if (!drop.isEmpty()) {
                needed.merge(drop.getItem(), (long) drop.getCount(), Long::sum);
            }
        }
        return needed;
    }

    // === Withdrawal ==========================================================

    public ItemStack extractOutput(int pageIndex, int slotIndex, int amount) {
        OrePage page = page(pageIndex);
        if (page == null || amount <= 0) {
            return ItemStack.EMPTY;
        }
        BigItemSlot slot = page.slot(slotIndex);
        if (slot == null || slot.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int capped = Math.min(amount, 64);
        ItemStack prototype = slot.getPrototype();
        long taken = slot.extract(capped);
        if (taken == 0L) {
            return ItemStack.EMPTY;
        }
        if (slot.isEmpty()) {
            slot.clear();
        }
        if (page.isEmpty()) {
            pages.remove(pageIndex);
            if (pageIndex < currentPage) {
                currentPage--;
            }
            clampPage();
        }
        changed.run();
        return prototype.copyWithCount((int) taken);
    }

    /** Withdraws from the fixed ten-slot view of the currently displayed page. */
    public ItemStack extractVisible(int slotIndex, int amount) {
        return extractOutput(currentPage, slotIndex, amount);
    }

    /** Deletes pages that contain no stock at all. */
    public void removeEmptyPages() {
        OrePage viewed = page(currentPage);
        String viewedKind = viewed == null ? null : viewed.kind();
        pages.removeIf(OrePage::isEmpty);
        if (viewedKind != null) {
            for (int i = 0; i < pages.size(); i++) {
                if (pages.get(i).kind().equals(viewedKind)) {
                    currentPage = i;
                    return;
                }
            }
        }
        clampPage();
    }

    // === Persistence =========================================================

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (!filler.isEmpty()) {
            tag.put("Filler", filler.save(registries));
        }
        ListTag pageList = new ListTag();
        for (OrePage page : pages) {
            if (!page.isEmpty()) {
                pageList.add(page.save(registries));
            }
        }
        tag.put("Pages", pageList);
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        filler.load(tag.contains("Filler", Tag.TAG_COMPOUND) ? tag.getCompound("Filler") : new CompoundTag(), registries);
        if (filler.isEmpty()) {
            filler.clear();
        }
        pages.clear();
        currentPage = 0;

        if (tag.contains("Pages", Tag.TAG_LIST)) {
            ListTag pageList = tag.getList("Pages", Tag.TAG_COMPOUND);
            for (int i = 0; i < pageList.size(); i++) {
                OrePage loaded = OrePage.load(pageList.getCompound(i), registries);
                if (loaded != null && !loaded.isEmpty()) {
                    pages.add(loaded);
                }
            }
        } else if (tag.contains("Outputs", Tag.TAG_LIST)) {
            migrateLegacyOutputs(tag.getList("Outputs", Tag.TAG_COMPOUND), registries);
        }
        clampPage();
    }

    /**
     * 1.0.0–1.0.7 stored up to ten flat buffers. Real stock is regrouped into ore pages; the old
     * zero-count hints carry no items and are simply dropped. If an old save ever held more than
     * ten variants of one kind, additional overflow pages keep every item rather than discard it.
     */
    private void migrateLegacyOutputs(ListTag list, HolderLookup.Provider registries) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag saved = list.getCompound(i);
            BigItemSlot old = new BigItemSlot();
            old.load(saved, registries);
            if (old.isEmpty()) {
                continue;
            }
            String baseKind = OreKinds.kindFor(old.getPrototype());
            int overflow = 0;
            while (true) {
                String kind = overflow == 0 ? baseKind : baseKind + "#" + overflow;
                OrePage page = ensurePage(kind);
                BigItemSlot existing = page.find(old.getItem());
                if (existing != null) {
                    existing.insert(old.getPrototype(), old.getCount());
                    break;
                }
                BigItemSlot free = null;
                for (int s = 0; s < PAGE_SIZE; s++) {
                    BigItemSlot candidate = page.slot(s);
                    if (!candidate.hasKind()) {
                        free = candidate;
                        break;
                    }
                }
                if (free != null) {
                    free.insert(old.getPrototype(), old.getCount());
                    break;
                }
                overflow++;
            }
        }
    }
}
