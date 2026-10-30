package org.sawiq.safecrystal.gui;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.sawiq.safecrystal.SafeCrystalClient;
import org.sawiq.safecrystal.compat.Canvas;
import org.sawiq.safecrystal.compat.CompatScreen;
import org.sawiq.safecrystal.compat.ItemIds;
import org.sawiq.safecrystal.compat.Screens;
import org.sawiq.safecrystal.config.SafeCrystalConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Settings plus a two-panel picker: valuables on the left, every other item on the right.
 * Changes are made on a copy and only saved with Done.
 */
public final class SafeCrystalScreen extends CompatScreen {
    private static final int MARGIN = 12;
    private static final int MIDDLE_WIDTH = 40;
    private static final int GAP = 8;
    private static final int TOP = 30;
    private static final int PANEL_TOP = TOP + 60;

    private final Screen parent;
    private final SafeCrystalConfig working;
    private final Set<String> valuableIds;
    private final List<ItemListPanel.Entry> allItems;
    private final ItemListPanel valuablePanel = new ItemListPanel(entry -> move(List.of(entry.id()), false));
    private final ItemListPanel otherPanel = new ItemListPanel(entry -> move(List.of(entry.id()), true));
    private EditBox search;
    private int rightPanelX;

    public SafeCrystalScreen(Screen parent) {
        super(Component.translatable("screen.safecrystal.title"));
        this.parent = parent;
        this.working = SafeCrystalClient.configStore().get().copy();
        this.valuableIds = new LinkedHashSet<>(working.valuableItemIds);
        this.allItems = loadAllItems();
    }

    @Override
    protected void init() {
        int panelWidth = (width - MARGIN * 2 - MIDDLE_WIDTH - GAP * 2) / 2;
        int leftX = MARGIN;
        int middleX = leftX + panelWidth + GAP;
        int rightX = middleX + MIDDLE_WIDTH + GAP;
        rightPanelX = rightX;
        int panelTop = PANEL_TOP;
        int panelHeight = Math.max(40, height - 50 - panelTop);

        addRenderableWidget(CycleButton.onOffBuilder(working.enabled)
                .create(leftX, TOP, Math.min(panelWidth, 160), 20, Component.translatable("screen.safecrystal.enabled"),
                        (button, value) -> working.enabled = value));
        addRenderableWidget(new RadiusSlider(rightX, TOP, Math.min(panelWidth, 200)));

        String previousQuery = search == null ? "" : search.getValue();
        search = new EditBox(font, rightX, panelTop - 22, panelWidth, 18, Component.translatable("screen.safecrystal.search"));
        search.setValue(previousQuery);
        search.setHint(Component.translatable("screen.safecrystal.search_hint").withStyle(ChatFormatting.DARK_GRAY));
        search.setResponder(text -> refreshPanels());
        addRenderableWidget(search);

        valuablePanel.setBounds(leftX, panelTop, panelWidth, panelHeight);
        otherPanel.setBounds(rightX, panelTop, panelWidth, panelHeight);

        int buttonY = panelTop + 8;
        addMiddleButton(middleX, buttonY, "<", "screen.safecrystal.btn.add",
                () -> move(otherPanel.selectedIds(), true));
        addMiddleButton(middleX, buttonY + 24, ">", "screen.safecrystal.btn.remove",
                () -> move(valuablePanel.selectedIds(), false));
        addMiddleButton(middleX, buttonY + 56, "<<", "screen.safecrystal.btn.add_filtered",
                () -> move(otherPanel.entries().stream().map(ItemListPanel.Entry::id).toList(), true));
        addMiddleButton(middleX, buttonY + 80, ">>", "screen.safecrystal.btn.remove_all",
                () -> move(new ArrayList<>(valuableIds), false));

        int bottomY = height - 28;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> saveAndClose())
                .bounds(width / 2 - 154, bottomY, 150, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(width / 2 + 4, bottomY, 150, 20).build());

