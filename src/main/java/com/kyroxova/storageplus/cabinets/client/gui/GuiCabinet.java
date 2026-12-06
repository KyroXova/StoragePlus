package com.kyroxova.storageplus.cabinets.client.gui;

import com.kyroxova.storageplus.cabinets.CabinetType;
import com.kyroxova.storageplus.cabinets.container.ContainerCabinet;
import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.data.MaterialHelper;
import com.kyroxova.storageplus.cabinets.tile.TileEntityAdvancedUtilityCabinet;
import com.kyroxova.storageplus.cabinets.tile.TileEntityUtilityCabinet;
import com.kyroxova.storageplus.network.MessageCabinetAction;
import com.kyroxova.storageplus.network.MessageCabinetScroll;
import com.kyroxova.storageplus.network.PacketHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@SideOnly(Side.CLIENT)
public class GuiCabinet extends GuiContainer {

    private static final ResourceLocation VANILLA_DOUBLE_CHEST = new ResourceLocation("textures/gui/container/generic_54.png");

    private final TileEntityUtilityCabinet tileEntity;
    private final CabinetType type;
    private final ContainerCabinet container;

    // Compact page buttons at the double-chest gap line
    private GuiButton btnScrollLeft;
    private GuiButton btnScrollRight;

    private int sortMode = 0;
    private static final String[] SORT_NAMES = {"Count (High to Low)", "Name (A-Z)", "Durability (Pristine First)", "Item ID / Mod"};

    public GuiCabinet(InventoryPlayer playerInventory, TileEntityUtilityCabinet tileEntity) {
        super(new ContainerCabinet(playerInventory, tileEntity));
        this.container = (ContainerCabinet) this.inventorySlots;
        this.tileEntity = tileEntity;
        this.type = tileEntity.getType();
        this.xSize = 176;
        this.ySize = 222;
    }

    @Override
    public void initGui() {
        super.initGui();

        int left = (this.width - this.xSize) / 2;
        int top = (this.height - this.ySize) / 2;

        this.buttonList.clear();

        // Discreet arrow buttons on the right side of the gap line
        this.btnScrollLeft = this.addButton(new GuiButton(10, left + 130, top + 126, 12, 12, "<"));
        this.btnScrollRight = this.addButton(new GuiButton(11, left + 156, top + 126, 12, 12, ">"));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 10) {
            // Previous page
            if (container.getScrollRow() > 0) {
                int newRow = container.getScrollRow() - 1;
                container.setScrollRow(newRow);
                PacketHandler.INSTANCE.sendToServer(new MessageCabinetScroll(newRow));
            }
            return;
        }

        if (button.id == 11) {
            // Next page
            if (container.getScrollRow() < container.getMaxScrollRow()) {
                int newRow = container.getScrollRow() + 1;
                container.setScrollRow(newRow);
                PacketHandler.INSTANCE.sendToServer(new MessageCabinetScroll(newRow));
            }
            return;
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int dWheel = Mouse.getEventDWheel();
        if (dWheel != 0 && needsScrollBars()) {
            int maxScroll = container.getMaxScrollRow();
            if (maxScroll > 0) {
                int newRow = container.getScrollRow() + (dWheel < 0 ? 1 : -1);
                newRow = Math.max(0, Math.min(maxScroll, newRow));
                if (newRow != container.getScrollRow()) {
                    container.setScrollRow(newRow);
                    PacketHandler.INSTANCE.sendToServer(new MessageCabinetScroll(newRow));
                }
            }
        }
    }

    private boolean needsScrollBars() {
        return container.getTotalRows() > CabinetType.VISIBLE_ROWS;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);

