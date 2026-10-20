package cn.cnpcstealth.config;
import java.util.*;
import net.minecraft.nbt.*;
/** Eight text/sound pairs per action, like the native CNPC line editor. */
public final class DialogueSettings {
 public static final int SLOTS=8, MAX_TEXT=256, MAX_SOUND=128;
 public enum Action {
 ZERO_ENTER, ZERO_EXIT, ONE_ENTER, ONE_EXIT, TWO_ENTER, TWO_EXIT,
 CORPSE_FOUND, VIGILANCE_END, NOISE_HEARD, HEARING_ZERO_ENTER, HEARING_ZERO_EXIT,
 HEARING_ONE_ENTER, HEARING_ONE_EXIT, HEARING_START, HEARING_ARRIVE, HEARING_END,
 CALL_COMPANIONS, CALLED_BY_COMPANION, SEARCH_ARRIVE, SEARCH_END, HEARING_SOURCE_CHANGED;
 public String id(){return name().toLowerCase(Locale.ROOT);}
 public static Action of(String id){return valueOf(id.toUpperCase(Locale.ROOT));}
 }
 public static final class Entry { public final String text,sound; public Entry(String text,String sound){this.text=limit(text,MAX_TEXT);this.sound=limit(sound,MAX_SOUND);} public boolean empty(){return text.isEmpty()&&sound.isEmpty();} }
 private final EnumMap<Action,Entry[]> lines=new EnumMap<>(Action.class);
 public DialogueSettings(CompoundTag tag){for(Action a:Action.values()){Entry[] entries=new Entry[SLOTS];ListTag list=tag.getList(a.id(),10);for(int i=0;i<SLOTS;i++){CompoundTag t=list.getCompound(i);entries[i]=new Entry(t.getString("Text"),t.getString("Sound"));}lines.put(a,entries);}}
 public static DialogueSettings migrate(String[] text,String[] sound){DialogueSettings d=new DialogueSettings(new CompoundTag());for(int i=0;i<5;i++)d=d.with(Action.values()[i],0,text[i],sound[i]);return d;}
 private static String limit(String value,int max){return value==null?"":value.substring(0,Math.min(value.length(),max));}
 public Entry get(Action action,int slot){if(slot<0||slot>=SLOTS)throw new IllegalArgumentException("Dialogue slot must be 0..7");return lines.get(action)[slot];}
 public DialogueSettings with(Action a,int slot,String text,String sound){get(a,slot);CompoundTag tag=toTag();ListTag list=tag.getList(a.id(),10);CompoundTag item=new CompoundTag();item.putString("Text",limit(text,MAX_TEXT));item.putString("Sound",limit(sound,MAX_SOUND));list.set(slot,item);return new DialogueSettings(tag);}
 public Entry random(Action a,net.minecraft.util.RandomSource rng){List<Entry> valid=new ArrayList<>();for(Entry line:lines.get(a))if(!line.empty())valid.add(line);return valid.isEmpty()?null:valid.get(rng.nextInt(valid.size()));}
 public int count(Action a){int n=0;for(Entry line:lines.get(a))if(!line.empty())n++;return n;}
 public CompoundTag toTag(){CompoundTag tag=new CompoundTag();for(Action a:Action.values()){ListTag list=new ListTag();for(Entry line:lines.get(a)){CompoundTag t=new CompoundTag();t.putString("Text",line.text);t.putString("Sound",line.sound);list.add(t);}tag.put(a.id(),list);}return tag;}
}