        refreshPanels();
    }

    @Override
    protected void renderForeground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        canvas.centeredText(title, width / 2, 10, 0xFFFFFFFF);
        valuablePanel.render(canvas, mouseX, mouseY);
        otherPanel.render(canvas, mouseX, mouseY);
        canvas.text(Component.translatable("screen.safecrystal.selected", valuableIds.size()),
                MARGIN, PANEL_TOP - 11, 0xFFFFFFFF, true);
        canvas.text(Component.translatable("screen.safecrystal.all_items"),
                rightPanelX, TOP + 26, 0xFFFFFFFF, true);
        canvas.centeredText(Component.translatable("screen.safecrystal.multiselect_hint"), width / 2, height - 44, 0xFFA0A0A0);
    }

    @Override
    protected boolean onMouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        boolean shift = isShiftDown();
        boolean control = isControlDown();
        return valuablePanel.click(mouseX, mouseY, shift, control) || otherPanel.click(mouseX, mouseY, shift, control);
    }

    @Override
    protected boolean onMouseScrolled(double mouseX, double mouseY, double amount) {
        return valuablePanel.scroll(mouseX, mouseY, amount) || otherPanel.scroll(mouseX, mouseY, amount);
    }

    @Override
    public void onClose() {
        Screens.open(parent);
    }

    private void saveAndClose() {
        working.valuableItemIds = new ArrayList<>(valuableIds);
        SafeCrystalClient.configStore().replace(working);
        onClose();
    }

    private void addMiddleButton(int x, int y, String label, String tooltipKey, Runnable action) {
        Button button = Button.builder(Component.literal(label), pressed -> action.run())
                .bounds(x, y, MIDDLE_WIDTH, 20)
                .build();
        button.setTooltip(Tooltip.create(Component.translatable(tooltipKey)));
        addRenderableWidget(button);
    }

    private void move(List<String> ids, boolean makeValuable) {
        if (makeValuable) {
            valuableIds.addAll(ids);
        } else {
            ids.forEach(valuableIds::remove);
        }
        valuablePanel.clearSelection();
        otherPanel.clearSelection();
        refreshPanels();
    }

    private void refreshPanels() {
        String query = search == null ? "" : search.getValue().strip().toLowerCase(Locale.ROOT);
        List<ItemListPanel.Entry> valuable = new ArrayList<>();
        List<ItemListPanel.Entry> other = new ArrayList<>();
        for (ItemListPanel.Entry entry : allItems) {
            if (valuableIds.contains(entry.id())) {
                valuable.add(entry);
            } else if (query.isEmpty()
                    || entry.id().contains(query)
                    || entry.name().getString().toLowerCase(Locale.ROOT).contains(query)) {
                other.add(entry);
            }
        }
        valuablePanel.setEntries(valuable);
        otherPanel.setEntries(other);
    }

    /**
     * Item stacks need the item data components, which are only bound once a world is loaded.
     * From the main menu (Mod Menu) the list therefore shows names without icons.
     */
    private static List<ItemListPanel.Entry> loadAllItems() {
        boolean canCreateStacks = Minecraft.getInstance().level != null;
        List<ItemListPanel.Entry> entries = new ArrayList<>();
        for (Item item : ItemIds.allItems()) {
            if (item == Items.AIR) {
                continue;
            }
            if (canCreateStacks) {
                ItemStack stack = item.getDefaultInstance();
                entries.add(new ItemListPanel.Entry(ItemIds.id(item), stack, stack.getHoverName()));
            } else {
                entries.add(new ItemListPanel.Entry(ItemIds.id(item), null, Component.translatable(item.getDescriptionId())));
            }
        }
        entries.sort(Comparator.comparing(entry -> entry.name().getString(), String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    private final class RadiusSlider extends AbstractSliderButton {
        RadiusSlider(int x, int y, int width) {
            super(x, y, width, 20, Component.empty(), working.radius / (double) SafeCrystalConfig.MAX_RADIUS);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("screen.safecrystal.radius", working.radius));
        }

        @Override
        protected void applyValue() {
            working.radius = (int) Math.round(value * SafeCrystalConfig.MAX_RADIUS);
        }
    }
}
