package com.jangnanyiye.createmineshaft.client;

import com.jangnanyiye.createmineshaft.CreateMineshaft;
import com.jangnanyiye.createmineshaft.menu.MineMenu;
import com.jangnanyiye.createmineshaft.mining.MineMenuData;
import com.jangnanyiye.createmineshaft.mining.MineStatus;
import com.jangnanyiye.createmineshaft.storage.BigSlot;
import com.jangnanyiye.createmineshaft.storage.MineStorage;
import com.jangnanyiye.createmineshaft.util.CountFormat;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Mine screen with a fixed ten-slot view of one ore page. Pages are switched with the arrows to the
 * right of the ore grid; each page holds the variants of one mineral kind.
 */
public final class MineScreen extends AbstractContainerScreen<MineMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(CreateMineshaft.MOD_ID, "textures/gui/mine_2.png");
    private static final int TEXT = 0x3F2D18;
    private static final int TEXT_DIM = 0x6B5638;
    private static final int GUI_HEIGHT = 180;
    private static final int PAGE_NAV_X = 136;
    private static final int PAGE_NAV_Y = 52;
    private static final int PAGE_NAV_WIDTH = 14;
    private static final int PAGE_NAV_HEIGHT = 16;
    private static final int PAGE_NAV_GAP = 3;
    private static final int PAGE_LABEL_Y = 73;

    public MineScreen(MineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = MineMenu.GUI_WIDTH;
        this.imageHeight = GUI_HEIGHT;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0.0f, 0.0f,
                this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        if (!(slot instanceof BigSlot)) {
            super.renderSlot(graphics, slot);
            return;
        }
        // Draw only the icon here, always as a one-item stack. This suppresses vanilla's count
        // text (which would be capped at 64). The real unlimited amount is drawn after all slots
        // by renderLabels(), so there is exactly one count indicator per filler/ore slot.
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) {
            return;
        }
        int index = slot.index;
        long count;
        if (index == MineMenu.FILLER_SLOT) {
            count = this.menu.data().fillerCount();
        } else if (index >= MineMenu.BUFFER_START
                && index < MineMenu.BUFFER_START + MineStorage.PAGE_SIZE) {
            count = this.menu.data().bufferCount(index - MineMenu.BUFFER_START);
        } else {
            super.renderSlot(graphics, slot);
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0.0f, 0.0f, 100.0f);
        graphics.renderItem(stack.copyWithCount(1), slot.x, slot.y);
        // The custom string goes through vanilla's own decoration pass: same font, shadow,
        // bottom-right position and z-layer as a normal stack count, but with the real amount.
        // Keep it inside the same z=100 wrapper as vanilla's renderSlot(): the decoration pass
        // adds its own z=200 on top, which puts the number above the item and its model depth.
        graphics.renderItemDecorations(this.font, stack.copyWithCount(1), slot.x, slot.y,
                CountFormat.slotCount(count));
        graphics.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        MineMenuData data = this.menu.data();
        Component title = Component.translatable(data.electric()
                ? "block.create_mineshaft.electrified_mine"
                : "block.create_mineshaft.mechanical_mine");
        graphics.drawString(this.font, title, 8, 6, TEXT, false);

        MineStatus status = data.status();
        Component statusText = Component.translatable(status.translationKey());
        graphics.drawString(this.font, statusText, 168 - this.font.width(statusText), 24,
                statusColor(status), false);
        graphics.drawString(this.font, Component.translatable("gui.create_mineshaft.filler"),
                8, 25, TEXT_DIM, false);

        int wattsOrRpm = data.get(MineMenuData.EXTRA_A);
        int second = Math.round(data.get(MineMenuData.EXTRA_B) / 10.0f);
        Component power = data.electric()
                ? Component.translatable("gui.create_mineshaft.power.electric", wattsOrRpm, second)
                : Component.translatable("gui.create_mineshaft.power.mechanical", wattsOrRpm, second);
        int completed = data.get(MineMenuData.REMAINING);
        int total = data.get(MineMenuData.TARGET_TOTAL);
        Component detail = total > 0
                ? Component.translatable("gui.create_mineshaft.detail.target", completed,
                total, power)
                : Component.translatable("gui.create_mineshaft.detail.idle", power);
        graphics.drawString(this.font, detail, 8, 39, TEXT_DIM, false);

        drawPageNavigation(graphics, mouseX, mouseY);
    }

    private void drawPageNavigation(GuiGraphics graphics, int mouseX, int mouseY) {
        int pages = data().pageCount();
        if (pages <= 0) {
            return;
        }
        int page = Math.max(0, Math.min(data().page(), pages - 1));
        boolean previous = page > 0;
        boolean next = page + 1 < pages;
        drawPageButton(graphics, 0, previous, "<", mouseX, mouseY);
        drawPageButton(graphics, 1, next, ">", mouseX, mouseY);
        String label = (page + 1) + "/" + pages;
        int totalWidth = PAGE_NAV_WIDTH * 2 + PAGE_NAV_GAP;
        int x = PAGE_NAV_X + (totalWidth - this.font.width(label)) / 2;
        graphics.drawString(this.font, label, x, PAGE_LABEL_Y, TEXT_DIM, false);
    }

    private void drawPageButton(GuiGraphics graphics, int slot, boolean enabled, String glyph,
                                int mouseX, int mouseY) {
        int x = PAGE_NAV_X + slot * (PAGE_NAV_WIDTH + PAGE_NAV_GAP);
        int y = PAGE_NAV_Y;
        boolean hovered = enabled && mouseX - this.leftPos >= x && mouseX - this.leftPos < x + PAGE_NAV_WIDTH
                && mouseY - this.topPos >= y && mouseY - this.topPos < y + PAGE_NAV_HEIGHT;
        graphics.fill(x - 1, y - 1, x + PAGE_NAV_WIDTH + 1, y + PAGE_NAV_HEIGHT + 1, 0xFF6B4F2A);
        int background = !enabled ? 0xFF9A8669 : hovered ? 0xFFD0AC77 : 0xFFB58D5B;
        graphics.fill(x, y, x + PAGE_NAV_WIDTH, y + PAGE_NAV_HEIGHT, background);
        int color = enabled ? TEXT : 0xFF9A8A72;
        int glyphX = x + (PAGE_NAV_WIDTH - this.font.width(glyph)) / 2;
        int glyphY = y + (PAGE_NAV_HEIGHT - 8) / 2;
        graphics.drawString(this.font, glyph, glyphX, glyphY, color, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int pages = data().pageCount();
            int page = data().page();
            if (pages > 1 && page > 0 && insidePageButton(mouseX, mouseY, 0)) {
                clickPage(MineMenu.BUTTON_PREV_PAGE);
                return true;
            }
            if (pages > 1 && page + 1 < pages && insidePageButton(mouseX, mouseY, 1)) {
                clickPage(MineMenu.BUTTON_NEXT_PAGE);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean insidePageButton(double mouseX, double mouseY, int slot) {
        int x = PAGE_NAV_X + slot * (PAGE_NAV_WIDTH + PAGE_NAV_GAP);
        double localX = mouseX - this.leftPos;
        double localY = mouseY - this.topPos;
        return localX >= x && localX < x + PAGE_NAV_WIDTH
                && localY >= PAGE_NAV_Y && localY < PAGE_NAV_Y + PAGE_NAV_HEIGHT;
    }

    private void clickPage(int buttonId) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
        }
    }

    private MineMenuData data() {
        return this.menu.data();
    }

    private static int statusColor(MineStatus status) {
        return switch (status) {
            case MINING -> 0x1F6B2A;
            case NO_POWER, OVERSTRESSED -> 0x8E2B1E;
            case NO_FILLER, BUFFER_FULL -> 0x9A5A12;
            case SEARCHING, NO_VEIN, LOADING, REGION_DONE -> 0x5B4A2F;
        };
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        Slot hovered = this.hoveredSlot;
        if (hovered == null) {
            return lines;
        }
        int index = hovered.index;
        boolean filler = index == MineMenu.FILLER_SLOT;
        boolean buffer = index >= MineMenu.BUFFER_START
                && index < MineMenu.BUFFER_START + MineStorage.PAGE_SIZE;
        if (!filler && !buffer) {
            return lines;
        }
        long count = filler
                ? this.menu.data().fillerCount()
                : this.menu.data().bufferCount(index - MineMenu.BUFFER_START);
        lines.add(Component.translatable("gui.create_mineshaft.tooltip.count",
                        CountFormat.exact(count))
                .withStyle(ChatFormatting.GOLD));
        if (filler) {
            lines.add(Component.translatable("gui.create_mineshaft.tooltip.filler")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("gui.create_mineshaft.tooltip.take")
                    .withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }
}
