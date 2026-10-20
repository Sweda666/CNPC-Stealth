package cn.cnpcstealth.client;

import java.util.ArrayList;
import java.util.List;

/** Row-aligned layout keeps virtualized controls inside the content viewport. */
final class EditorGridLayout {
    // Vanilla buttons sample a 20-pixel texture; shorter heights crop its bottom border.
    static final int GAP = 8, ROW_HEIGHT = 22, CONTROL_HEIGHT = 20;
    final int columns, columnWidth, visibleRows;
    final List<Slot> slots = new ArrayList<>();
    private int row, column;

    EditorGridLayout(int width, int height, int minimumWidth) {
        columns = Math.max(1, (width + GAP) / (minimumWidth + GAP));
        columnWidth = Math.max(1, (width - GAP * (columns - 1)) / columns);
        visibleRows = Math.max(1, height / ROW_HEIGHT);
    }

    void add(int index, boolean heading, int width) {
        if (heading && column != 0) { row++; column = 0; }
        slots.add(new Slot(index, row, heading ? 0 : column * (columnWidth + GAP),
            heading ? width : columnWidth));
        if (heading || ++column == columns) { row++; column = 0; }
    }

    int rows() { return row + (column == 0 ? 0 : 1); }
    int maximumScroll() { return Math.max(0, rows() - visibleRows); }
    int clamp(int offset) { return Math.max(0, Math.min(offset, maximumScroll())); }

    static final class Slot {
        final int index, row, x, width;
        Slot(int index, int row, int x, int width) {
            this.index = index; this.row = row; this.x = x; this.width = width;
        }
    }
}
