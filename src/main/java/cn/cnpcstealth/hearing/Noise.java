package cn.cnpcstealth.hearing;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
/** Source is nullable: excluded recipients are never treated as sound emitters. */
public final class Noise {
 public enum EventType { GENERAL, THROWN_ITEM_LAUNCH, PROJECTILE_LAUNCH, PROJECTILE_IMPACT }
 public final String sourceId,sound,category;public final Entity source;public final Vec3d position;public final double volume; public final long tick;
 public final MovementState movement;public final boolean worldBroadcast;
 public final EventType eventType;
 /** Actual sound represented by an action adapter, when the vanilla action is known. */
 public final String filterSound;
 public Noise(Entity source,String sourceId,String sound,String category,Vec3d position,double volume,long tick){this(source,sourceId,sound,category,position,volume,tick,MovementState.capture(source),false);}
 Noise(Entity source,String sourceId,String sound,String category,Vec3d position,double volume,long tick,MovementState movement,boolean broadcast){this(source,sourceId,sound,category,position,volume,tick,movement,broadcast,type(sound),null);}
 private Noise(Entity source,String sourceId,String sound,String category,Vec3d position,double volume,long tick,MovementState movement,boolean broadcast,EventType eventType,String filterSound){this.source=source;this.sourceId=source!=null?source.getUniqueID().toString():sourceId==null?anonymous(position):sourceId;this.sound=sound;this.category=category;this.position=position;this.volume=volume;this.tick=tick;this.movement=movement;this.worldBroadcast=broadcast;this.eventType=eventType;this.filterSound=filterSound;}
 public Noise withCategory(String category){return new Noise(source,sourceId,sound,category,position,volume,tick,movement,worldBroadcast,eventType,filterSound);}
 public Noise withEventType(EventType type){return new Noise(source,sourceId,sound,category,position,volume,tick,movement,worldBroadcast,type,filterSound);}
 Noise withFilterSound(String sound){return new Noise(source,sourceId,this.sound,category,position,volume,tick,movement,worldBroadcast,eventType,sound);}
 Noise withSource(Noise evidence){return new Noise(evidence.source,evidence.sourceId,sound,category,position,volume,tick,evidence.movement,worldBroadcast,eventType,filterSound);}
 private static EventType type(String sound){
  if(sound.equals("cnpcstealth:impact"))return EventType.PROJECTILE_IMPACT;
  if(sound.equals("cnpcstealth:projectile_launch"))return EventType.PROJECTILE_LAUNCH;
  if(sound.equals("minecraft:entity.egg.throw")||sound.equals("minecraft:entity.snowball.throw")
   ||sound.equals("minecraft:entity.enderpearl.throw")||sound.equals("minecraft:entity.experience_bottle.throw")
   ||sound.equals("minecraft:entity.splash_potion.throw")||sound.equals("minecraft:entity.lingering_potion.throw"))return EventType.THROWN_ITEM_LAUNCH;
  if(classify(sound).equals("projectile")&&sound.endsWith(".shoot"))return EventType.PROJECTILE_LAUNCH;
  return EventType.GENERAL;
 }
 public static String anonymous(Vec3d p){return "anonymous:"+(int)Math.floor(p.x/2)+":"+(int)Math.floor(p.y/2)+":"+(int)Math.floor(p.z/2);}
 public static String classify(String id){String n=id.toLowerCase(java.util.Locale.ROOT);if(n.endsWith(".throw")||n.endsWith(".shoot"))return "projectile";if(n.contains("step"))return "step";if(n.contains("fall")||n.contains("land"))return "landing";if(n.contains("swim")||n.contains("splash"))return "swim";if(n.contains("door")||n.contains("gate"))return "door";if(n.contains("chest")||n.contains("shulker_box"))return "container";if(n.contains("explode")||n.contains("explosion"))return "explosion";if(n.contains("attack"))return "melee";if(n.contains("arrow")||n.contains("shoot")||n.contains("throw"))return "projectile";if(n.contains("hurt"))return "hurt";if(n.contains("death"))return "death";if(n.contains("break")||n.contains("place"))return "block";return "other";}
}
