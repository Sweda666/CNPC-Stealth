package cn.cnpcstealth.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Gui;
import noppes.npcs.client.gui.util.GuiNpcLabel;
import noppes.npcs.client.gui.util.SubGuiInterface;
import org.lwjgl.input.Mouse;

/** Shared continuous grid. Only complete visible rows are registered with CNPC. */
abstract class CompactPage extends SubGuiInterface {
    private final List<Entry> entries = new ArrayList<>();
    private final Map<Integer, Integer> offsets = new HashMap<>();
    private EditorGridLayout layout;
    private int contentTop, contentBottom, contentWidth, minimumWidth;
    private boolean dragging;

    protected interface Cell { void draw(int x, int y, int width); }
    protected int scrollKey() { return 0; }

    protected void beginGrid(int top, int bottom, int minimumColumnWidth) {
        entries.clear();
        contentTop = top; contentBottom = bottom;
        contentWidth = xSize - 32; minimumWidth = minimumColumnWidth;
    }

    protected void section(String title) { entries.add(new Entry(title, null)); }
    protected void cell(Cell cell) { entries.add(new Entry(null, cell)); }

    protected void finishGrid() {
        layout = new EditorGridLayout(contentWidth, contentBottom - contentTop, minimumWidth);
        for (int i = 0; i < entries.size(); i++) layout.add(i, entries.get(i).title != null, contentWidth);
        int offset = layout.clamp(offsets.getOrDefault(scrollKey(), 0));
        offsets.put(scrollKey(), offset);
        for (EditorGridLayout.Slot slot : layout.slots) {
            if (slot.row < offset || slot.row >= offset + layout.visibleRows) continue;
            Entry entry = entries.get(slot.index);
            int y = contentTop + (slot.row - offset) * EditorGridLayout.ROW_HEIGHT;
            if (entry.title != null) addLabel(new GuiNpcLabel(9000 + slot.index, entry.title,
                guiLeft + 12, guiTop + y + 4));
            else entry.cell.draw(12 + slot.x, y, slot.width);
        }
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (!hasSubGui() && layout != null) {
            if (dragging) {
                if (Mouse.isButtonDown(0)) dragTo(mouseY);
                else dragging = false;
            }
            int wheel = Mouse.getDWheel();
            if (acceptScroll() && insideContent(mouseX, mouseY)) {
                if (wheel != 0) scrollTo(offset() + (wheel > 0 ? -2 : 2));
            }
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (!hasSubGui() && layout != null && layout.maximumScroll() > 0) {
            int left = guiLeft + xSize - 13, top = guiTop + contentTop;
            int height = layout.visibleRows * EditorGridLayout.ROW_HEIGHT;
            int thumb = thumbHeight(height);
            int y = top + (height - thumb) * offset() / layout.maximumScroll();
            Gui.drawRect(left, top, left + 4, top + height, 0x55444444);
            Gui.drawRect(left, y, left + 4, y + thumb, 0xFF737373);
        }
    }

    protected boolean acceptScroll() { return true; }

    @Override public void mouseClicked(int mouseX, int mouseY, int button) {
        if (!hasSubGui() && acceptScroll() && button == 0 && layout != null
            && layout.maximumScroll() > 0 && mouseX >= guiLeft + xSize - 16
            && mouseX < guiLeft + xSize - 6 && insideContent(mouseX, mouseY)) {
            dragging = true; dragTo(mouseY); return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean insideContent(int x, int y) {
        return x >= guiLeft + 8 && x < guiLeft + xSize - 6
            && y >= guiTop + contentTop && y < guiTop + contentBottom;
    }
    private int offset() { return offsets.getOrDefault(scrollKey(), 0); }
    private int thumbHeight(int height) { return Math.max(12, height * layout.visibleRows / layout.rows()); }
    private void dragTo(int mouseY) {
        int height = layout.visibleRows * EditorGridLayout.ROW_HEIGHT, thumb = thumbHeight(height);
        scrollTo((int) Math.round((mouseY - guiTop - contentTop - thumb / 2.0)
            * layout.maximumScroll() / Math.max(1, height - thumb)));
    }
    private void scrollTo(int value) {
        value = layout.clamp(value);
        if (value != offset()) { offsets.put(scrollKey(), value); initGui(); }
    }

    private static final class Entry {
        final String title;
        final Cell cell;
        Entry(String title, Cell cell) { this.title = title; this.cell = cell; }
    }
}
