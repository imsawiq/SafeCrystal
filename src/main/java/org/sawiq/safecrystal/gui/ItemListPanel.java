package org.sawiq.safecrystal.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.sawiq.safecrystal.compat.Canvas;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * A scrollable item list with explorer-style selection: click selects, Ctrl+click toggles,
 * Shift+click selects a range, double click hands the item to {@code onActivate}.
 */
final class ItemListPanel {
    /** {@code icon} is null when stacks cannot be created yet (no world loaded). */
    record Entry(String id, ItemStack icon, Component name) {
    }

    private static final int ROW_HEIGHT = 22;
    private static final long DOUBLE_CLICK_MS = 300;
    private static final int BACKGROUND = 0x80000000;
    private static final int HOVER = 0x20FFFFFF;
    private static final int SELECTED = 0x4055FF55;

    private final Consumer<Entry> onActivate;
    private final Set<String> selectedIds = new LinkedHashSet<>();
    private List<Entry> entries = List.of();
    private int x;
    private int y;
    private int width;
    private int height;
    private int scroll;
    private int anchorIndex = -1;
    private int lastClickIndex = -1;
    private long lastClickMillis;

    ItemListPanel(Consumer<Entry> onActivate) {
        this.onActivate = onActivate;
    }

    void setBounds(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        scroll = Math.min(scroll, maxScroll());
    }

    void setEntries(List<Entry> entries) {
        this.entries = List.copyOf(entries);
        selectedIds.retainAll(entries.stream().map(Entry::id).toList());
        anchorIndex = -1;
        scroll = Math.min(scroll, maxScroll());
    }

    List<Entry> entries() {
        return entries;
    }

    List<String> selectedIds() {
        return new ArrayList<>(selectedIds);
    }

    void clearSelection() {
        selectedIds.clear();
        anchorIndex = -1;
    }

    void render(Canvas canvas, int mouseX, int mouseY) {
        canvas.fill(x, y, x + width, y + height, BACKGROUND);
        // Keep long ids clear of the scrollbar.
        canvas.enableScissor(x, y, x + width - 5, y + height);
        int hovered = indexAt(mouseX, mouseY);
        int first = scroll / ROW_HEIGHT;
        int last = Math.min(entries.size() - 1, (scroll + height) / ROW_HEIGHT);
        for (int index = first; index <= last; index++) {
            Entry entry = entries.get(index);
            int rowY = y + index * ROW_HEIGHT - scroll;
            if (selectedIds.contains(entry.id())) {
                canvas.fill(x, rowY, x + width, rowY + ROW_HEIGHT, SELECTED);
            } else if (index == hovered) {
                canvas.fill(x, rowY, x + width, rowY + ROW_HEIGHT, HOVER);
            }
            if (entry.icon() != null) {
                canvas.item(entry.icon(), x + 3, rowY + 3);
            }
            canvas.text(entry.name(), x + 24, rowY + 3, 0xFFFFFFFF, true);
            canvas.text(Component.literal(entry.id()), x + 24, rowY + 12, 0xFF808080, false);
        }
        canvas.disableScissor();

        if (maxScroll() > 0) {
            int thumbHeight = Math.max(12, height * height / (entries.size() * ROW_HEIGHT));
            int thumbY = y + (height - thumbHeight) * scroll / maxScroll();
            canvas.fill(x + width - 3, y, x + width, y + height, 0x40FFFFFF);
            canvas.fill(x + width - 3, thumbY, x + width, thumbY + thumbHeight, 0xFFC0C0C0);
        }
    }

    boolean contains(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    boolean click(double mouseX, double mouseY, boolean shift, boolean control) {
        if (!contains(mouseX, mouseY)) {
            return false;
        }
        int index = indexAt(mouseX, mouseY);
        if (index < 0) {
            return true;
        }
        long now = System.currentTimeMillis();
        boolean doubleClick = index == lastClickIndex && now - lastClickMillis < DOUBLE_CLICK_MS;
        lastClickIndex = index;
        lastClickMillis = now;
        if (doubleClick) {
            onActivate.accept(entries.get(index));
            return true;
        }

        String id = entries.get(index).id();
        if (shift && anchorIndex >= 0) {
            selectedIds.clear();
            for (int i = Math.min(anchorIndex, index); i <= Math.max(anchorIndex, index); i++) {
                selectedIds.add(entries.get(i).id());
            }
            return true;
        }
        if (control) {
            if (!selectedIds.remove(id)) {
                selectedIds.add(id);
            }
        } else {
            selectedIds.clear();
            selectedIds.add(id);
        }
        anchorIndex = index;
        return true;
    }

    boolean scroll(double mouseX, double mouseY, double amount) {
        if (!contains(mouseX, mouseY)) {
            return false;
        }
        scroll = Math.clamp(scroll - (int) (amount * ROW_HEIGHT * 2), 0, maxScroll());
        return true;
    }

    private int indexAt(double mouseX, double mouseY) {
        if (!contains(mouseX, mouseY)) {
            return -1;
        }
        int index = (int) ((mouseY - y + scroll) / ROW_HEIGHT);
        return index < entries.size() ? index : -1;
    }

    private int maxScroll() {
        return Math.max(0, entries.size() * ROW_HEIGHT - height);
    }
}
