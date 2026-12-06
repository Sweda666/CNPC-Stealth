package cn.cnpcstealth.config;
import net.minecraftforge.common.config.Configuration;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.properties.IProperty;
import java.util.*;
/** Global sound/occlusion rules, independent of transparent sight rules. */
public final class HearingRules {
 public final double solid,openDoor,closedDoor,glass,leaves,liquid,maxVolume,maxGain;
 public final int maxNoisesPerTick,sourceIntervalTicks;
 private final String[] blocks,sounds;
 private final Map<String,SoundRule> soundRules=new HashMap<>();
 private final Map<String,SoundRule> defaultSoundRules=new java.util.concurrent.ConcurrentHashMap<>();
 private final Map<IBlockState,Double> blockTransmission=new java.util.concurrent.ConcurrentHashMap<>();
 private final Map<HearingSettings.Option,Double> globalOptions=new EnumMap<>(HearingSettings.Option.class);
 public HearingRules(Configuration c){
 for(HearingSettings.Option option:HearingSettings.Option.values())if(option.isGlobal()){
  String comment=option==HearingSettings.Option.Debug?"Show hearing ranges, clues and investigation details for all hearing-enabled NPCs while F3 is open. Client-wide display setting; does not change NPC hearing. Restart the client after editing."
   :option==HearingSettings.Option.Occlusion?"Enable block sound occlusion for every NPC, including audible companion calls. Restart required."
   :option==HearingSettings.Option.OcclusionMultiplier?"Global exponent for block transmission (0-16). Higher is stronger; 0 ignores block occlusion. Restart required."
   :"Enable the "+option.name().substring(6).toLowerCase(Locale.ROOT)+" sound category for every NPC. Applied after soundOverrides category remapping. Restart required.";
  net.minecraftforge.common.config.Property property=option.type==HearingSettings.Type.BOOLEAN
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
 sounds=c.getStringList("soundOverrides","hearing",new String[0],"Exact ID overrides: namespace:sound|category|rangeMultiplier|gainMultiplier|enabled. Example minecraft:block.note.harp|decoy|2|1|true.");
 for(String entry:sounds){String[] p=entry.split("\\|",-1);if(p.length!=5)continue;try{double r=Double.parseDouble(p[2]),g=Double.parseDouble(p[3]);if(Double.isFinite(r)&&Double.isFinite(g)&&r>=0&&r<=16&&g>=0&&g<=1000)soundRules.put(p[0].trim(),new SoundRule(p[1].trim(),r,g,Boolean.parseBoolean(p[4].trim())));}catch(NumberFormatException ignored){}}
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
 public SoundRule sound(String id,String category){SoundRule override=soundRules.get(id);return override!=null?override:defaultSoundRules.computeIfAbsent(category,c->new SoundRule(c,1,1,true));}
 public double transmission(IBlockState state){
 return blockTransmission.computeIfAbsent(state,this::calculateTransmission);
 }
 private double calculateTransmission(IBlockState state){
 String id=String.valueOf(state.getBlock().getRegistryName());double result;
 Boolean open=null;for(IProperty<?> p:state.getPropertyKeys())if(p.getName().equals("open"))open=Boolean.parseBoolean(String.valueOf(state.getValue(p)));
 if(open!=null)result=open?openDoor:closedDoor;
 else if(id.contains("glass"))result=glass;
 else if(state.getMaterial()==net.minecraft.block.material.Material.LEAVES)result=leaves;
 else if(state.getMaterial().isLiquid())result=liquid;
 else result=state.getMaterial().blocksMovement()?solid:1;
 for(String entry:blocks){int eq=entry.lastIndexOf('=');if(eq<=0)continue;String match=entry.substring(0,eq).trim(),block=match;int bracket=match.indexOf('[');if(bracket>=0)block=match.substring(0,bracket);if(!id.equals(block))continue;
 boolean matches=true;if(bracket>=0){if(!match.endsWith("]"))continue;String[] pair=match.substring(bracket+1,match.length()-1).split("=",2);matches=false;if(pair.length==2)for(IProperty<?> p:state.getPropertyKeys())if(p.getName().equals(pair[0])&&String.valueOf(state.getValue(p)).equals(pair[1]))matches=true;}
 if(matches)try{double v=Double.parseDouble(entry.substring(eq+1).trim());if(Double.isFinite(v)&&v>=0&&v<=1)result=v;}catch(NumberFormatException ignored){}
 }return result;
 }
}
