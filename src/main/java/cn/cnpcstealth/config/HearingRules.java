package cn.cnpcstealth.config;
import cn.cnpcstealth.config.file.Configuration;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
/** Global sound/occlusion rules, independent of transparent sight rules. */
public final class HearingRules {
 public final double solid,openDoor,closedDoor,glass,leaves,liquid,maxVolume,maxGain;
 public final int maxNoisesPerTick,sourceIntervalTicks;
 private final String[] blocks;
 private final Map<String,SoundRule> soundRules=new HashMap<>();
 private static final SoundRule NO_CATEGORY = new SoundRule(null, 1, 1, true);
 private final Map<String,SoundRule> defaultSoundRules=new ConcurrentHashMap<>();
 private final Map<BlockState,Double> leafTransmission=new ConcurrentHashMap<>();
 private final Map<BlockState,Double> otherTransmission=new ConcurrentHashMap<>();
 private final Map<HearingSettings.Option,Double> globalOptions=new EnumMap<>(HearingSettings.Option.class);
 public HearingRules(Configuration c){
 for(HearingSettings.Option option:HearingSettings.Option.values())if(option.isGlobal()){
  String comment=option==HearingSettings.Option.Debug?"Show hearing ranges, clues and investigation details for all hearing-enabled NPCs while F3 is open. Client-wide display setting; does not change NPC hearing. Restart the client after editing."
   :option==HearingSettings.Option.Occlusion?"Enable block sound occlusion for every NPC, including audible companion calls. Restart required."
   :option==HearingSettings.Option.OcclusionMultiplier?"Global exponent for block transmission (0-16). Higher is stronger; 0 ignores block occlusion. Restart required."
   :"Enable the "+option.name().substring(6).toLowerCase(Locale.ROOT)+" sound category for every NPC. Applied after soundOverrides category remapping. Restart required.";
  cn.cnpcstealth.config.file.Configuration.Property property=option.type==HearingSettings.Type.BOOLEAN
   ?c.get(option.globalCategory(),option.globalKey(),option.fallback!=0,comment):c.get(option.globalCategory(),option.globalKey(),option.fallback,comment,option.min,option.max);
  property.setRequiresMcRestart(true);
  double value=option.type==HearingSettings.Type.BOOLEAN?(property.getBoolean()?1:0):property.getDouble();
  try{option.validate(value);}catch(IllegalArgumentException ex){value=option.fallback;property.set(value);}
  globalOptions.put(option,value);
 }
 solid=c.getFloat("solidTransmission","hearing",.35f,0,1,"Transmission per solid block cell.");
 openDoor=c.getFloat("openDoorTransmission","hearing",.9f,0,1,"Transmission through open doors/trapdoors/gates.");
 closedDoor=c.getFloat("closedDoorTransmission","hearing",.4f,0,1,"Transmission through closed doors/trapdoors/gates.");
 glass=c.getFloat("glassTransmission","hearing",.55f,0,1,"Transmission through glass.");
 leaves=c.getFloat("leavesTransmission","hearing",.85f,0,1,"Transmission through leaves.");
 liquid=c.getFloat("liquidTransmission","hearing",.8f,0,1,"Transmission through liquid cells.");
 maxVolume=c.getFloat("maxVolume","hearing",4,0.01f,64,"Clamp loud sounds before calculating hearing range and suspicion.");
 maxGain=c.getFloat("maxGainPerNoise","hearing",100,0,100000,"Maximum suspicion gain per accepted noise.");
 maxNoisesPerTick=c.getInt("maxNoisesPerTick","hearing",256,1,4096,"Bound work per world tick; prioritize action adapters over anonymous duplicates.");
 sourceIntervalTicks=c.getInt("sourceIntervalTicks","hearing",4,1,200,"Minimum ticks between the same category at a source.");
 blocks=c.getStringList("blockTransmission","hearing",new String[0],"Overrides: namespace:block[property=value]=0.5 or namespace:block=0.5. Last match wins.");
 for(String entry:c.getStringList("soundOverrides","hearing",new String[0],"Exact ID overrides: namespace:sound|category|rangeMultiplier|gainMultiplier|enabled. Example minecraft:block.note_block.harp|decoy|2|1|true.")){
  String[] parts=entry.split("\\|",-1);
  if(parts.length!=5)continue;
  try{
   double range=Double.parseDouble(parts[2]),gain=Double.parseDouble(parts[3]);
   if(Double.isFinite(range)&&Double.isFinite(gain)&&range>=0&&range<=16&&gain>=0&&gain<=1000)
    soundRules.put(parts[0].trim(),new SoundRule(parts[1].trim(),range,gain,Boolean.parseBoolean(parts[4].trim())));
  }catch(NumberFormatException ignored){}
 }
 }
 public static HearingRules defaults(){return new HearingRules(new Configuration());}
 public double number(HearingSettings.Option option){Double value=globalOptions.get(option);if(value==null)throw new IllegalArgumentException(option+" is a per-NPC setting");return value;}
 public boolean accepts(String category){
  HearingSettings.Option option=HearingSettings.Option.SourceOther;
  if(category!=null&&!category.isEmpty())try{HearingSettings.Option candidate=HearingSettings.Option.valueOf("Source"+Character.toUpperCase(category.charAt(0))+category.substring(1));if(candidate.name().startsWith("Source"))option=candidate;}catch(IllegalArgumentException ignored){}
  return number(option)!=0;
 }
 public boolean ignoresOcclusion(){return number(HearingSettings.Option.Occlusion)==0||number(HearingSettings.Option.OcclusionMultiplier)==0;}
 public double attenuate(double transmission){return ignoresOcclusion()?1:Math.pow(transmission,number(HearingSettings.Option.OcclusionMultiplier));}
 public static final class SoundRule {public final String category;public final double range,gain;public final boolean enabled;SoundRule(String c,double r,double g,boolean e){category=c;range=r;gain=g;enabled=e;}}
 public SoundRule sound(String id,String category){
  SoundRule override=soundRules.get(id);
  if(override!=null)return override;
  if(category==null)return NO_CATEGORY;
  return defaultSoundRules.computeIfAbsent(category,key->new SoundRule(key,1,1,true));
 }
 public double transmission(BlockState state){
 return state.is(net.minecraft.tags.BlockTags.LEAVES)
  ?leafTransmission.computeIfAbsent(state,key->calculateTransmission(key,true))
  :otherTransmission.computeIfAbsent(state,key->calculateTransmission(key,false));
 }
 private double calculateTransmission(BlockState state,boolean leaf){
 String id=String.valueOf(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.getBlock()));double result;
 Boolean open=null;for(Property<?> p:state.getProperties())if(p.getName().equals("open"))open=Boolean.parseBoolean(String.valueOf(state.getValue(p)));
 if(open!=null)result=open?openDoor:closedDoor;
 else if(id.contains("glass"))result=glass;
 else if(leaf)result=leaves;
 else if(!state.getFluidState().isEmpty())result=liquid;
 else result=state.isSolid()?solid:1;
 for(String entry:blocks){int eq=entry.lastIndexOf('=');if(eq<=0)continue;String match=entry.substring(0,eq).trim(),block=match;int bracket=match.indexOf('[');if(bracket>=0)block=match.substring(0,bracket);if(!id.equals(block))continue;
 boolean matches=true;if(bracket>=0){if(!match.endsWith("]"))continue;String[] pair=match.substring(bracket+1,match.length()-1).split("=",2);matches=false;if(pair.length==2)for(Property<?> p:state.getProperties())if(p.getName().equals(pair[0])&&String.valueOf(state.getValue(p)).equals(pair[1]))matches=true;}
 if(matches)try{double v=Double.parseDouble(entry.substring(eq+1).trim());if(Double.isFinite(v)&&v>=0&&v<=1)result=v;}catch(NumberFormatException ignored){}
 }return result;
 }
}
