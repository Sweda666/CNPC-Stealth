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
 private static final Entry EMPTY=new Entry("", "");
 private static final Entry[] EMPTY_ROW=new Entry[SLOTS];
 static { Arrays.fill(EMPTY_ROW,EMPTY); }
 private static final DialogueSettings DEFAULTS=new DialogueSettings(new EnumMap<>(Action.class));
 private final EnumMap<Action,Entry[]> lines;
 private DialogueSettings(EnumMap<Action,Entry[]> lines){this.lines=lines;}
 public static DialogueSettings defaults(){return DEFAULTS;}
 public DialogueSettings(NBTTagCompound tag){
  lines=new EnumMap<>(Action.class);
  for(Action a:Action.values()){
   if(!tag.hasKey(a.id(),9))continue;
   NBTTagList list=tag.getTagList(a.id(),10);Entry[] entries=EMPTY_ROW.clone();boolean any=false;
   for(int i=0;i<Math.min(SLOTS,list.tagCount());i++){
    NBTTagCompound t=list.getCompoundTagAt(i);Entry entry=new Entry(t.getString("Text"),t.getString("Sound"));
    if(!entry.empty()){entries[i]=entry;any=true;}
   }
   if(any)lines.put(a,entries);
  }
 }
 public static DialogueSettings migrate(String[] text,String[] sound){DialogueSettings d=defaults();for(int i=0;i<5;i++)if(!text[i].isEmpty()||!sound[i].isEmpty())d=d.with(Action.values()[i],0,text[i],sound[i]);return d;}
 private static String limit(String value,int max){return value==null?"":value.substring(0,Math.min(value.length(),max));}
 private Entry[] row(Action a){return lines.getOrDefault(a,EMPTY_ROW);}
 public Entry get(Action action,int slot){if(slot<0||slot>=SLOTS)throw new IllegalArgumentException("Dialogue slot must be 0..7");return row(action)[slot];}
 public DialogueSettings with(Action a,int slot,String text,String sound){
  get(a,slot);EnumMap<Action,Entry[]> copy=new EnumMap<>(lines);Entry[] entries=row(a).clone();
  Entry entry=new Entry(text,sound);entries[slot]=entry.empty()?EMPTY:entry;
  boolean any=false;for(Entry e:entries)if(!e.empty()){any=true;break;}
  if(any)copy.put(a,entries);else copy.remove(a);
  return copy.isEmpty()?defaults():new DialogueSettings(copy);
 }
 public Entry random(Action a,Random rng){int count=count(a);if(count==0)return null;int chosen=rng.nextInt(count);for(Entry line:row(a))if(!line.empty()&&chosen--==0)return line;return null;}
 public int count(Action a){int n=0;for(Entry line:row(a))if(!line.empty())n++;return n;}
 public NBTTagCompound toTag(){NBTTagCompound tag=new NBTTagCompound();for(Map.Entry<Action,Entry[]> row:lines.entrySet()){NBTTagList list=new NBTTagList();for(Entry line:row.getValue()){NBTTagCompound t=new NBTTagCompound();if(!line.empty()){t.setString("Text",line.text);t.setString("Sound",line.sound);}list.appendTag(t);}tag.setTag(row.getKey().id(),list);}return tag;}
}
