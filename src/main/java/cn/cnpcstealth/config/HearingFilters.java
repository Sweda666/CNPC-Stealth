package cn.cnpcstealth.config;

import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

/** Immutable manual exclusions and separately owned preset contributions. */
public final class HearingFilters {
    public static final String KEY = "IgnoredSoundEvents", PRESETS = "SoundFilterPresets", VERSION = "SoundFilterVersion";
    public static final int MAX_EVENTS = 4096, MAX_ID_LENGTH = 128;
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private final Set<String> manual;
    private final Map<String, Set<String>> presets;
    private final Set<String> effective;

    private HearingFilters(Set<String> manual, Map<String, Set<String>> presets) {
        this.manual = new LinkedHashSet<>(manual); this.presets = new LinkedHashMap<>();
        effective = new LinkedHashSet<>(manual);
        int count = manual.size();
        for (Map.Entry<String, Set<String>> entry : presets.entrySet()) {
            Set<String> copy = new LinkedHashSet<>(entry.getValue());
            this.presets.put(entry.getKey(), copy); effective.addAll(copy); count += copy.size();
        }
        if (count > MAX_EVENTS) throw new IllegalArgumentException("At most " + MAX_EVENTS + " sound filter entries are allowed");
    }
    public static HearingFilters fromTag(NBTTagCompound tag) {
        Set<String> manual = read(tag.getTagList(KEY, 8), MAX_EVENTS);
        Map<String, Set<String>> presets = new LinkedHashMap<>();
        if (tag.getInteger(VERSION) >= 2) {
            NBTTagCompound groups = tag.getCompoundTag(PRESETS); int remaining = MAX_EVENTS - manual.size();
            for (SoundFilterPreset preset : SoundFilterPreset.values()) {
                Set<String> events = read(groups.getTagList(preset.id, 8), remaining);
                if (!events.isEmpty()) presets.put(preset.id, events);
                remaining -= events.size();
            }
        } else if (!tag.hasKey("IgnoreThrownItemSounds", 99) || tag.getDouble("IgnoreThrownItemSounds") != 0) {
            Set<String> defaults = SoundFilterPreset.thrownEvents();
            while (manual.size() + defaults.size() > MAX_EVENTS) manual.remove(new ArrayList<>(manual).get(manual.size() - 1));
            presets.put(SoundFilterPreset.THROWN.id, defaults);
        }
        return new HearingFilters(manual, presets);
    }
    private static Set<String> read(NBTTagList list, int limit) {
        Set<String> result = new LinkedHashSet<>();
        for (int i = 0; i < list.tagCount() && result.size() < limit; i++) {
            String id = list.getStringTagAt(i).trim(); if (valid(id)) result.add(id);
        }
        return result;
    }
    private static Set<String> checked(String[] ids) {
        Set<String> events = new LinkedHashSet<>();
        if (ids != null) for (String id : ids) {
            if (id == null || !valid(id.trim()))
                throw new IllegalArgumentException("Sound event must be a namespace:id of at most " + MAX_ID_LENGTH + " characters");
            events.add(id.trim());
            if (events.size() > MAX_EVENTS) throw new IllegalArgumentException("At most " + MAX_EVENTS + " sound events are allowed");
        }
        return events;
    }
    public static HearingFilters of(String[] ids) { return new HearingFilters(checked(ids), Collections.emptyMap()); }
    public HearingFilters withManual(String[] ids) { return new HearingFilters(checked(ids), presets); }
    public HearingFilters withPreset(SoundFilterPreset preset, boolean enabled, Iterable<String> candidates) {
        Map<String, Set<String>> next = new LinkedHashMap<>(presets);
        if (enabled) next.put(preset.id, preset.events(candidates)); else next.remove(preset.id);
        return new HearingFilters(manual, next);
    }
    /** Removing an effective row removes every contribution to that exact row. */
    public HearingFilters without(Collection<String> ids) {
        Set<String> next = new LinkedHashSet<>(manual); next.removeAll(ids);
        Map<String, Set<String>> groups = new LinkedHashMap<>();
        for (Map.Entry<String, Set<String>> entry : presets.entrySet()) {
            Set<String> events = new LinkedHashSet<>(entry.getValue()); events.removeAll(ids);
            if (!events.isEmpty()) groups.put(entry.getKey(), events);
        }
        return new HearingFilters(next, groups);
    }
    public int presetState(SoundFilterPreset preset, Iterable<String> candidates) {
        Set<String> all = preset.events(candidates);
        if (all.isEmpty()) return 0;
        Set<String> owned = presets.getOrDefault(preset.id, Collections.emptySet());
        int count = 0; for (String id : all) if (owned.contains(id)) count++;
        return count == 0 ? 0 : count == all.size() ? 2 : 1;
    }
    public String[] presetIds() { return presets.keySet().toArray(new String[0]); }
    public boolean manual(String id) { return manual.contains(id); }
    public String[] owners(String id) {
        List<String> result = new ArrayList<>();
        for (Map.Entry<String, Set<String>> entry : presets.entrySet()) if (entry.getValue().contains(id)) result.add(entry.getKey());
        return result.toArray(new String[0]);
    }
    private static boolean valid(String id) { return id.length() <= MAX_ID_LENGTH && ID.matcher(id).matches(); }
    public boolean ignores(String sound) { return effective.contains(sound); }
    /** Legacy scripting list contains manually supplied entries. */
    public String[] events() { return manual.toArray(new String[0]); }
    public String[] allEvents() { return effective.toArray(new String[0]); }
    private static NBTTagList list(Collection<String> ids) {
        NBTTagList list = new NBTTagList(); for (String id : ids) list.appendTag(new NBTTagString(id)); return list;
    }
    public void write(NBTTagCompound tag) {
        tag.setInteger(VERSION, 2); tag.setTag(KEY, list(manual));
        NBTTagCompound groups = new NBTTagCompound();
        for (Map.Entry<String, Set<String>> entry : presets.entrySet()) groups.setTag(entry.getKey(), list(entry.getValue()));
        tag.setTag(PRESETS, groups);
    }
    public boolean same(HearingFilters other) { return manual.equals(other.manual) && presets.equals(other.presets); }
}
