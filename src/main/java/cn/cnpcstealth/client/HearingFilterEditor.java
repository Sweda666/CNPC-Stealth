package cn.cnpcstealth.client;

import cn.cnpcstealth.config.HearingFilters;
import cn.cnpcstealth.config.HearingSettings;
import cn.cnpcstealth.config.SoundFilterPreset;
import java.util.*;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import noppes.npcs.client.gui.util.*;

/** A local draft; the parent editor commits all NPC settings together. */
final class HearingFilterEditor extends RoundedPage implements ITextfieldListener, ICustomScrollListener {
    private HearingSettings data;
    private final boolean editable;
    private String query = "", filteredQuery = "", namespace = "", selected = "", status = "";
    private SoundEventCatalog.Category category = SoundEventCatalog.Category.ALL;
    private SoundEventCatalog catalog;
    private List<SoundEventCatalog.Entry> available = Collections.emptyList(), filtered = Collections.emptyList();
    private List<String> namespaces;
    private EventScroll mods, choices, exclusions;
    private ISound preview;
    private boolean refreshPending;
    private int transferPending;
    private String hoveredKey = "";
    private long hoverSince;
    private int listTop, listBottom, namespaceWidth, availableX, availableWidth, transferX, rightX, rightWidth;

    HearingFilterEditor(HearingSettings settings, boolean editable) {
        data = settings; this.editable = editable; closeOnEsc = true;
    }
    HearingSettings result() { return data; }