        if (mouseButton == 0) {
            int left = (this.width - this.xSize) / 2;
            int top = (this.height - this.ySize) / 2;

            // 1. Check Left Creative Tabs (0..4: Categories, 5: Sort)
            for (int i = 0; i < 6; i++) {
                int tabY = top + 8 + i * 28;
                boolean isSel = (i == container.getCategoryFilter() && i < 5);
                int tabW = isSel ? 28 : 25;
                int tabX = left - tabW;

                if (mouseX >= tabX && mouseX < left && mouseY >= tabY && mouseY < tabY + 26) {
                    if (i < 5) {
                        // Category selection
                        container.setCategoryFilter(i);
                        PacketHandler.INSTANCE.sendToServer(new MessageCabinetAction(MessageCabinetAction.ACTION_SET_CATEGORY, i));
                        mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    } else {
                        // Sort action
                        sortMode = (sortMode + 1) % 4;
                        tileEntity.sortItems(sortMode);
                        PacketHandler.INSTANCE.sendToServer(new MessageCabinetAction(MessageCabinetAction.ACTION_SORT, sortMode));
                        mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    }
                    return;
                }
            }

            // 2. Check Right Creative Tabs (Advanced Cabinet Settings)
            if (tileEntity instanceof TileEntityAdvancedUtilityCabinet) {
                TileEntityAdvancedUtilityCabinet adv = (TileEntityAdvancedUtilityCabinet) tileEntity;
                int rightTabX = left + this.xSize;
                for (int i = 0; i < 4; i++) {
                    int tabY = top + 8 + i * 28;
                    if (mouseX >= rightTabX && mouseX <= rightTabX + 27 && mouseY >= tabY && mouseY < tabY + 26) {
                        int action = i; // 0: Void, 1: Mode, 2: NBT, 3: Meta
                        if (action == 0) adv.cycleVoidFilter();
                        if (action == 1) adv.toggleUniversalMode();
                        if (action == 2) adv.toggleMatchNbt();
                        if (action == 3) adv.toggleMatchMeta();
                        PacketHandler.INSTANCE.sendToServer(new MessageCabinetAction(action));
                        mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                        return;
                    }
                }
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();

        boolean hasScroll = needsScrollBars();
        if (btnScrollLeft != null) {
            btnScrollLeft.visible = hasScroll;
            btnScrollLeft.enabled = hasScroll && container.getScrollRow() > 0;
        }
        if (btnScrollRight != null) {
            btnScrollRight.visible = hasScroll;
            btnScrollRight.enabled = hasScroll && container.getScrollRow() < container.getMaxScrollRow();
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
        this.renderHoveredToolTip(mouseX, mouseY);

        int left = (this.width - this.xSize) / 2;
        int top = (this.height - this.ySize) / 2;

        // Tooltips for Left Creative Tabs
        for (int i = 0; i < 6; i++) {
            int tabY = top + 8 + i * 28;
            boolean isSel = (i == container.getCategoryFilter() && i < 5);
            int tabW = isSel ? 28 : 25;
            int tabX = left - tabW;

            if (mouseX >= tabX && mouseX < left && mouseY >= tabY && mouseY < tabY + 26) {
                List<String> tooltip = new ArrayList<>();
                switch (i) {
                    case 0:
                        tooltip.add(TextFormatting.GOLD + "Category: All Items");
                        tooltip.add(TextFormatting.GRAY + "Shows all stored items");
                        break;
                    case 1:
                        tooltip.add(TextFormatting.YELLOW + "Category: Weapons & Tools");
                        tooltip.add(TextFormatting.GRAY + "Shows swords, tools, bows, shields, etc.");
                        break;
                    case 2:
                        tooltip.add(TextFormatting.AQUA + "Category: Armor");
                        tooltip.add(TextFormatting.GRAY + "Shows helmets, chestplates, leggings, boots");
                        break;
                    case 3:
                        tooltip.add(TextFormatting.LIGHT_PURPLE + "Category: Potions");
                        tooltip.add(TextFormatting.GRAY + "Shows all potion variants");
                        break;
                    case 4:
                        tooltip.add(TextFormatting.GREEN + "Category: Enchanted Books");
                        tooltip.add(TextFormatting.GRAY + "Shows enchanted books");
                        break;
                    case 5:
                        tooltip.add(TextFormatting.WHITE + "Sort Items: " + TextFormatting.YELLOW + SORT_NAMES[sortMode]);
                        tooltip.add(TextFormatting.DARK_GRAY + "Click to cycle sort mode");
                        break;
                }
                this.drawHoveringText(tooltip, mouseX, mouseY);
                return;
            }
        }

        // Tooltips for Right Creative Tabs (Advanced)
        if (tileEntity instanceof TileEntityAdvancedUtilityCabinet) {
            TileEntityAdvancedUtilityCabinet adv = (TileEntityAdvancedUtilityCabinet) tileEntity;
            int rightTabX = left + this.xSize;
            for (int i = 0; i < 4; i++) {
                int tabY = top + 8 + i * 28;
                if (mouseX >= rightTabX && mouseX <= rightTabX + 27 && mouseY >= tabY && mouseY < tabY + 26) {
                    List<String> tooltip = new ArrayList<>();
                    if (i == 0) {
                        tooltip.add(TextFormatting.RED + "Auto-Void Filter: " + MaterialHelper.VOID_FILTER_LABELS[adv.getVoidFilterIndex()]);
                        tooltip.add(TextFormatting.GRAY + "Automatically voids incoming items with durability at or below threshold.");
                        tooltip.add(TextFormatting.DARK_GRAY + "Click to cycle threshold");
                    } else if (i == 1) {
                        tooltip.add(TextFormatting.GOLD + "Acceptance Mode: " + (adv.isUniversalMode() ? "Universal (Any Non-Stackable)" : "Material-Kinded"));
                        tooltip.add(TextFormatting.GRAY + (adv.isUniversalMode() ? "Accepts any gear, potions, or enchanted books together." : "Restricted to matching material kind (e.g. Gold only)."));
                        tooltip.add(TextFormatting.DARK_GRAY + "Click to toggle mode");
                    } else if (i == 2) {
                        tooltip.add(TextFormatting.AQUA + "Match NBT: " + (adv.isMatchNbt() ? "ON (Strict)" : "OFF (Ignore NBT)"));
                        tooltip.add(TextFormatting.GRAY + (adv.isMatchNbt() ? "Items with different enchantments/data are stored in separate slots." : "Items ignore enchantments/data and stack together."));
                        tooltip.add(TextFormatting.DARK_GRAY + "Click to toggle NBT strictness");
                    } else if (i == 3) {
                        tooltip.add(TextFormatting.GREEN + "Match Durability: " + (adv.isMatchMeta() ? "ON (Strict)" : "OFF (Ignore Durability)"));
                        tooltip.add(TextFormatting.GRAY + (adv.isMatchMeta() ? "Items with different damage values are stored in separate slots." : "Damaged items merge into the same stack."));
                        tooltip.add(TextFormatting.DARK_GRAY + "Click to toggle Durability strictness");
                    }
                    this.drawHoveringText(tooltip, mouseX, mouseY);
                    return;
                }
            }
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        // 1. Cabinet Title and Capacity Counter
        String title = I18n.format("tile.storageplus." + type.getRegistryName() + ".name");
        this.fontRenderer.drawString(title, 8, 6, 0x404040);

        String countStr = tileEntity.getTotalCount() + "/" + tileEntity.getMaxCapacity();
        int countW = this.fontRenderer.getStringWidth(countStr);
        this.fontRenderer.drawString(countStr, 168 - countW, 6, 0x404040);

        // 2. Exact Vanilla Inventory Label
        this.fontRenderer.drawString(I18n.format("container.inventory"), 8, 128, 0x404040);

        // 3. Page Indicator between < and > buttons when scrolling needed
        if (needsScrollBars()) {
            String pageStr = (container.getScrollRow() + 1) + "/" + (container.getMaxScrollRow() + 1);
            int pageW = this.fontRenderer.getStringWidth(pageStr);
            this.fontRenderer.drawString(pageStr, 144 - pageW / 2, 128, 0x404040);
        }

        // 4. Custom stack count rendering for virtual entries in the 6x9 grid
        List<CabinetItemEntry> entries = container.getFilteredEntries();
        int scrollOffset = container.getScrollRow() * CabinetType.VISIBLE_COLS;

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
                    GlStateManager.disableLighting();
                    GlStateManager.disableDepth();
                    GlStateManager.disableBlend();

                    if (count >= 100) {
                        GlStateManager.pushMatrix();
                        float scale = 0.75F;
                        GlStateManager.scale(scale, scale, 1.0F);
                        int textW = this.fontRenderer.getStringWidth(countText);
                        float scaledX = (slotX + 17 - (textW * scale)) / scale;
                        float scaledY = (slotY + 16 - (8 * scale)) / scale;
                        this.fontRenderer.drawStringWithShadow(countText, scaledX, scaledY, 0xFFFFFF);
                        GlStateManager.popMatrix();
                    } else {
                        int textW = this.fontRenderer.getStringWidth(countText);
                        this.fontRenderer.drawStringWithShadow(countText, slotX + 17 - textW, slotY + 9, 0xFFFFFF);
                    }

                    GlStateManager.enableLighting();
                    GlStateManager.enableDepth();
                }
            }
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        int left = (this.width - this.xSize) / 2;
        int top = (this.height - this.ySize) / 2;

        // 1. Draw Left Creative Tabs (0..4: Categories, 5: Sort)
        ItemStack[] leftIcons = {
                new ItemStack(Blocks.CHEST),
                new ItemStack(Items.IRON_SWORD),
                new ItemStack(Items.IRON_CHESTPLATE),
                new ItemStack(Items.POTIONITEM),
                new ItemStack(Items.ENCHANTED_BOOK),
                new ItemStack(Blocks.HOPPER)
        };

        for (int i = 0; i < 6; i++) {
            int tabY = top + 8 + i * 28;
            boolean isSel = (i == container.getCategoryFilter() && i < 5);
            drawCreativeTab(left, tabY, isSel, true, leftIcons[i]);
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
                drawCreativeTab(left + this.xSize, tabY, false, false, rightIcons[i]);
            }
        }

        // 3. Draw Vanilla Double Chest Texture (176 x 222) - Drawn on top so unselected tabs tuck behind!
        this.mc.getTextureManager().bindTexture(VANILLA_DOUBLE_CHEST);
        this.drawTexturedModalRect(left, top, 0, 0, this.xSize, this.ySize);

        // 4. Overwrite border for active tab so it seamlessly connects into the double chest GUI
        int activeTab = container.getCategoryFilter();
        if (activeTab >= 0 && activeTab < 5) {
            int activeTabY = top + 8 + activeTab * 28;
            drawRect(left, activeTabY + 1, left + 1, activeTabY + 25, 0xFFC6C6C6);
        }
    }

