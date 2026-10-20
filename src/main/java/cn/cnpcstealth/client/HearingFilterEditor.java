package cn.cnpcstealth.client;

import cn.cnpcstealth.config.HearingFilters;
import cn.cnpcstealth.config.HearingSettings;
import cn.cnpcstealth.config.SoundFilterPreset;
import java.util.*;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import noppes.npcs.shared.client.gui.components.*;
import noppes.npcs.shared.client.gui.listeners.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;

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
    private SoundInstance preview;
    private boolean refreshPending;
    private int transferPending;
    private String hoveredKey = "";
    private long hoverSince;
    private int listTop, listBottom, namespaceWidth, availableX, availableWidth, transferX, rightX, rightWidth;

    HearingFilterEditor(HearingSettings settings, boolean editable) {
        data = settings; this.editable = editable; closeOnEsc = true;
    }
    HearingSettings result() { return data; }

    @Override public void init() {
        capture(); super.init();
        if (catalog == null) catalog = new SoundEventCatalog(minecraft, data.filters.allEvents());
        int inner = imageWidth - 24, columns = 5, presetWidth = (inner - (columns - 1) * 4) / columns;
        for (SoundFilterPreset preset : SoundFilterPreset.values()) {
            int index = preset.ordinal();
            button(100 + index, 12 + index * (presetWidth + 4), 26, presetWidth, "");
            getButton(100 + index).setEnabled(editable);
        }
        int searchY = 64;
        namespaceWidth = Math.max(54, Math.min(116, inner / 6));
        availableX = 12 + namespaceWidth + 4;
        availableWidth = (inner - namespaceWidth - 44) / 2;
        transferX = availableX + availableWidth + 4;
        rightX = transferX + 32 + 4; rightWidth = imageWidth - 12 - rightX;
        label(91, text("mods"), 12, searchY - 12, namespaceWidth);
        label(92, text("available"), availableX, searchY - 12, availableWidth);
        label(93, text("excluded"), rightX, searchY - 12, rightWidth);
        field(1, availableX, searchY, availableWidth, query);
        field(2, rightX, searchY, rightWidth, filteredQuery);
        button(3, 12, searchY, namespaceWidth, "");
        button(4, imageWidth - 62, 4, 50, text("reset"));
        listTop = searchY + 24; listBottom = imageHeight - 60;
        if (mods == null) { mods = new EventScroll(10); choices = new EventScroll(11); exclusions = new EventScroll(12); }
        place(mods, 12, namespaceWidth); place(choices, availableX, availableWidth); place(exclusions, rightX, rightWidth);
        int start = listTop + Math.max(0, (listBottom - listTop - 44) / 2);
        button(5, transferX, start, 32, ">"); button(6, transferX, start + 24, 32, "<");
        button(7, availableX, listBottom + 4, availableWidth, ">>");
        button(8, rightX, listBottom + 4, rightWidth, "<<");
        button(20, 12, imageHeight - 30, 54, text("preview"));
        button(21, 70, imageHeight - 30, 54, text("stop"));
        button(22, imageWidth - 112, imageHeight - 30, 100, I18n.get("cnpcstealth.confirm"));
        refresh();
    }
    private void button(int id, int x, int y, int width, String label) {
        addButton(new GuiButtonNop(this, id, guiLeft + x, guiTop + y, width, 20, fit(label, width - 6)));
    }
    private void field(int id, int x, int y, int width, String value) {
        GuiTextFieldNop field = new GuiTextFieldNop(id, this, guiLeft + x, guiTop + y, width, 20, value);
        field.setMaxLength(256); addTextField(field);
    }
    private void label(int id, String label, int x, int y, int width) {
        addLabel(new GuiLabel(id, fit(label, width), guiLeft + x, guiTop + y));
    }
    private void place(EventScroll scroll, int x, int width) {
        scroll.guiLeft = guiLeft + x; scroll.guiTop = guiTop + listTop;
        scroll.setSize(width, Math.max(18, listBottom - listTop)); addScroll(scroll);
    }
    private void capture() {
        if (getTextField(1) != null) query = getTextField(1).getValue();
        if (getTextField(2) != null) filteredQuery = getTextField(2).getValue();
    }
    private void refresh() {
        Set<String> ignored = new HashSet<>(Arrays.asList(data.filters.allEvents()));
        available = catalog.search(namespace, category, query, ignored, false);
        filtered = catalog.search("", SoundEventCatalog.Category.ALL, filteredQuery, ignored, true);
        namespaces = catalog.namespaces(); namespaces.add(0, "");
        List<String> names = new ArrayList<>();
        for (String ns : namespaces) names.add(ns.isEmpty() ? text("all") : ns);
        mods.setUnsortedList(names); mods.setSelectedIndex(namespaces.indexOf(namespace));
        setRows(choices, available, false); setRows(exclusions, filtered, true);
        getButton(3).setDisplayText(fit(text("category." + category.name().toLowerCase(Locale.ROOT)), getButton(3).getWidth() - 6));
        for (SoundFilterPreset preset : SoundFilterPreset.values()) {
            int state = data.filters.presetState(preset, catalog.ids());
            String marker = state == 2 ? "[+] " : state == 1 ? "[~] " : "[-] ";
            GuiButtonNop button = getButton(100 + preset.ordinal());
            button.setDisplayText(fit(marker + text("preset." + preset.id), button.getWidth() - 6));
        }
        updateActions(); refreshPending = false;
    }
    private void setRows(EventScroll scroll, List<SoundEventCatalog.Entry> entries, boolean full) {
        List<String> rows = new ArrayList<>();
        for (SoundEventCatalog.Entry entry : entries) {
            String name = full || namespace.isEmpty() ? entry.id : entry.path;
            rows.add(fit(name, scroll.getWidth() - 18));
        }
        scroll.setUnsortedList(rows);
        scroll.setSelectedIndex(-1);
        for (int i = 0; i < entries.size(); i++) if (entries.get(i).id.equals(selected)) scroll.setSelectedIndex(i);
    }
    private void updateActions() {
        getButton(5).setEnabled(editable && selected(choices, available) != null);
        getButton(6).setEnabled(editable && selected(exclusions, filtered) != null);
        getButton(7).setEnabled(editable && !available.isEmpty()); getButton(8).setEnabled(editable && !filtered.isEmpty());
        getButton(7).setDisplayText(">> (" + available.size() + ")");
        getButton(8).setDisplayText("<< (" + filtered.size() + ")");
        SoundEventCatalog.Entry entry = catalog.get(selected);
        getButton(20).setEnabled(entry != null && entry.playable);
    }
    private static SoundEventCatalog.Entry selected(EventScroll scroll, List<SoundEventCatalog.Entry> entries) {
        return scroll.getSelectedIndex() >= 0 && scroll.getSelectedIndex() < entries.size() ? entries.get(scroll.getSelectedIndex()) : null;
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
    @Override public void buttonEvent(GuiButtonNop button) {
        capture();
        if (button.id == 22) { stopPreview(); close(); return; }
        if (button.id == 20) {
            SoundEventCatalog.Entry entry = catalog.get(selected); if (entry == null || !entry.playable) return;
            stopPreview(); preview = new SimpleSoundInstance(new ResourceLocation(entry.id),SoundSource.MASTER,.8f,1,net.minecraft.util.RandomSource.create(),false,0,SoundInstance.Attenuation.NONE,0,0,0,true); minecraft.getSoundManager().play(preview); return;
        }
        if (button.id == 21) { stopPreview(); return; }
        if (button.id == 3) {
            SoundEventCatalog.Category[] values = SoundEventCatalog.Category.values();
            category = values[(category.ordinal() + (hasShiftDown() ? values.length - 1 : 1)) % values.length]; refresh(); return;
        }
        if (button.id == 4) {
            query = ""; filteredQuery = ""; namespace = ""; category = SoundEventCatalog.Category.ALL;
            getTextField(1).setValue(""); getTextField(2).setValue(""); refresh(); return;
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
    @Override public void scrollClicked(double x, double y, int button, GuiCustomScrollNop scroll) {
        if (button != 0) return;
        if (scroll == mods) {
            if (mods.getSelectedIndex() >= 0 && mods.getSelectedIndex() < namespaces.size()) { namespace = namespaces.get(mods.getSelectedIndex()); refreshPending = true; }
            return;
        }
        SoundEventCatalog.Entry entry = scroll == choices ? selected(choices, available) : selected(exclusions, filtered);
        if (entry != null) {
            selected = entry.id; if (scroll == choices) exclusions.setSelectedIndex(-1); else choices.setSelectedIndex(-1);
        }
        updateActions();
    }
    @Override public void scrollDoubleClicked(String value, GuiCustomScrollNop scroll) {
        if (scroll == choices) transferPending = 5; else if (scroll == exclusions) transferPending = 6;
    }
    @Override public void tick() {
        super.tick();
        if (transferPending != 0) { int action = transferPending; transferPending = 0; move(action); }
        if (refreshPending) refresh();
    }
    @Override public boolean charTyped(char c,int code){boolean result=super.charTyped(c,code);capture();refresh();return result;}
    @Override public boolean keyPressed(int key,int scan,int modifiers){boolean result=super.keyPressed(key,scan,modifiers);capture();refresh();return result;}
    @Override public void render(GuiGraphics graphics,int x, int y, float partial) {
        super.render(graphics,x, y, partial);
        SoundEventCatalog.Entry entry = catalog.get(selected);
        graphics.drawString(font,fit(status.isEmpty() ? I18n.get("cnpcstealth.hearing.filters") : status, imageWidth - 82),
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
            List<String> wrapped = new ArrayList<>(); for (String line : tip) wrapped.add(line);
            tooltip(graphics,wrapped,x,y);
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
    private static boolean over(GuiButtonNop button, int x, int y) { return x >= button.getX() && y >= button.getY() && x < button.getX() + button.getWidth() && y < button.getY() + button.getHeight(); }
    private static String text(String key) { return I18n.get("cnpcstealth.hearing.filters." + key); }
    private void stopPreview() { if (preview != null) minecraft.getSoundManager().stop(preview); preview = null; }
    @Override public void unFocused(GuiTextFieldNop field) { capture(); }
    @Override public void save() { capture(); stopPreview(); }
    @Override public void close() { stopPreview(); super.close(); }
    private final class EventScroll extends GuiCustomScrollNop {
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
