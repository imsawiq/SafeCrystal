package org.sawiq.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.sawiq.SafeCrystalConfig;
import org.sawiq.SafeCrystalConfigManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SafeCrystalValuablesScreen extends Screen {
    private final Screen parent;

    private int padding;
    private int listTop;
    private int listHeight;

    private TextFieldWidget search;
    private ItemListWidget itemList;

    private ButtonWidget doneButton;
    private ButtonWidget cancelButton;

    private Set<String> selectedIds;

    public SafeCrystalValuablesScreen(Screen parent) {
        super(Text.translatable("screen.safecrystal.valuables.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        SafeCrystalConfig config = SafeCrystalConfigManager.get();
        this.selectedIds = new HashSet<>(config.valuableItemIds);

        this.padding = 12;
        int top = 28;
        int bottomButtonsY = this.height - 32;
        this.listTop = top + 28;
        this.listHeight = Math.max(24, bottomButtonsY - this.listTop - 12);

        this.search = new TextFieldWidget(this.textRenderer, padding, top, 318, 20, Text.translatable("screen.safecrystal.search"));
        this.search.setChangedListener(s -> {
            if (itemList != null) {
                itemList.applyFilter(s);
            }
        });
        this.addDrawableChild(search);

        this.itemList = new ItemListWidget(this.client, 318, this.listHeight, this.listTop, 24);
        this.itemList.setX(padding);
        this.itemList.applyFilter(this.search.getText());
        this.addDrawableChild(itemList);

        this.doneButton = ButtonWidget.builder(Text.translatable("screen.safecrystal.done"), b -> {
            SafeCrystalConfigManager.get().valuableItemIds = new ArrayList<>(selectedIds);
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

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        int panelX1 = padding - 2;
        int panelY1 = listTop - 2;
        int panelX2 = padding + 318 + 2;
        int panelY2 = listTop + listHeight + 2;
        context.fill(panelX1, panelY1, panelX2, panelY2, 0x66000000);

        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xFFFFFFFF);
    }

    private class ItemListWidget extends ElementListWidget<ItemEntry> {
        private final List<Item> allItems;

        public ItemListWidget(MinecraftClient client, int width, int height, int top, int itemHeight) {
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

            List<Item> filtered = new ArrayList<>();
            for (Item item : allItems) {
                Identifier id = Registries.ITEM.getId(item);
                if (id == null) {
                    continue;
                }

                String name = item.getName().getString().toLowerCase(Locale.ROOT);
                String idStr = id.toString();

                if (!q.isEmpty() && !name.contains(q) && !idStr.contains(q)) {
                    continue;
                }

                filtered.add(item);
            }

            filtered.sort(Comparator
                    .comparingInt((Item i) -> isSelected(i) ? 0 : 1)
                    .thenComparing(i -> i.getName().getString().toLowerCase(Locale.ROOT)));

            for (Item item : filtered) {
                addEntry(new ItemEntry(item));
            }
        }

        private boolean isSelected(Item item) {
            Identifier id = Registries.ITEM.getId(item);
            if (id == null) {
                return false;
            }
            return selectedIds.contains(id.toString());
        }

        @Override
        public int getRowWidth() {
            return 318;
        }

        @Override
        protected int getScrollbarX() {
            return padding + 318 - 6;
        }
    }

    private class ItemEntry extends ElementListWidget.Entry<ItemEntry> {
        private final Item item;
        private final Identifier id;

        public ItemEntry(Item item) {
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
            if (id == null) {
                return false;
            }
            String idStr = id.toString();
            if (selectedIds.contains(idStr)) {
                selectedIds.remove(idStr);
            } else {
                selectedIds.add(idStr);
            }
            if (itemList != null) {
                itemList.applyFilter(search.getText());
            }
            return true;
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, boolean hovered, float tickDelta) {
            int x = this.getX();
            int y = this.getY();
            int entryWidth = this.getWidth();
            int entryHeight = this.getHeight();

            boolean selected = id != null && selectedIds.contains(id.toString());
            int color = selected ? 0xFF55FF55 : 0xFFFFFFFF;

            if (hovered) {
                context.fill(x, y, x + entryWidth, y + entryHeight, 0x22000000);
            }
            if (selected) {
                context.fill(x, y, x + entryWidth, y + entryHeight, 0x1A55FF55);
            }

            context.drawItem(item.getDefaultStack(), x + 2, y + 2);
            context.drawTextWithShadow(textRenderer, item.getName(), x + 26, y + 6, color);

            if (id != null) {
                context.drawTextWithShadow(textRenderer, Text.literal(id.toString()), x + 26, y + 16, 0xFF808080);
            }
        }
    }
}