    /**
     * Draw authentic protruding Minecraft creative tab button
     */
    private void drawCreativeTab(int anchorX, int tabY, boolean isSelected, boolean isLeft, ItemStack icon) {
        int tabW = isSelected ? 28 : 25;
        int tabH = 26;

        if (isLeft) {
            int x = anchorX - tabW;
            int fillCol = isSelected ? 0xFFC6C6C6 : 0xFFB0B0B0;

            // Background Fill
            drawRect(x, tabY, anchorX, tabY + tabH, fillCol);
            // Outer Dark Border
            drawRect(x, tabY, anchorX, tabY + 1, 0xFF373737);
            drawRect(x, tabY, x + 1, tabY + tabH, 0xFF373737);
            drawRect(x, tabY + tabH - 1, anchorX, tabY + tabH, 0xFF373737);
            if (!isSelected) {
                drawRect(anchorX - 1, tabY, anchorX, tabY + tabH, 0xFF373737);
            }
            // Inner Highlights & Shadows
            drawRect(x + 1, tabY + 1, anchorX, tabY + 2, 0xFFFFFFFF);
            drawRect(x + 1, tabY + 1, x + 2, tabY + tabH - 1, 0xFFFFFFFF);
            drawRect(x + 1, tabY + tabH - 2, anchorX, tabY + tabH - 1, 0xFF555555);

            // Item Icon
            RenderHelper.enableGUIStandardItemLighting();
            this.itemRender.renderItemAndEffectIntoGUI(icon, x + (isSelected ? 6 : 5), tabY + 5);
            RenderHelper.disableStandardItemLighting();
        } else {
            // Right Side Tab
            int x = anchorX;
            int fillCol = 0xFFC6C6C6;

            // Background Fill
            drawRect(x, tabY, x + tabW, tabY + tabH, fillCol);
            // Outer Dark Border
            drawRect(x, tabY, x + tabW, tabY + 1, 0xFF373737);
            drawRect(x + tabW - 1, tabY, x + tabW, tabY + tabH, 0xFF373737);
            drawRect(x, tabY + tabH - 1, x + tabW, tabY + tabH, 0xFF373737);
            // Inner Highlights & Shadows
            drawRect(x, tabY + 1, x + tabW - 1, tabY + 2, 0xFFFFFFFF);
            drawRect(x + tabW - 2, tabY + 1, x + tabW - 1, tabY + tabH - 1, 0xFF555555);
            drawRect(x, tabY + tabH - 2, x + tabW - 1, tabY + tabH - 1, 0xFF555555);

            // Item Icon
            RenderHelper.enableGUIStandardItemLighting();
            this.itemRender.renderItemAndEffectIntoGUI(icon, x + 5, tabY + 5);
            RenderHelper.disableStandardItemLighting();
        }
    }
}
