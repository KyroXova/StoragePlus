package com.kyroxova.storageplus.cabinets.client.gui;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.kyroxova.storageplus.cabinets.CabinetType;
import com.kyroxova.storageplus.cabinets.container.ContainerCabinet;
import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.data.MaterialHelper;
import com.kyroxova.storageplus.cabinets.tile.TileEntityAdvancedUtilityCabinet;
import com.kyroxova.storageplus.cabinets.tile.TileEntityUtilityCabinet;
import com.kyroxova.storageplus.network.MessageCabinetAction;
import com.kyroxova.storageplus.network.MessageCabinetScroll;
import com.kyroxova.storageplus.network.PacketHandler;
import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SimpleSound;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;

import java.util.ArrayList;
import java.util.List;

public class GuiCabinet extends ContainerScreen<ContainerCabinet> {

    private static final ResourceLocation VANILLA_DOUBLE_CHEST = new ResourceLocation("minecraft", "textures/gui/container/generic_54.png");

    private final TileEntityUtilityCabinet tileEntity;
    private final CabinetType type;

    // Compact page buttons at the double-chest gap line
    private Button btnScrollLeft;
    private Button btnScrollRight;

    private int sortMode = 0;
    private static final String[] SORT_NAMES = {"Count (High to Low)", "Name (A-Z)", "Durability (Pristine First)", "Item ID / Mod"};

    public GuiCabinet(ContainerCabinet container, PlayerInventory playerInventory, ITextComponent title) {
        super(container, playerInventory, title);
        this.tileEntity = container.getTileEntity();
        this.type = container.getCabinetType();
        this.imageWidth = 176;
        this.imageHeight = 222;
    }

