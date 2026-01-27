package org.sawiq.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.sawiq.SafeCrystalConfig;
import org.sawiq.SafeCrystalConfigManager;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SafeCrystalConfigScreen extends Screen {
    private final Screen parent;

    private int padding;
    private int listTop;
    private int listHeight;

    private int leftListX;
    private int leftListWidth;
    private int middleX;
    private int middleWidth;
    private int rightListX;
    private int rightListWidth;

    private TextFieldWidget search;
    private SelectedListWidget selectedList;
    private AllItemsListWidget allItemsList;

    private ButtonWidget addButton;
    private ButtonWidget removeButton;
    private ButtonWidget addAllFilteredButton;
    private ButtonWidget removeAllFilteredButton;

    private ButtonWidget toggleEnabledButton;
    private RadiusSlider radiusSlider;

    private ButtonWidget doneButton;
    private ButtonWidget cancelButton;

    private SafeCrystalConfig working;
    private Set<String> selectedIds;

    private final Set<Identifier> noWorldIconBlacklist = new HashSet<>();

    private boolean backgroundRenderedThisFrame = false;

    private static boolean isShiftDown() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null) {
            return false;
        }
        long h = client.getWindow().getHandle();
        return org.lwjgl.glfw.GLFW.glfwGetKey(h, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || org.lwjgl.glfw.GLFW.glfwGetKey(h, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    private static boolean isControlDown() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null) {
            return false;
        }
        long h = client.getWindow().getHandle();
        return org.lwjgl.glfw.GLFW.glfwGetKey(h, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                || org.lwjgl.glfw.GLFW.glfwGetKey(h, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
    }

    public SafeCrystalConfigScreen(Screen parent) {
        super(Text.translatable("screen.safecrystal.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.working = copyConfig(SafeCrystalConfigManager.get());
        this.selectedIds = new HashSet<>(working.valuableItemIds);

        this.padding = 12;
        int top = 28;
        int bottomButtonsY = this.height - 32;
        this.listTop = top + 56;
        this.listHeight = Math.max(24, bottomButtonsY - this.listTop - 12);

        int availableWidth = this.width - padding * 2;
        this.middleWidth = 56;
        int gap = 10;
        int listsTotal = availableWidth - middleWidth - gap * 2;
        this.leftListWidth = Math.max(120, listsTotal / 2);
        this.rightListWidth = Math.max(120, listsTotal - leftListWidth);

        this.leftListX = padding;
        this.middleX = leftListX + leftListWidth + gap;
        this.rightListX = middleX + middleWidth + gap;

        this.toggleEnabledButton = ButtonWidget.builder(getEnabledButtonText(), b -> {
            working.enabled = !working.enabled;
            b.setMessage(getEnabledButtonText());
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null) {
                Text msg = Text.translatable(working.enabled ? "message.safecrystal.enabled" : "message.safecrystal.disabled")
                        .formatted(working.enabled ? Formatting.GREEN : Formatting.RED);
                client.player.sendMessage(msg, true);
            }
        }).dimensions(padding, top, 170, 20).build();
        this.addDrawableChild(toggleEnabledButton);

        this.radiusSlider = new RadiusSlider(padding + 178, top, 140, 20, working.radius);
        this.addDrawableChild(radiusSlider);

        this.search = new TextFieldWidget(this.textRenderer, rightListX, top + 28, rightListWidth, 20, Text.translatable("screen.safecrystal.search"));
        this.search.setSuggestion("");
        this.search.setChangedListener(s -> {
            if (allItemsList != null) {
                allItemsList.applyFilter(s);
            }
        });
        this.addDrawableChild(search);

        this.selectedList = new SelectedListWidget(this.client, leftListWidth, this.listHeight, this.listTop, 24);
        this.selectedList.setX(leftListX);
        this.addDrawableChild(selectedList);

        this.allItemsList = new AllItemsListWidget(this.client, rightListWidth, this.listHeight, this.listTop, 24);
        this.allItemsList.setX(rightListX);
        this.addDrawableChild(allItemsList);

        int middleButtonsTop = this.listTop + 24;
        int middleButtonW = middleWidth;
        int middleButtonH = 20;
        int middleButtonGap = 6;

        this.addButton = ButtonWidget.builder(Text.literal("<"), b -> {
            if (allItemsList == null) {
                return;
            }
            List<String> ids = allItemsList.getSelectedIds();
            if (ids.isEmpty()) {
                return;
            }
            for (String id : ids) {
                selectedIds.add(id);
            }
            allItemsList.clearSelection();
            refreshLists();
        }).dimensions(middleX, middleButtonsTop, middleButtonW, middleButtonH).build();
        this.addButton.setTooltip(Tooltip.of(Text.translatable("screen.safecrystal.btn.add")));

        this.removeButton = ButtonWidget.builder(Text.literal(">"), b -> {
            if (selectedList == null) {
                return;
            }
            List<String> ids = selectedList.getSelectedIds();
            if (ids.isEmpty()) {
                return;
            }
            for (String id : ids) {
                selectedIds.remove(id);
            }
            selectedList.clearSelection();
            refreshLists();
        }).dimensions(middleX, middleButtonsTop + (middleButtonH + middleButtonGap), middleButtonW, middleButtonH).build();
        this.removeButton.setTooltip(Tooltip.of(Text.translatable("screen.safecrystal.btn.remove")));

        this.addAllFilteredButton = ButtonWidget.builder(Text.literal("<<"), b -> {
            if (allItemsList != null) {
                for (String id : allItemsList.getVisibleIds()) {
                    selectedIds.add(id);
                }
                refreshLists();
            }
        }).dimensions(middleX, middleButtonsTop + 2 * (middleButtonH + middleButtonGap), middleButtonW, middleButtonH).build();
        this.addAllFilteredButton.setTooltip(Tooltip.of(Text.translatable("screen.safecrystal.btn.add_filtered")));

        this.removeAllFilteredButton = ButtonWidget.builder(Text.literal(">>"), b -> {
            if (selectedList != null) {
                for (String id : selectedList.getVisibleIds()) {
                    selectedIds.remove(id);
                }
                refreshLists();
            }
        }).dimensions(middleX, middleButtonsTop + 3 * (middleButtonH + middleButtonGap), middleButtonW, middleButtonH).build();
        this.removeAllFilteredButton.setTooltip(Tooltip.of(Text.translatable("screen.safecrystal.btn.remove_all")));

        this.addDrawableChild(addButton);
        this.addDrawableChild(removeButton);
        this.addDrawableChild(addAllFilteredButton);
        this.addDrawableChild(removeAllFilteredButton);

        refreshLists();

        this.doneButton = ButtonWidget.builder(Text.translatable("screen.safecrystal.done"), b -> {
            working.radius = radiusSlider.getRadius();
            working.valuableItemIds = new ArrayList<>(selectedIds);
            working.rebuildCache();

            SafeCrystalConfigManager.get().enabled = working.enabled;
            SafeCrystalConfigManager.get().radius = working.radius;
            SafeCrystalConfigManager.get().valuableItemIds = working.valuableItemIds;
            SafeCrystalConfigManager.save();

            this.close();
        }).dimensions(this.width / 2 - 154, bottomButtonsY, 150, 20).build();

        this.cancelButton = ButtonWidget.builder(Text.translatable("screen.safecrystal.cancel"), b -> this.close())
                .dimensions(this.width / 2 + 4, bottomButtonsY, 150, 20).build();

        this.addDrawableChild(doneButton);
        this.addDrawableChild(cancelButton);

        super.init();
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }

    private class SelectedListWidget extends ElementListWidget<SelectedItemEntry> {
        private final Set<String> selectedUiIds = new LinkedHashSet<>();
        private int lastSelectedIndex = -1;
        private List<String> visibleIds = List.of();

        public SelectedListWidget(MinecraftClient client, int width, int height, int top, int itemHeight) {
            super(client, width, height, top, itemHeight);
        }

        public void rebuild(String ignored) {
            this.clearEntries();

            List<Item> items = new ArrayList<>();
            for (String idStr : selectedIds) {
                Identifier id = Identifier.tryParse(idStr);
                if (id == null) {
                    continue;
                }
                Item item = Registries.ITEM.get(id);
                if (item != null) {
                    items.add(item);
                }
            }

            items.sort(Comparator.comparing(i -> i.getName().getString().toLowerCase(Locale.ROOT)));

            List<String> visible = new ArrayList<>();
            for (Item item : items) {
                Identifier id = Registries.ITEM.getId(item);
                if (id != null) {
                    visible.add(id.toString());
                }
                addEntry(new SelectedItemEntry(item));
            }

            this.visibleIds = visible;
            this.selectedUiIds.retainAll(this.visibleIds);
            if (lastSelectedIndex >= this.visibleIds.size()) {
                lastSelectedIndex = -1;
            }
        }

        public List<String> getSelectedIds() {
            return new ArrayList<>(selectedUiIds);
        }

        public void clearSelection() {
            selectedUiIds.clear();
            lastSelectedIndex = -1;
        }

        public List<String> getVisibleIds() {
            return visibleIds;
        }

        private void handleClick(String id, int index) {
            if (id == null) {
                return;
            }
            if (isShiftDown() && lastSelectedIndex >= 0) {
                int a = Math.min(lastSelectedIndex, index);
                int b = Math.max(lastSelectedIndex, index);
                selectedUiIds.clear();
                for (int i = a; i <= b && i < visibleIds.size(); i++) {
                    selectedUiIds.add(visibleIds.get(i));
                }
                return;
            }

            if (isControlDown()) {
                if (selectedUiIds.contains(id)) {
                    selectedUiIds.remove(id);
                } else {
                    selectedUiIds.add(id);
                }
                lastSelectedIndex = index;
                return;
            }

            selectedUiIds.clear();
            selectedUiIds.add(id);
            lastSelectedIndex = index;
        }

        @Override
        public int getRowWidth() {
            return leftListWidth;
        }

        @Override
        protected int getScrollbarX() {
            return leftListX + leftListWidth - 6;
        }
    }

    private class SelectedItemEntry extends ElementListWidget.Entry<SelectedItemEntry> {
        private final Item item;
        private final Identifier id;

        public SelectedItemEntry(Item item) {
            this.item = item;
            this.id = Registries.ITEM.getId(item);
        }

        @Override
        public List<? extends net.minecraft.client.gui.Element> children() {
            return List.of();
        }

        @Override
        public List<? extends net.minecraft.client.gui.Selectable> selectableChildren() {
            return List.of();
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            if (click.button() != 0) {
                return false;
            }
            if (id == null || selectedList == null) {
                return false;
            }
            String idStr = id.toString();
            int idx = selectedList.children().indexOf(this);
            selectedList.handleClick(idStr, idx);
            return true;
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, boolean hovered, float tickDelta) {
            int entryHeight = this.getHeight();
            int y = this.getY();
            int x = selectedList == null ? this.getX() : selectedList.getRowLeft();

            boolean selected = id != null && selectedList != null && selectedList.selectedUiIds.contains(id.toString());
            int color = selected ? 0xFF55FF55 : 0xFFFFFFFF;

            int rowLeft = selectedList.getRowLeft();
            int rowRight = rowLeft + selectedList.getRowWidth();

            int y1 = y;
            int y2 = y + entryHeight + 2;

            if (hovered) {
                context.fill(rowLeft, y1, rowRight, y2, 0x22000000);
            }
            if (selected) {
                context.fill(rowLeft, y1, rowRight, y2, 0x1A55FF55);
            }

            MinecraftClient client = MinecraftClient.getInstance();
            boolean canTryIcon = client.world != null || (id != null && !noWorldIconBlacklist.contains(id));
            if (canTryIcon) {
                try {
                    context.drawItem(item.getDefaultStack(), x + 2, y + 2);
                } catch (Throwable ignored) {
                    if (client.world == null) {
                        if (id != null) {
                            noWorldIconBlacklist.add(id);
                        }
                    }
                }
            }
            context.drawTextWithShadow(textRenderer, item.getName(), x + 26, y + 6, color);

            if (id != null) {
                context.drawTextWithShadow(textRenderer, Text.literal(id.toString()), x + 26, y + 16, 0xFF808080);
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.backgroundRenderedThisFrame = false;
        this.renderBackground(context, mouseX, mouseY, delta);

        int panelY1 = listTop - 2;
        int panelY2 = listTop + listHeight + 2;
        context.fill(leftListX - 2, panelY1, leftListX + leftListWidth + 2, panelY2, 0x66000000);
        context.fill(rightListX - 2, panelY1, rightListX + rightListWidth + 2, panelY2, 0x66000000);
        context.fill(middleX - 2, panelY1, middleX + middleWidth + 2, panelY2, 0x33000000);

        super.render(context, mouseX, mouseY, delta);

        if (search != null && search.getText().isEmpty()) {
            int color = 0xFF808080;
            context.drawTextWithShadow(this.textRenderer, Text.translatable("screen.safecrystal.search_hint"), search.getX() + 4, search.getY() + 6, color);
        }

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.translatable("screen.safecrystal.multiselect_hint"), this.width / 2, 22, 0xFFA0A0A0);

        context.drawTextWithShadow(this.textRenderer, Text.translatable("screen.safecrystal.selected", selectedIds.size()), leftListX, listTop - 12, 0xFFFFFFFF);
        int allHeaderY = search == null ? (listTop - 12) : (search.getY() - 12);
        context.drawTextWithShadow(this.textRenderer, Text.translatable("screen.safecrystal.all_items"), rightListX, allHeaderY, 0xFFFFFFFF);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        if (this.backgroundRenderedThisFrame) {
            return;
        }
        this.backgroundRenderedThisFrame = true;
        try {
            super.renderBackground(context, mouseX, mouseY, delta);
        } catch (IllegalStateException ignored) {
        }
    }

    private void refreshLists() {
        if (selectedList != null) {
            selectedList.rebuild(search == null ? "" : search.getText());
        }
        if (allItemsList != null) {
            allItemsList.applyFilter(search == null ? "" : search.getText());
        }
    }

    private Text getEnabledButtonText() {
        return Text.translatable(working.enabled ? "screen.safecrystal.enabled" : "screen.safecrystal.disabled");
    }

    private SafeCrystalConfig copyConfig(SafeCrystalConfig src) {
        SafeCrystalConfig c = new SafeCrystalConfig();
        c.enabled = src.enabled;
        c.radius = src.radius;
        c.valuableItemIds = new ArrayList<>(src.valuableItemIds);
        c.rebuildCache();
        return c;
    }

    private class RadiusSlider extends SliderWidget {
        private int radius;

        public RadiusSlider(int x, int y, int width, int height, int radius) {
            super(x, y, width, height, Text.empty(), 0.0);
            setRadius(radius);
        }

        public void setRadius(int radius) {
            this.radius = Math.max(0, Math.min(64, radius));
            this.value = this.radius / 64.0;
            updateMessage();
        }

        public int getRadius() {
            return radius;
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.translatable("screen.safecrystal.radius", radius));
        }

        @Override
        protected void applyValue() {
            this.radius = (int) Math.round(this.value * 64.0);
            updateMessage();
        }
    }

    private class AllItemsListWidget extends ElementListWidget<AllItemEntry> {
        private final List<Item> allItems;
        private final Set<String> selectedUiIds = new LinkedHashSet<>();
        private int lastSelectedIndex = -1;
        private List<String> visibleIds = List.of();

        public AllItemsListWidget(MinecraftClient client, int width, int height, int top, int itemHeight) {
            super(client, width, height, top, itemHeight);

            List<Item> items = new ArrayList<>();
            for (Item item : Registries.ITEM) {
                Identifier id = Registries.ITEM.getId(item);
                if (id != null && id.getNamespace().equals("minecraft")) {
                    items.add(item);
                }
            }
            items.sort(Comparator.comparing(i -> i.getName().getString().toLowerCase(Locale.ROOT)));
            this.allItems = items;
        }

        public void applyFilter(String query) {
            String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            this.clearEntries();

            List<String> visible = new ArrayList<>();

            List<Item> filtered = new ArrayList<>();
            for (Item item : allItems) {
                Identifier id = Registries.ITEM.getId(item);
                if (id == null) {
                    continue;
                }

                if (selectedIds.contains(id.toString())) {
                    continue;
                }

                String name = item.getName().getString().toLowerCase(Locale.ROOT);
                String idStr = id.toString();

                if (!q.isEmpty() && !name.contains(q) && !idStr.contains(q)) {
                    continue;
                }

                filtered.add(item);
            }

            filtered.sort(Comparator.comparing(i -> i.getName().getString().toLowerCase(Locale.ROOT)));

            for (Item item : filtered) {
                Identifier id = Registries.ITEM.getId(item);
                if (id != null) {
                    visible.add(id.toString());
                }
                addEntry(new AllItemEntry(item));
            }

            this.visibleIds = visible;
            this.selectedUiIds.retainAll(this.visibleIds);
            if (lastSelectedIndex >= this.visibleIds.size()) {
                lastSelectedIndex = -1;
            }
        }

        public List<String> getSelectedIds() {
            return new ArrayList<>(selectedUiIds);
        }

        public void clearSelection() {
            selectedUiIds.clear();
            lastSelectedIndex = -1;
        }

        public List<String> getVisibleIds() {
            return visibleIds;
        }

        private void handleClick(String id, int index) {
            if (id == null) {
                return;
            }
            if (isShiftDown() && lastSelectedIndex >= 0) {
                int a = Math.min(lastSelectedIndex, index);
                int b = Math.max(lastSelectedIndex, index);
                selectedUiIds.clear();
                for (int i = a; i <= b && i < visibleIds.size(); i++) {
                    selectedUiIds.add(visibleIds.get(i));
                }
                return;
            }

            if (isControlDown()) {
                if (selectedUiIds.contains(id)) {
                    selectedUiIds.remove(id);
                } else {
                    selectedUiIds.add(id);
                }
                lastSelectedIndex = index;
                return;
            }

            selectedUiIds.clear();
            selectedUiIds.add(id);
            lastSelectedIndex = index;
        }

        @Override
        public int getRowWidth() {
            return rightListWidth;
        }

        @Override
        protected int getScrollbarX() {
            return rightListX + rightListWidth - 6;
        }
    }

    private class AllItemEntry extends ElementListWidget.Entry<AllItemEntry> {
        private final Item item;
        private final Identifier id;

        public AllItemEntry(Item item) {
            this.item = item;
            this.id = Registries.ITEM.getId(item);
        }

        @Override
        public List<? extends net.minecraft.client.gui.Element> children() {
            return List.of();
        }

        @Override
        public List<? extends net.minecraft.client.gui.Selectable> selectableChildren() {
            return List.of();
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            if (click.button() != 0) {
                return false;
            }
            if (id == null || allItemsList == null) {
                return false;
            }
            String idStr = id.toString();
            int idx = allItemsList.children().indexOf(this);
            allItemsList.handleClick(idStr, idx);
            return true;
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, boolean hovered, float tickDelta) {
            int entryHeight = this.getHeight();
            int y = this.getY();
            boolean selected = id != null && allItemsList != null && allItemsList.selectedUiIds.contains(id.toString());
            int color = selected ? 0xFF55FF55 : 0xFFFFFFFF;

            int rowLeft = allItemsList.getRowLeft();
            int rowRight = rowLeft + allItemsList.getRowWidth();

            int y1 = y;
            int y2 = y + entryHeight + 3;

            if (hovered) {
                context.fill(rowLeft, y1, rowRight, y2, 0x22000000);
            }
            if (selected) {
                context.fill(rowLeft, y1, rowRight, y2, 0x1A55FF55);
            }

            MinecraftClient client = MinecraftClient.getInstance();
            boolean canTryIcon = client.world != null || (id != null && !noWorldIconBlacklist.contains(id));
            if (canTryIcon) {
                try {
                    context.drawItem(item.getDefaultStack(), rowLeft + 2, y + 2);
                } catch (Throwable ignored) {
                    if (client.world == null) {
                        if (id != null) {
                            noWorldIconBlacklist.add(id);
                        }
                    }
                }
            }
            context.drawTextWithShadow(textRenderer, item.getName(), rowLeft + 26, y + 6, color);

            if (id != null) {
                context.drawTextWithShadow(textRenderer, Text.literal(id.toString()), rowLeft + 26, y + 16, 0xFF808080);
            }
        }
    }
}
