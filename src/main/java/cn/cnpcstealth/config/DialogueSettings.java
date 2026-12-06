package cn.cnpcstealth.config;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/** Eight text/sound pairs per action, like the native CNPC line editor. */
public final class DialogueSettings {
    public static final int SLOTS = 8, MAX_TEXT = 256, MAX_SOUND = 128;

    public enum Action {
        ZERO_ENTER, ZERO_EXIT, ONE_ENTER, ONE_EXIT, TWO_ENTER, TWO_EXIT,
        CORPSE_FOUND, VIGILANCE_END, NOISE_HEARD, HEARING_ZERO_ENTER, HEARING_ZERO_EXIT,
        HEARING_ONE_ENTER, HEARING_ONE_EXIT, HEARING_START, HEARING_ARRIVE, HEARING_END,
        CALL_COMPANIONS, CALLED_BY_COMPANION, SEARCH_ARRIVE, SEARCH_END, HEARING_SOURCE_CHANGED;
        public String id() { return name().toLowerCase(Locale.ROOT); }
        public static Action of(String id) { return valueOf(id.toUpperCase(Locale.ROOT)); }
    }

    public static final class Entry {
        public final String text, sound;
        public Entry(String text, String sound) {
            this.text = limit(text, MAX_TEXT);
            this.sound = limit(sound, MAX_SOUND);
        }
        public boolean empty() { return text.isEmpty() && sound.isEmpty(); }
    }

    private static final Entry EMPTY = new Entry("", "");
    private static final Entry[] EMPTY_ROW = new Entry[SLOTS];
    static { Arrays.fill(EMPTY_ROW, EMPTY); }
    private static final DialogueSettings DEFAULTS = new DialogueSettings(new EnumMap<>(Action.class));
    private final EnumMap<Action, Entry[]> lines;

    private DialogueSettings(EnumMap<Action, Entry[]> lines) { this.lines = lines; }

    public static DialogueSettings defaults() { return DEFAULTS; }

    public DialogueSettings(CompoundTag tag) {
        lines = new EnumMap<>(Action.class);
        for (Action action : Action.values()) {
            if (!tag.contains(action.id(), 9)) continue;
            ListTag list = tag.getList(action.id(), 10);
            Entry[] entries = EMPTY_ROW.clone();
            boolean any = false;
            for (int i = 0; i < Math.min(SLOTS, list.size()); i++) {
                CompoundTag item = list.getCompound(i);
                Entry entry = new Entry(item.getString("Text"), item.getString("Sound"));
                if (!entry.empty()) {
                    entries[i] = entry;
                    any = true;
                }
            }
            if (any) lines.put(action, entries);
        }
    }

    public static DialogueSettings migrate(String[] text, String[] sound) {
        DialogueSettings result = defaults();
        for (int i = 0; i < 5; i++) {
            String t = text != null && i < text.length && text[i] != null ? text[i] : "";
            String s = sound != null && i < sound.length && sound[i] != null ? sound[i] : "";
            if (!t.isEmpty() || !s.isEmpty()) result = result.with(Action.values()[i], 0, t, s);
        }
        return result;
    }

    private static String limit(String value, int max) {
        return value == null ? "" : value.substring(0, Math.min(value.length(), max));
    }

    private Entry[] row(Action action) { return lines.getOrDefault(action, EMPTY_ROW); }

    public Entry get(Action action, int slot) {
        if (slot < 0 || slot >= SLOTS) throw new IllegalArgumentException("Dialogue slot must be 0..7");
        return row(action)[slot];
    }

    public DialogueSettings with(Action action, int slot, String text, String sound) {
        get(action, slot);
        EnumMap<Action, Entry[]> copy = new EnumMap<>(lines);
        Entry[] entries = row(action).clone();
        Entry entry = new Entry(text, sound);
        entries[slot] = entry.empty() ? EMPTY : entry;
        boolean any = false;
        for (Entry current : entries) if (!current.empty()) { any = true; break; }
        if (any) copy.put(action, entries); else copy.remove(action);
        return copy.isEmpty() ? defaults() : new DialogueSettings(copy);
    }

    public Entry random(Action action, net.minecraft.util.RandomSource rng) {
        int count = count(action);
        if (count == 0) return null;
        int chosen = rng.nextInt(count);
        for (Entry entry : row(action)) if (!entry.empty() && chosen-- == 0) return entry;
        return null;
    }

    public int count(Action action) {
        int count = 0;
        for (Entry entry : row(action)) if (!entry.empty()) count++;
        return count;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        for (Map.Entry<Action, Entry[]> row : lines.entrySet()) {
            ListTag list = new ListTag();
            for (Entry entry : row.getValue()) {
                CompoundTag item = new CompoundTag();
                if (!entry.empty()) {
                    item.putString("Text", entry.text);
                    item.putString("Sound", entry.sound);
                }
                list.add(item);
            }
            tag.put(row.getKey().id(), list);
        }
        return tag;
    }
}