    @Override public void initGui() {
        capture(); super.initGui();
        if (catalog == null) catalog = new SoundEventCatalog(mc, data.filters.allEvents());
        int inner = xSize - 24, columns = 5, presetWidth = (inner - (columns - 1) * 4) / columns;
        for (SoundFilterPreset preset : SoundFilterPreset.values()) {
            int index = preset.ordinal();
            button(100 + index, 12 + index * (presetWidth + 4), 26, presetWidth, "");
            getButton(100 + index).enabled = editable;
        }
        int searchY = 64;
        namespaceWidth = Math.max(54, Math.min(116, inner / 6));
        availableX = 12 + namespaceWidth + 4;
        availableWidth = (inner - namespaceWidth - 44) / 2;
        transferX = availableX + availableWidth + 4;
        rightX = transferX + 32 + 4; rightWidth = xSize - 12 - rightX;
        label(91, text("mods"), 12, searchY - 12, namespaceWidth);
        label(92, text("available"), availableX, searchY - 12, availableWidth);
        label(93, text("excluded"), rightX, searchY - 12, rightWidth);
        field(1, availableX, searchY, availableWidth, query);
        field(2, rightX, searchY, rightWidth, filteredQuery);
        button(3, 12, searchY, namespaceWidth, "");
        button(4, xSize - 62, 4, 50, text("reset"));
        listTop = searchY + 24; listBottom = ySize - 60;
        if (mods == null) { mods = new EventScroll(10); choices = new EventScroll(11); exclusions = new EventScroll(12); }
        place(mods, 12, namespaceWidth); place(choices, availableX, availableWidth); place(exclusions, rightX, rightWidth);
        int start = listTop + Math.max(0, (listBottom - listTop - 44) / 2);
        button(5, transferX, start, 32, ">"); button(6, transferX, start + 24, 32, "<");
        button(7, availableX, listBottom + 4, availableWidth, ">>");
        button(8, rightX, listBottom + 4, rightWidth, "<<");
        button(20, 12, ySize - 30, 54, text("preview"));
        button(21, 70, ySize - 30, 54, text("stop"));
        button(22, xSize - 112, ySize - 30, 100, I18n.format("cnpcstealth.confirm"));
        refresh();
    }
    private void button(int id, int x, int y, int width, String label) {
        addButton(new GuiNpcButton(id, guiLeft + x, guiTop + y, width, 20, fit(label, width - 6)));
    }
    private void field(int id, int x, int y, int width, String value) {
        GuiNpcTextField field = new GuiNpcTextField(id, this, fontRenderer, guiLeft + x, guiTop + y, width, 20, value);
        field.setMaxStringLength(256); addTextField(field);
    }
    private void label(int id, String label, int x, int y, int width) {
        addLabel(new GuiNpcLabel(id, fit(label, width), guiLeft + x, guiTop + y));
    }
    private void place(EventScroll scroll, int x, int width) {
        scroll.guiLeft = guiLeft + x; scroll.guiTop = guiTop + listTop;
        scroll.setSize(width, Math.max(18, listBottom - listTop)); addScroll(scroll);
    }
    private void capture() {
        if (getTextField(1) != null) query = getTextField(1).getText();
        if (getTextField(2) != null) filteredQuery = getTextField(2).getText();
    }
    private void refresh() {
        Set<String> ignored = new HashSet<>(Arrays.asList(data.filters.allEvents()));
        available = catalog.search(namespace, category, query, ignored, false);
        filtered = catalog.search("", SoundEventCatalog.Category.ALL, filteredQuery, ignored, true);
        namespaces = catalog.namespaces(); namespaces.add(0, "");
        List<String> names = new ArrayList<>();
        for (String ns : namespaces) names.add(ns.isEmpty() ? text("all") : ns);
        mods.setUnsortedList(names); mods.selected = namespaces.indexOf(namespace);
        setRows(choices, available, false); setRows(exclusions, filtered, true);
        getButton(3).displayString = fit(text("category." + category.name().toLowerCase(Locale.ROOT)), getButton(3).width - 6);
        for (SoundFilterPreset preset : SoundFilterPreset.values()) {
            int state = data.filters.presetState(preset, catalog.ids());
            String marker = state == 2 ? "[+] " : state == 1 ? "[~] " : "[-] ";
            GuiNpcButton button = getButton(100 + preset.ordinal());
            button.displayString = fit(marker + text("preset." + preset.id), button.width - 6);
        }
        updateActions(); refreshPending = false;
    }
    private void setRows(EventScroll scroll, List<SoundEventCatalog.Entry> entries, boolean full) {
        List<String> rows = new ArrayList<>();
        for (SoundEventCatalog.Entry entry : entries) {
            String name = full || namespace.isEmpty() ? entry.id : entry.path;
            rows.add(fit(name, scroll.getXSize() - 18));
        }
        scroll.setUnsortedList(rows);
        scroll.selected = -1;
        for (int i = 0; i < entries.size(); i++) if (entries.get(i).id.equals(selected)) scroll.selected = i;
    }
    private void updateActions() {
        getButton(5).enabled = editable && selected(choices, available) != null;
        getButton(6).enabled = editable && selected(exclusions, filtered) != null;
        getButton(7).enabled = editable && !available.isEmpty(); getButton(8).enabled = editable && !filtered.isEmpty();
        getButton(7).displayString = ">> (" + available.size() + ")";
        getButton(8).displayString = "<< (" + filtered.size() + ")";
        SoundEventCatalog.Entry entry = catalog.get(selected);
        getButton(20).enabled = entry != null && entry.playable;
    }
    private static SoundEventCatalog.Entry selected(EventScroll scroll, List<SoundEventCatalog.Entry> entries) {
        return scroll.selected >= 0 && scroll.selected < entries.size() ? entries.get(scroll.selected) : null;
    }
    private void move(int action) {
        if (!editable) return;
        Collection<String> ids = new ArrayList<>();
        if (action == 5 || action == 6) {
            SoundEventCatalog.Entry entry = action == 5 ? selected(choices, available) : selected(exclusions, filtered);
            if (entry == null) return; ids.add(entry.id);
        } else for (SoundEventCatalog.Entry entry : action == 7 ? available : filtered) ids.add(entry.id);
        try {
            if (action == 5 || action == 7) {
                Set<String> manual = new LinkedHashSet<>(Arrays.asList(data.filters.events())); manual.addAll(ids);
                data = data.withIgnoredSoundEvents(manual.toArray(new String[0]));
            } else data = data.withFilters(data.filters.without(ids));
            status = "";
        } catch (IllegalArgumentException e) { status = text("limit") + " " + HearingFilters.MAX_EVENTS; }
        refresh();
    }
    @Override protected void actionPerformed(GuiButton button) {
        capture();
        if (button.id == 22) { stopPreview(); close(); return; }
        if (button.id == 20) {
            SoundEventCatalog.Entry entry = catalog.get(selected); if (entry == null || !entry.playable) return;
            stopPreview(); preview = new PositionedSoundRecord(new ResourceLocation(entry.id), SoundCategory.MASTER, .8f, 1,
                false, 0, ISound.AttenuationType.NONE, 0, 0, 0); mc.getSoundHandler().playSound(preview); return;
        }
        if (button.id == 21) { stopPreview(); return; }
        if (button.id == 3) {
            SoundEventCatalog.Category[] values = SoundEventCatalog.Category.values();
            category = values[(category.ordinal() + (isShiftKeyDown() ? values.length - 1 : 1)) % values.length]; refresh(); return;
        }
        if (button.id == 4) {
            query = ""; filteredQuery = ""; namespace = ""; category = SoundEventCatalog.Category.ALL;
            getTextField(1).setText(""); getTextField(2).setText(""); refresh(); return;
        }
        if (button.id >= 5 && button.id <= 8) { move(button.id); return; }
        if (editable && button.id >= 100 && button.id < 100 + SoundFilterPreset.values().length) {
            SoundFilterPreset preset = SoundFilterPreset.values()[button.id - 100];
            try {
                data = data.withFilters(data.filters.withPreset(preset, data.filters.presetState(preset, catalog.ids()) != 2, catalog.ids()));
                status = "";
            } catch (IllegalArgumentException e) { status = text("limit") + " " + HearingFilters.MAX_EVENTS; }
            refresh();
        }
    }
    @Override public void scrollClicked(int x, int y, int button, GuiCustomScroll scroll) {
        if (button != 0) return;
        if (scroll == mods) {
            if (mods.selected >= 0 && mods.selected < namespaces.size()) { namespace = namespaces.get(mods.selected); refreshPending = true; }
            return;
        }
        SoundEventCatalog.Entry entry = scroll == choices ? selected(choices, available) : selected(exclusions, filtered);
        if (entry != null) {
            selected = entry.id; if (scroll == choices) exclusions.selected = -1; else choices.selected = -1;
        }
        updateActions();
    }
    @Override public void scrollDoubleClicked(String value, GuiCustomScroll scroll) {
        if (scroll == choices) transferPending = 5; else if (scroll == exclusions) transferPending = 6;
    }
    @Override public void updateScreen() {
        super.updateScreen();
        if (transferPending != 0) { int action = transferPending; transferPending = 0; move(action); }
        if (refreshPending) refresh();
    }
    @Override public void keyTyped(char c, int code) {
        super.keyTyped(c, code);
        String old = query, oldRight = filteredQuery; capture();
        if (!old.equals(query) || !oldRight.equals(filteredQuery)) refresh();
    }
    @Override public void drawScreen(int x, int y, float partial) {
        super.drawScreen(x, y, partial);
        SoundEventCatalog.Entry entry = catalog.get(selected);
        fontRenderer.drawString(fit(status.isEmpty() ? I18n.format("cnpcstealth.hearing.filters") : status, xSize - 82),
            guiLeft + 12, guiTop + 10, status.isEmpty() ? 0x303030 : 0xB02020);
        List<String> tip = null;
        for (SoundFilterPreset preset : SoundFilterPreset.values()) if (over(getButton(100 + preset.ordinal()), x, y)) {
            int state = data.filters.presetState(preset, catalog.ids());
            tip = Arrays.asList(text("preset." + preset.id), text("state." + state), text("presetHint"));
        }
        if (over(getButton(7), x, y)) tip = Collections.singletonList(text("addResults") + " (" + available.size() + ")");
        if (over(getButton(8), x, y)) tip = Collections.singletonList(text("removeResults") + " (" + filtered.size() + ")");
        if (over(getButton(3), x, y)) tip = Arrays.asList(text("category." + category.name().toLowerCase(Locale.ROOT)), text("categoryHint"));
        if (over(getButton(20), x, y) && entry != null) tip = details(entry);
        if (y >= guiTop + 64 && y < guiTop + 84 && (x >= guiLeft + availableX && x < guiLeft + availableX + availableWidth
            || x >= guiLeft + rightX && x < guiLeft + rightX + rightWidth)) tip = Collections.singletonList(text("searchHint"));
        SoundEventCatalog.Entry hover = choices.hovered(available, x, y);
        if (hover == null) hover = exclusions.hovered(filtered, x, y);
        if (hover != null) tip = details(hover);
        if (mods.isMouseOver(x, y) && mods.hoverIndex(x, y) >= 0) {
            int index = mods.hoverIndex(x, y);
            if (index < namespaces.size()) tip = Collections.singletonList(namespaces.get(index).isEmpty() ? text("all") : namespaces.get(index));
        }
        String key = tip == null ? "" : tip.toString(); long now = System.currentTimeMillis();
        if (!key.equals(hoveredKey)) { hoveredKey = key; hoverSince = now; }
        if (tip != null && now - hoverSince >= 450) {
            List<String> wrapped = new ArrayList<>(); for (String line : tip) wrapped.addAll(fontRenderer.listFormattedStringToWidth(line, Math.min(300, width - 24)));
            drawHoveringText(wrapped, x, y);
        }
    }
    private List<String> details(SoundEventCatalog.Entry entry) {
        List<String> lines = new ArrayList<>(); lines.add(entry.id);
        if (!entry.name.isEmpty()) lines.add(entry.name);
        lines.add(entry.mod + " / " + text("category." + entry.category.name().toLowerCase(Locale.ROOT)));
        if (!entry.playable) lines.add(text("noPreview"));
        if (data.filters.manual(entry.id)) lines.add(text("manual"));
        for (String owner : data.filters.owners(entry.id)) lines.add(text("preset." + owner));
        return lines;
    }
    private static boolean over(GuiButton button, int x, int y) { return x >= button.x && y >= button.y && x < button.x + button.width && y < button.y + button.height; }
    private static String text(String key) { return I18n.format("cnpcstealth.hearing.filters." + key); }
    private void stopPreview() { if (preview != null) mc.getSoundHandler().stopSound(preview); preview = null; }
    @Override public void unFocused(GuiNpcTextField field) { capture(); }
    @Override public void save() { capture(); stopPreview(); }
    @Override public void close() { stopPreview(); super.close(); }
    private final class EventScroll extends GuiCustomScroll {
        EventScroll(int id) { super(HearingFilterEditor.this, id); }
        int hoverIndex(int x, int y) {
            if (!isMouseOver(x, y)) return -1;
            for (int i = 0; i < getList().size(); i++) if (mouseInOption(x - guiLeft, y - guiTop, i)) return i;
            return -1;
        }
        SoundEventCatalog.Entry hovered(List<SoundEventCatalog.Entry> entries, int x, int y) {
            int i = hoverIndex(x, y); return i >= 0 && i < entries.size() ? entries.get(i) : null;
        }
    }
}
