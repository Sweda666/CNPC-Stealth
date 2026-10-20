package cn.cnpcstealth.client;

import cn.cnpcstealth.config.SoundFilterPreset;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundEventAccessor;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundRegistry;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/** Client registry index. Search classifications never change hearing rules. */
final class SoundEventCatalog {
    enum Category { ALL, MOVEMENT, LAUNCH, IMPACT, INTERACTION, BLOCKS, COMBAT, DAMAGE, AMBIENT, OTHER }
    static final class Entry {
        final String id, namespace, path, name, mod, search;
        final Category category;
        final boolean playable;
        Entry(String id, String name, String mod, boolean playable) {
            this.id = id; int colon = id.indexOf(':'); namespace = id.substring(0, colon); path = id.substring(colon + 1);
            this.name = name; this.mod = mod; this.playable = playable; category = classify(id);
            StringBuilder keywords = new StringBuilder(id).append(' ').append(name).append(' ').append(mod);
            for (Map.Entry<String, String> alias : ALIASES.entrySet()) if (path.contains(alias.getKey())) keywords.append(' ').append(alias.getValue());
            search = keywords.toString().toLowerCase(Locale.ROOT);
        }
        boolean matches(String namespace, Category category, String query) {
            if (!namespace.isEmpty() && !this.namespace.equals(namespace) || category != Category.ALL && this.category != category) return false;
            for (String word : query.toLowerCase(Locale.ROOT).trim().split("\\s+")) if (!search.contains(word)) return false;
            return true;
        }
    }
    private static final Map<String, String> ALIASES = new LinkedHashMap<>();
    static {
        ALIASES.put("snowball", "雪球 снежок"); ALIASES.put("egg", "鸡蛋 яйцо");
        ALIASES.put("enderpearl", "末影珍珠 жемчуг эндера"); ALIASES.put("potion", "药水 зелье");
        ALIASES.put("experience_bottle", "经验瓶 пузырёк опыта");
        ALIASES.put("throw", "投出 投掷 бросок"); ALIASES.put("launch", "投出 发射 запуск");
        ALIASES.put("shoot", "射击 发射 выстрел"); ALIASES.put("arrow", "弓箭 стрела");
        ALIASES.put("impact", "命中 落点 попадание"); ALIASES.put("hit", "命中 敲击 удар");
        ALIASES.put("step", "脚步 走路 шаги"); ALIASES.put("land", "落地 приземление");
        ALIASES.put("fall", "落地 跌落 падение"); ALIASES.put("swim", "游泳 плавание");
        ALIASES.put("door", "门 дверь"); ALIASES.put("gate", "栅栏门 калитка");
        ALIASES.put("chest", "箱子 容器 сундук"); ALIASES.put("container", "容器 контейнер");
        ALIASES.put("break", "破坏 破碎 разрушение"); ALIASES.put("place", "放置 установка");
        ALIASES.put("hurt", "受伤 урон"); ALIASES.put("death", "死亡 смерть");
        ALIASES.put("ambient", "闲置 环境 待机 окружение"); ALIASES.put("rain", "下雨 雨声 дождь");
        ALIASES.put("thunder", "雷声 гроза"); ALIASES.put("explode", "爆炸 взрыв");
        ALIASES.put("attack", "攻击 атака"); ALIASES.put("melee", "近战 ближний бой");
    }
    static Category classify(String id) {
        String path = id.substring(id.indexOf(':') + 1);
        if (SoundFilterPreset.DOORS.matches(id)) return Category.INTERACTION;
        if (SoundFilterPreset.BLOCKS.matches(id)) return Category.BLOCKS;
        if (path.contains("throw") || path.contains("shoot") || path.contains("launch")) return Category.LAUNCH;
        if (path.contains("impact") || path.endsWith(".hit")) return Category.IMPACT;
        if (path.contains("step") || path.contains("fall") || path.contains("land") || path.contains("swim") || path.contains("splash")) return Category.MOVEMENT;
        if (path.contains("hurt") || path.contains("death")) return Category.DAMAGE;
        if (path.contains("attack") || path.contains("melee") || path.contains("explode") || path.contains("explosion")) return Category.COMBAT;
        if (SoundFilterPreset.IDLE.matches(id) || SoundFilterPreset.ENVIRONMENT.matches(id)) return Category.AMBIENT;
        return Category.OTHER;
    }
    private final Map<String, Entry> entries = new TreeMap<>();
    static Set<String> soundIds(SoundHandler handler) {
        Set<String> ids = SoundFilterPreset.candidates();
        // CNPC also exposes resource-only sounds which have no registered SoundEvent.
        SoundRegistry resources = ReflectionHelper.getPrivateValue(SoundHandler.class, handler, new String[]{"soundRegistry", "field_147697_e"});
        for (ResourceLocation resource : resources.getKeys()) ids.add(resource.toString());
        return ids;
    }
    SoundEventCatalog(Minecraft mc, String[] saved) {
        Set<String> ids = soundIds(mc.getSoundHandler()); ids.addAll(Arrays.asList(saved));
        for (String id : ids) {
            ResourceLocation resource = new ResourceLocation(id);
            SoundEventAccessor accessor = mc.getSoundHandler().getAccessor(resource);
            String name = accessor != null && accessor.getSubtitle() != null ? accessor.getSubtitle().getUnformattedText() : "";
            String clueKey = "cnpcstealth.hearing.filters.clue." + resource.getPath();
            if (resource.getNamespace().equals("cnpcstealth") && I18n.hasKey(clueKey)) name = I18n.format(clueKey);
            String namespace = resource.getNamespace(), mod = namespace;
            ModContainer container = Loader.instance().getIndexedModList().get(namespace);
            if (container != null) mod = container.getName();
            if (namespace.equals("minecraft")) mod = "Minecraft";
            entries.put(id, new Entry(id, name, mod, accessor != null));
        }
    }
    Set<String> ids() { return Collections.unmodifiableSet(entries.keySet()); }
    Entry get(String id) { return entries.get(id); }
    List<String> namespaces() {
        Set<String> result = new TreeSet<>(); for (Entry entry : entries.values()) result.add(entry.namespace);
        return new ArrayList<>(result);
    }
    List<Entry> search(String namespace, Category category, String query, Set<String> filtered, boolean included) {
        List<Entry> result = new ArrayList<>();
        for (Entry entry : entries.values()) if (filtered.contains(entry.id) == included && entry.matches(namespace, category, query)) result.add(entry);
        return result;
    }
}