    @Override
    protected void init() {
        super.init();

        int left = (this.width - this.imageWidth) / 2;
        int top = (this.height - this.imageHeight) / 2;

        this.buttons.clear();

        // Discreet arrow buttons on the right side of the gap line
        this.btnScrollLeft = this.addButton(new Button(left + 130, top + 126, 12, 12, new StringTextComponent("<"), button -> {
            if (this.menu.getScrollRow() > 0) {
                int newRow = this.menu.getScrollRow() - 1;
                this.menu.setScrollRow(newRow);
                PacketHandler.INSTANCE.sendToServer(new MessageCabinetScroll(newRow));
            }
        }));

        this.btnScrollRight = this.addButton(new Button(left + 156, top + 126, 12, 12, new StringTextComponent(">"), button -> {
            if (this.menu.getScrollRow() < this.menu.getMaxScrollRow()) {
                int newRow = this.menu.getScrollRow() + 1;
                this.menu.setScrollRow(newRow);
                PacketHandler.INSTANCE.sendToServer(new MessageCabinetScroll(newRow));
            }
        }));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta != 0 && needsScrollBars()) {
            int maxScroll = this.menu.getMaxScrollRow();
            if (maxScroll > 0) {
                int newRow = this.menu.getScrollRow() + (delta < 0 ? 1 : -1);
                newRow = MathHelper.clamp(newRow, 0, maxScroll);
                if (newRow != this.menu.getScrollRow()) {
                    this.menu.setScrollRow(newRow);
                    PacketHandler.INSTANCE.sendToServer(new MessageCabinetScroll(newRow));
                }
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private boolean needsScrollBars() {
        return this.menu.getTotalRows() > CabinetType.VISIBLE_ROWS;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int left = (this.width - this.imageWidth) / 2;
            int top = (this.height - this.imageHeight) / 2;

            // 1. Check Left Creative Tabs (0..4: Categories, 5: Sort)
            for (int i = 0; i < 6; i++) {
                int tabY = top + 8 + i * 28;
                boolean isSel = (i == this.menu.getCategoryFilter() && i < 5);
                int tabW = isSel ? 28 : 25;
                int tabX = left - tabW;

                if (mouseX >= tabX && mouseX < left && mouseY >= tabY && mouseY < tabY + 26) {
                    if (i < 5) {
                        // Category selection
                        this.menu.setCategoryFilter(i);
                        PacketHandler.INSTANCE.sendToServer(new MessageCabinetAction(MessageCabinetAction.ACTION_SET_CATEGORY, i));
                        Minecraft.getInstance().getSoundManager().play(SimpleSound.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    } else {
                        // Sort action
                        sortMode = (sortMode + 1) % 4;
                        tileEntity.sortItems(sortMode);
                        PacketHandler.INSTANCE.sendToServer(new MessageCabinetAction(MessageCabinetAction.ACTION_SORT, sortMode));
                        Minecraft.getInstance().getSoundManager().play(SimpleSound.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    }
                    return true;
                }
            }

            // 2. Check Right Creative Tabs (Advanced Cabinet Settings)
            if (tileEntity instanceof TileEntityAdvancedUtilityCabinet) {
                TileEntityAdvancedUtilityCabinet adv = (TileEntityAdvancedUtilityCabinet) tileEntity;
                int rightTabX = left + this.imageWidth;
                for (int i = 0; i < 4; i++) {
                    int tabY = top + 8 + i * 28;
                    if (mouseX >= rightTabX && mouseX <= rightTabX + 27 && mouseY >= tabY && mouseY < tabY + 26) {
                        int action = i; // 0: Void, 1: Mode, 2: NBT, 3: Meta
                        if (action == 0) adv.cycleVoidFilter();
                        if (action == 1) adv.toggleUniversalMode();
                        if (action == 2) adv.toggleMatchNbt();
                        if (action == 3) adv.toggleMatchMeta();
                        PacketHandler.INSTANCE.sendToServer(new MessageCabinetAction(action));
                        Minecraft.getInstance().getSoundManager().play(SimpleSound.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                        return true;
                    }
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);

        boolean hasScroll = needsScrollBars();
        if (btnScrollLeft != null) {
            btnScrollLeft.visible = hasScroll;
            btnScrollLeft.active = hasScroll && this.menu.getScrollRow() > 0;
        }
        if (btnScrollRight != null) {
            btnScrollRight.visible = hasScroll;
            btnScrollRight.active = hasScroll && this.menu.getScrollRow() < this.menu.getMaxScrollRow();
        }

        super.render(matrixStack, mouseX, mouseY, partialTicks);
        this.renderTooltip(matrixStack, mouseX, mouseY);

        int left = (this.width - this.imageWidth) / 2;
        int top = (this.height - this.imageHeight) / 2;

        // Tooltips for Left Creative Tabs
        for (int i = 0; i < 6; i++) {
            int tabY = top + 8 + i * 28;
            boolean isSel = (i == this.menu.getCategoryFilter() && i < 5);
            int tabW = isSel ? 28 : 25;
            int tabX = left - tabW;

            if (mouseX >= tabX && mouseX < left && mouseY >= tabY && mouseY < tabY + 26) {
                List<ITextComponent> tooltip = new ArrayList<>();
                switch (i) {
                    case 0:
                        tooltip.add(new StringTextComponent(TextFormatting.GOLD + "Category: All Items"));
                        tooltip.add(new StringTextComponent(TextFormatting.GRAY + "Shows all stored items"));
                        break;
                    case 1:
                        tooltip.add(new StringTextComponent(TextFormatting.YELLOW + "Category: Weapons & Tools"));
                        tooltip.add(new StringTextComponent(TextFormatting.GRAY + "Shows swords, tools, bows, shields, etc."));
                        break;
                    case 2:
                        tooltip.add(new StringTextComponent(TextFormatting.AQUA + "Category: Armor"));
                        tooltip.add(new StringTextComponent(TextFormatting.GRAY + "Shows helmets, chestplates, leggings, boots"));
                        break;
                    case 3:
                        tooltip.add(new StringTextComponent(TextFormatting.LIGHT_PURPLE + "Category: Potions"));
                        tooltip.add(new StringTextComponent(TextFormatting.GRAY + "Shows all potion variants"));
                        break;
                    case 4:
                        tooltip.add(new StringTextComponent(TextFormatting.GREEN + "Category: Enchanted Books"));
                        tooltip.add(new StringTextComponent(TextFormatting.GRAY + "Shows enchanted books"));
                        break;
                    case 5:
                        tooltip.add(new StringTextComponent(TextFormatting.WHITE + "Sort Items: " + TextFormatting.YELLOW + SORT_NAMES[sortMode]));
                        tooltip.add(new StringTextComponent(TextFormatting.DARK_GRAY + "Click to cycle sort mode"));
                        break;
                }
                this.renderComponentTooltip(matrixStack, tooltip, mouseX, mouseY);
                return;
            }
        }

        // Tooltips for Right Creative Tabs (Advanced)
        if (tileEntity instanceof TileEntityAdvancedUtilityCabinet) {
            TileEntityAdvancedUtilityCabinet adv = (TileEntityAdvancedUtilityCabinet) tileEntity;
            int rightTabX = left + this.imageWidth;
            for (int i = 0; i < 4; i++) {
                int tabY = top + 8 + i * 28;
                if (mouseX >= rightTabX && mouseX <= rightTabX + 27 && mouseY >= tabY && mouseY < tabY + 26) {
                    List<ITextComponent> tooltip = new ArrayList<>();
                    if (i == 0) {
                        tooltip.add(new StringTextComponent(TextFormatting.RED + "Auto-Void Filter: " + MaterialHelper.VOID_FILTER_LABELS[adv.getVoidFilterIndex()]));
                        tooltip.add(new StringTextComponent(TextFormatting.GRAY + "Automatically voids incoming items with durability at or below threshold."));
                        tooltip.add(new StringTextComponent(TextFormatting.DARK_GRAY + "Click to cycle threshold"));
                    } else if (i == 1) {
                        tooltip.add(new StringTextComponent(TextFormatting.GOLD + "Acceptance Mode: " + (adv.isUniversalMode() ? "Universal (Any Non-Stackable)" : "Material-Kinded")));
                        tooltip.add(new StringTextComponent(TextFormatting.GRAY + (adv.isUniversalMode() ? "Accepts any gear, potions, or enchanted books together." : "Restricted to matching material kind (e.g. Gold only).")));
                        tooltip.add(new StringTextComponent(TextFormatting.DARK_GRAY + "Click to toggle mode"));
                    } else if (i == 2) {
                        tooltip.add(new StringTextComponent(TextFormatting.AQUA + "Match NBT: " + (adv.isMatchNbt() ? "ON (Strict)" : "OFF (Ignore NBT)")));
                        tooltip.add(new StringTextComponent(TextFormatting.GRAY + (adv.isMatchNbt() ? "Items with different enchantments/data are stored in separate slots." : "Items ignore enchantments/data and stack together.")));
                        tooltip.add(new StringTextComponent(TextFormatting.DARK_GRAY + "Click to toggle NBT strictness"));
                    } else if (i == 3) {
                        tooltip.add(new StringTextComponent(TextFormatting.GREEN + "Match Durability: " + (adv.isMatchMeta() ? "ON (Strict)" : "OFF (Ignore Durability)")));
                        tooltip.add(new StringTextComponent(TextFormatting.GRAY + (adv.isMatchMeta() ? "Items with different damage values are stored in separate slots." : "Damaged items merge into the same stack.")));
                        tooltip.add(new StringTextComponent(TextFormatting.DARK_GRAY + "Click to toggle Durability strictness"));
                    }
                    this.renderComponentTooltip(matrixStack, tooltip, mouseX, mouseY);
                    return;
                }
            }
        }
    }

    @Override
    protected void renderLabels(MatrixStack matrixStack, int mouseX, int mouseY) {
        // 1. Cabinet Title and Capacity Counter
        String title = this.title.getString();
        this.font.draw(matrixStack, title, 8, 6, 0x404040);

        String countStr = tileEntity.getTotalCount() + "/" + tileEntity.getMaxCapacity();
        int countW = this.font.width(countStr);
        this.font.draw(matrixStack, countStr, 168 - countW, 6, 0x404040);

        // 2. Exact Vanilla Inventory Label
        this.font.draw(matrixStack, this.inventory.getDisplayName(), 8, 128, 0x404040);

        // 3. Page Indicator between < and > buttons when scrolling needed
        if (needsScrollBars()) {
            String pageStr = (this.menu.getScrollRow() + 1) + "/" + (this.menu.getMaxScrollRow() + 1);
            int pageW = this.font.width(pageStr);
            this.font.draw(matrixStack, pageStr, 144 - pageW / 2, 128, 0x404040);
        }

        // 4. Custom stack count rendering for virtual entries in the 6x9 grid
        List<CabinetItemEntry> entries = this.menu.getFilteredEntries();
        int scrollOffset = this.menu.getScrollRow() * CabinetType.VISIBLE_COLS;

        for (int i = 0; i < CabinetType.VISIBLE_SLOTS; i++) {
            int entryIndex = scrollOffset + i;
            if (entryIndex < entries.size()) {
                CabinetItemEntry entry = entries.get(entryIndex);
                int count = entry.getCount();
                if (count > 1) {
                    int col = i % CabinetType.VISIBLE_COLS;
                    int row = i / CabinetType.VISIBLE_COLS;
                    int slotX = 8 + col * 18;
                    int slotY = 18 + row * 18;

                    String countText = String.valueOf(count);

                    if (count >= 100) {
                        matrixStack.pushPose();
                        float scale = 0.75F;
                        matrixStack.scale(scale, scale, 1.0F);
                        int textW = this.font.width(countText);
                        float scaledX = (slotX + 17 - (textW * scale)) / scale;
                        float scaledY = (slotY + 16 - (8 * scale)) / scale;
                        this.font.drawShadow(matrixStack, countText, scaledX, scaledY, 0xFFFFFF);
                        matrixStack.popPose();
                    } else {
                        int textW = this.font.width(countText);
                        this.font.drawShadow(matrixStack, countText, slotX + 17 - textW, slotY + 9, 0xFFFFFF);
                    }
                }
            }
        }
    }

    @Override
    protected void renderBg(MatrixStack matrixStack, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);

        int left = (this.width - this.imageWidth) / 2;
        int top = (this.height - this.imageHeight) / 2;

        // 1. Draw Left Creative Tabs (0..4: Categories, 5: Sort)
        ItemStack[] leftIcons = {
                new ItemStack(Blocks.CHEST),
                new ItemStack(Items.IRON_SWORD),
                new ItemStack(Items.IRON_CHESTPLATE),
                new ItemStack(Items.POTION),
                new ItemStack(Items.ENCHANTED_BOOK),
                new ItemStack(Blocks.HOPPER)
        };

        for (int i = 0; i < 6; i++) {
            int tabY = top + 8 + i * 28;
            boolean isSel = (i == this.menu.getCategoryFilter() && i < 5);
            drawCreativeTab(matrixStack, left, tabY, isSel, true, leftIcons[i]);
        }

        // 2. Draw Right Creative Tabs (Advanced Settings)
        if (tileEntity instanceof TileEntityAdvancedUtilityCabinet) {
            ItemStack[] rightIcons = {
                    new ItemStack(Items.LAVA_BUCKET),
                    new ItemStack(Items.GOLDEN_CHESTPLATE),
                    new ItemStack(Items.NAME_TAG),
                    new ItemStack(Blocks.ANVIL)
            };
            for (int i = 0; i < 4; i++) {
                int tabY = top + 8 + i * 28;
                drawCreativeTab(matrixStack, left + this.imageWidth, tabY, false, false, rightIcons[i]);
            }
        }

        // 3. Draw Vanilla Double Chest Texture (176 x 222) - Drawn on top so unselected tabs tuck behind!
        this.minecraft.getTextureManager().bind(VANILLA_DOUBLE_CHEST);
        this.blit(matrixStack, left, top, 0, 0, this.imageWidth, this.imageHeight);

        // 4. Overwrite border for active tab so it seamlessly connects into the double chest GUI
        int activeTab = this.menu.getCategoryFilter();
        if (activeTab >= 0 && activeTab < 5) {
            int activeTabY = top + 8 + activeTab * 28;
            fill(matrixStack, left, activeTabY + 1, left + 1, activeTabY + 25, 0xFFC6C6C6);
        }
    }

    /**
     * Draw authentic protruding Minecraft creative tab button
     */
    private void drawCreativeTab(MatrixStack matrixStack, int anchorX, int tabY, boolean isSelected, boolean isLeft, ItemStack icon) {
        int tabW = isSelected ? 28 : 25;
        int tabH = 26;

        if (isLeft) {
            int x = anchorX - tabW;
            int fillCol = isSelected ? 0xFFC6C6C6 : 0xFFB0B0B0;

            // Background Fill
            fill(matrixStack, x, tabY, anchorX, tabY + tabH, fillCol);
            // Outer Dark Border
            fill(matrixStack, x, tabY, anchorX, tabY + 1, 0xFF373737);
            fill(matrixStack, x, tabY, x + 1, tabY + tabH, 0xFF373737);
            fill(matrixStack, x, tabY + tabH - 1, anchorX, tabY + tabH, 0xFF373737);
            if (!isSelected) {
                fill(matrixStack, anchorX - 1, tabY, anchorX, tabY + tabH, 0xFF373737);
            }
            // Inner Highlights & Shadows
            fill(matrixStack, x + 1, tabY + 1, anchorX, tabY + 2, 0xFFFFFFFF);
            fill(matrixStack, x + 1, tabY + 1, x + 2, tabY + tabH - 1, 0xFFFFFFFF);
            fill(matrixStack, x + 1, tabY + tabH - 2, anchorX, tabY + tabH - 1, 0xFF555555);

            // Item Icon
            this.itemRenderer.renderGuiItem(icon, x + (isSelected ? 6 : 5), tabY + 5);
        } else {
            // Right Side Tab
            int x = anchorX;
            int fillCol = 0xFFC6C6C6;

            // Background Fill
            fill(matrixStack, x, tabY, x + tabW, tabY + tabH, fillCol);
            // Outer Dark Border
            fill(matrixStack, x, tabY, x + tabW, tabY + 1, 0xFF373737);
            fill(matrixStack, x + tabW - 1, tabY, x + tabW, tabY + tabH, 0xFF373737);
            fill(matrixStack, x, tabY + tabH - 1, x + tabW, tabY + tabH, 0xFF373737);
            // Inner Highlights & Shadows
            fill(matrixStack, x, tabY + 1, x + tabW - 1, tabY + 2, 0xFFFFFFFF);
            fill(matrixStack, x + tabW - 2, tabY + 1, x + tabW - 1, tabY + tabH - 1, 0xFF555555);
            fill(matrixStack, x, tabY + tabH - 2, x + tabW - 1, tabY + tabH - 1, 0xFF555555);

            // Item Icon
            this.itemRenderer.renderGuiItem(icon, x + 5, tabY + 5);
        }
    }
}
