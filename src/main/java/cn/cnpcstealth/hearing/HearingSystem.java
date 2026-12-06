package cn.cnpcstealth.hearing;
import java.util.*;
import java.util.function.BooleanSupplier;
import cn.cnpcstealth.config.*;
import cn.cnpcstealth.compat.CnpcBridge;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Explosion;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.entity.projectile.*;


import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.*;
import net.minecraft.world.phys.*;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraftforge.event.level.*;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.event.TickEvent;
import static cn.cnpcstealth.config.HearingSettings.Option.*;

/** Public world listener + confirmed Forge actions. No bytecode patching for sound. */
public final class HearingSystem {
 private static final Map<Level,Listener> WORLDS=Collections.synchronizedMap(new WeakHashMap<>());
 private static final ThreadLocal<Integer> suppressed=ThreadLocal.withInitial(()->0);
 private static boolean hasListeners(Level level){return !cn.cnpcstealth.ai.NpcRegistry.listeners(level).isEmpty();}
 public static void withSuppressed(Runnable play){suppressed.set(suppressed.get()+1);try{play.run();}finally{suppressed.set(suppressed.get()-1);}}
 public static void suppress(Level w,Vec3 at,String sound){if(sound==null||sound.isEmpty())return;Listener l=WORLDS.get(w);if(l!=null)l.suppression.add(new Suppression(at,sound,w.getGameTime()+2));}
 private static final class Suppression {final Vec3 at;final String sound;final long until;Suppression(Vec3 p,String s,long t){at=p;sound=s;until=t;}}
 private static final class Pending {final Noise noise;final BooleanSupplier valid;Pending(Noise n,BooleanSupplier v){noise=n;valid=v;}}
 private static final class Motion {double x,y,z,stride;boolean grounded,water;}
 public static void emit(Level w,Entity source,String sourceId,String sound,String category,Vec3 at,double volume){
 emit(w,source,sourceId,sound,category,at,volume,MovementState.capture(source));
 }
 private static void emit(Level w,Entity source,String sourceId,String sound,String category,Vec3 at,double volume,MovementState movement){
 emit(w,source,sourceId,sound,category,at,volume,movement,false);
 }
 private static void emit(Level w,Entity source,String sourceId,String sound,String category,Vec3 at,double volume,MovementState movement,boolean broadcast){
 if(w.isClientSide||suppressed.get()>0||!hasListeners(w)||at==null||!Double.isFinite(at.x)||!Double.isFinite(at.y)||!Double.isFinite(at.z)||!Double.isFinite(volume)||volume<=0)return;
 if(w.getServer()!=null&&!w.getServer().isSameThread()){w.getServer().execute(()->emit(w,source,sourceId,sound,category,at,volume,movement,broadcast));return;}
 Listener l=WORLDS.get(w);if(l!=null)l.enqueue(new Noise(source,sourceId,sound,category,at,volume,w.getGameTime(),movement,broadcast),()->true);
 }
 private static void pending(Level w,Entity source,String sound,String category,Vec3 at,double volume,BooleanSupplier valid){if(w.isClientSide||!hasListeners(w))return;Listener l=WORLDS.get(w);if(l!=null)l.enqueue(new Noise(source,null,sound,category,at,volume,w.getGameTime()),valid);}
 @SubscribeEvent public void load(LevelEvent.Load e){if(e.getLevel() instanceof net.minecraft.server.level.ServerLevel level){Listener listener=WORLDS.computeIfAbsent(level,Listener::new);level.getAllEntities().forEach(listener::onEntityAdded);}}
 @SubscribeEvent public void unload(LevelEvent.Unload e){if(e.getLevel() instanceof Level level){WORLDS.remove(level);HearingController.unload(level);cn.cnpcstealth.ai.NpcRegistry.unload(level);StealthSettings.unload(level);}}
 @SubscribeEvent(priority=EventPriority.LOWEST) public void sound(net.minecraftforge.event.PlayLevelSoundEvent.AtPosition e){
  if(!e.isCanceled()&&e.getLevel() instanceof net.minecraft.server.level.ServerLevel level&&e.getSound()!=null&&hasListeners(level)){Listener l=WORLDS.computeIfAbsent(level,Listener::new);l.playSoundToAllNearExcept(null,e.getSound().value(),e.getSource(),e.getPosition().x(),e.getPosition().y(),e.getPosition().z(),e.getNewVolume(),e.getNewPitch());}
 }
 @SubscribeEvent(priority=EventPriority.LOWEST) public void sound(net.minecraftforge.event.PlayLevelSoundEvent.AtEntity e){
  if(!e.isCanceled()&&e.getLevel() instanceof net.minecraft.server.level.ServerLevel level&&e.getSound()!=null&&hasListeners(level)){Listener l=WORLDS.computeIfAbsent(level,Listener::new);Entity source=e.getEntity();String id=e.getSound().value().getLocation().toString();l.enqueue(new Noise(source,null,id,Noise.classify(id),source.position(),e.getNewVolume(),level.getGameTime(),MovementState.capture(source),true),()->true);}
 }
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void broken(BlockEvent.BreakEvent e){BlockState before=e.getState();pending((Level)e.getLevel(),e.getPlayer(),"cnpcstealth:block_break","block",Vec3.atCenterOf(e.getPos()),1,()->!e.isCanceled()&&!e.getLevel().getBlockState(e.getPos()).equals(before));}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void placed(BlockEvent.EntityPlaceEvent e){BlockState after=e.getPlacedBlock();pending((Level)e.getLevel(),e.getEntity(),"cnpcstealth:block_place","block",Vec3.atCenterOf(e.getPos()),1,()->!e.isCanceled()&&e.getLevel().getBlockState(e.getPos()).equals(after));}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void interact(PlayerInteractEvent.RightClickBlock e){BlockState before=e.getLevel().getBlockState(e.getPos());net.minecraft.world.inventory.AbstractContainerMenu container=e.getEntity().containerMenu;Vec3 at=Vec3.atCenterOf(e.getPos());
 pending((Level)e.getLevel(),e.getEntity(),"cnpcstealth:door","door",at,1,()->!e.isCanceled()&&hasOpen(before)&&!before.equals(e.getLevel().getBlockState(e.getPos())));
 pending((Level)e.getLevel(),e.getEntity(),"cnpcstealth:container","container",at,.8,()->!e.isCanceled()&&e.getEntity().containerMenu!=container);
 }
 private static boolean hasOpen(BlockState state){for(net.minecraft.world.level.block.state.properties.Property<?> p:state.getProperties())if(p.getName().equals("open"))return true;return false;}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void hurt(LivingDamageEvent e){LivingEntity victim=e.getEntity();float health=victim.getHealth();Vec3 at=victim.position();
 pending(victim.level(),victim,"cnpcstealth:hurt","hurt",at,1,()->!e.isCanceled()&&e.getAmount()>0&&(victim.getHealth()<health||!victim.isAlive()));
 Entity attacker=e.getSource().getEntity();if(attacker!=null&&e.getSource().getDirectEntity()==attacker)pending(victim.level(),attacker,"cnpcstealth:melee","melee",at,1,()->!e.isCanceled()&&e.getAmount()>0&&(victim.getHealth()<health||!victim.isAlive()));
 }
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void death(LivingDeathEvent e){LivingEntity victim=e.getEntity();pending(victim.level(),victim,"cnpcstealth:death","death",victim.position(),1,()->!e.isCanceled()&&!victim.isAlive());}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void fall(LivingFallEvent e){if(e.getDistance()<=1)return;LivingEntity entity=e.getEntity();pending(entity.level(),entity,"cnpcstealth:landing","landing",entity.position(),Math.min(3,.5+e.getDistance()/5),()->!e.isCanceled()&&e.getDistance()>1&&entity.onGround());}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void projectile(ProjectileImpactEvent e){Entity projectile=e.getEntity();Vec3 at=e.getRayTraceResult().getLocation();if(at!=null)pending(projectile.level(),owner(projectile),"cnpcstealth:impact","projectile",at,1,()->!e.isCanceled());}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void joined(EntityJoinLevelEvent e){
  if(e.getLevel().isClientSide)return;
  Listener listener=WORLDS.get(e.getLevel());if(listener!=null)listener.onEntityAdded(e.getEntity());
  Entity projectile=e.getEntity();if(!(projectile instanceof AbstractArrow||projectile instanceof ThrowableProjectile))return;
  if(listener==null)return;
  String throwSound=throwSound(projectile);
  Noise noise=new Noise(owner(projectile),null,"cnpcstealth:projectile_launch","projectile",projectile.position(),1,e.getLevel().getGameTime())
   .withEventType(throwSound!=null?Noise.EventType.THROWN_ITEM_LAUNCH:Noise.EventType.PROJECTILE_LAUNCH)
   .withFilterSound(throwSound);
  listener.enqueue(noise,()->!e.isCanceled());
 }
 @SubscribeEvent public void left(EntityLeaveLevelEvent e){
  if(!e.getLevel().isClientSide){Listener listener=WORLDS.get(e.getLevel());if(listener!=null)listener.onEntityRemoved(e.getEntity());}
 }
 @SubscribeEvent public void livingTick(LivingTickEvent e){
  if(e.getEntity().level().isClientSide)return;
  Listener listener=WORLDS.get(e.getEntity().level());if(listener!=null)listener.onLivingTick(e.getEntity());
 }
 // Keep the script-visible synthetic ID, but let an exact throw-sound filter cover both paths.
 private static String throwSound(Entity projectile){
  if(projectile instanceof ThrownEgg)return "minecraft:entity.egg.throw";
  if(projectile instanceof Snowball)return "minecraft:entity.snowball.throw";
  if(projectile instanceof ThrownEnderpearl)return "minecraft:entity.enderpearl.throw";
  if(projectile instanceof ThrownExperienceBottle)return "minecraft:entity.experience_bottle.throw";
  if(projectile instanceof ThrownPotion)return ((ThrownPotion)projectile).getItem().getItem()==net.minecraft.world.item.Items.LINGERING_POTION
   ?"minecraft:entity.lingering_potion.throw":"minecraft:entity.splash_potion.throw";
  return null;
 }
 private static Entity owner(Entity e){return e instanceof Projectile p?p.getOwner():null;}
 @SubscribeEvent public void explosion(ExplosionEvent.Detonate e){Explosion x=e.getExplosion();emit(e.getLevel(),x.getIndirectSourceEntity(),null,"minecraft:entity.generic.explode","explosion",x.getPosition(),4);}
 @SubscribeEvent(priority=EventPriority.LOWEST)public void tick(TickEvent.LevelTickEvent e){if(e.phase!=TickEvent.Phase.END||e.level.isClientSide)return;Listener l=WORLDS.get(e.level);if(l==null)return;l.flush();HearingController.dispatch(e.level);}
 private static final class Listener {
  final Level world;final List<Pending> queue=new ArrayList<>();final List<Suppression> suppression=new ArrayList<>();final Map<UUID,Motion> motion=new HashMap<>();
  final Map<UUID,NoiseGate> gates=new HashMap<>();final NoiseAttribution attribution=new NoiseAttribution();
  final MotionIndex motionIndex=new MotionIndex();
  Listener(Level world){this.world=world;}
  synchronized void enqueue(Noise n,BooleanSupplier valid){if(queue.size()<GlobalConfig.hearing().maxNoisesPerTick*2)queue.add(new Pending(n,valid));}
  void flush(){
   Map<Mob,HearingSettings> settings=new HashMap<>();ListenerIndex listeners=new ListenerIndex();
   for(Mob npc:new ArrayList<>(cn.cnpcstealth.ai.NpcRegistry.listeners(world))){
    StealthSettings s=StealthSettings.cached(npc);
    if(!npc.isAlive()||npc.isNoAi()||!s.enabled||!s.hearing.flag(Enabled)){cn.cnpcstealth.ai.NpcRegistry.observe(npc,s);continue;}
    listeners.add(npc);settings.put(npc,s.hearing);
   }
   long tick=world.getGameTime();suppression.removeIf(s->s.until<tick);
   if(listeners.isEmpty()){queue.clear();motion.clear();gates.clear();return;}
   listeners.retain(gates);
   sampleMotion(listeners);
   List<Noise> noises=new ArrayList<>();List<Pending> snapshot;
   synchronized(this){snapshot=new ArrayList<>(queue);queue.clear();}
   for(Pending p:snapshot){if(!p.valid.getAsBoolean())continue;if(p.noise.source==null&&p.noise.sourceId.startsWith("anonymous:")&&p.noise.tick>=tick){synchronized(this){queue.add(p);}}else noises.add(p.noise);}
   // Action adapters carry reliable identity; prefer them over matching anonymous broadcasts.
   noises.sort(Comparator.comparingInt(n->n.worldBroadcast?2:n.source==null?1:0));List<Noise> accepted=new ArrayList<>();
   for(Noise n:noises){
    boolean ignored=false;for(Suppression s:suppression)if(s.sound.equals(n.sound)&&s.at.distanceToSqr(n.position)<4){ignored=true;break;}if(ignored)continue;
    accepted.add(n);if(accepted.size()>=GlobalConfig.hearing().maxNoisesPerTick)break;
   }
   attribution.observe(accepted,tick);
   HearingRules rules=GlobalConfig.hearing();for(Noise candidate:accepted){Noise n=attribution.resolve(candidate);if(n==null)continue;
    // An explicitly disabled real throw sound must not reappear through its known action adapter.
    if(n.filterSound!=null&&!rules.sound(n.filterSound,Noise.classify(n.filterSound)).enabled)continue;
    HearingRules.SoundRule rule=rules.sound(n.sound,n.category);if(!rule.enabled||!rules.accepts(rule.category))continue;Noise noise=rule.category.equals(n.category)?n:n.withCategory(rule.category);
    double volume=Math.min(rules.maxVolume,Math.max(0,noise.volume));listeners.forEachNear(noise.position,128,npc->{HearingSettings s=settings.get(npc);double radius=SoundPropagation.radius(volume,s.number(RangeMultiplier)*rule.range,s.number(MaxDistance));if(radius<=0||npc.getEyePosition(1).distanceToSqr(noise.position)>=radius*radius)return;if(!HearingController.accepts(npc,noise,s))return;
     // Filtering precedes coalescing: one NPC may restore a raw sound while another keeps its adapter.
     if(!gates.computeIfAbsent(npc.getUUID(),id->new NoiseGate()).accept(noise,tick,rules.sourceIntervalTicks))return;
     double movementMultiplier=noise.movement.multiplier(s,noise.category);if(movementMultiplier==0)return;double distance=npc.getEyePosition(1).distanceTo(noise.position);if(distance>s.number(MaxDistance))return;
     double transmission=SoundPropagation.transmission(world,noise.position,npc.getEyePosition(1),rules);
     double intensity=SoundPropagation.intensity(distance,volume,s.number(RangeMultiplier)*rule.range,s.number(MaxDistance),transmission);if(intensity<=0||intensity<s.number(MinIntensity))return;
     double gain=Math.min(rules.maxGain,s.number(BaseSuspicion)*s.number(GainMultiplier)*rule.gain*intensity*movementMultiplier);if(gain>0)HearingController.hear(npc,noise,intensity,gain);
     });
   }
  }
  private void sampleMotion(ListenerIndex listeners){Set<UUID> present=new HashSet<>();motionIndex.forEachNear(listeners,128,e->{if(!(e instanceof LivingEntity))return;LivingEntity entity=(LivingEntity)e;if(entity.isRemoved()||!entity.isAlive())return;
   sampleMotionEntity(entity,present);
  });motion.keySet().retainAll(present);}
  private void sampleMotionEntity(LivingEntity e,Set<UUID> present){
   present.add(e.getUUID());Motion m=motion.get(e.getUUID());if(m==null){m=new Motion();m.x=e.getX();m.y=e.getY();m.z=e.getZ();m.grounded=e.onGround();m.water=e.isInWater();motion.put(e.getUUID(),m);return;}
   double dx=e.getX()-m.x,dz=e.getZ()-m.z,travel=Math.sqrt(dx*dx+dz*dz);MovementState movement=MovementState.of(travel*travel>0.0001,e.isCrouching(),e.isSprinting());boolean sprinting=movement==MovementState.SPRINTING;
   if(travel<4&&e.onGround()&&!e.isPassenger()&&!e.isInWater()) {m.stride+=travel;double interval=sprinting?1.15:.8;if(m.stride>=interval){m.stride%=interval;BlockState floor=world.getBlockState(BlockPos.containing(e.getX(),e.getY()-.2,e.getZ()));net.minecraft.world.level.block.SoundType type=floor.getBlock().getSoundType(floor,world,BlockPos.containing(e.getX(),e.getY()-.2,e.getZ()),e);
     if(!floor.isAir())emit(world,e,null,String.valueOf(type.getStepSound().getLocation()),sprinting?"sprint":"step",e.position(),sprinting?1:type.getVolume()*.3,movement);
   }}else m.stride=0;
   if(e.isInWater()&&(!m.water||travel>.05)&&world.getGameTime()%8==0)emit(world,e,null,"cnpcstealth:swim","swim",e.position(),.6);
   m.x=e.getX();m.y=e.getY();m.z=e.getZ();m.grounded=e.onGround();m.water=e.isInWater();
  }
  static String group(String c){return c.equals("sprint")?"step":c;}
  static boolean sameCategory(String a,String b){return group(a).equals(group(b));}
  public void playSoundToAllNearExcept(Player excluded,SoundEvent sound,SoundSource category,double x,double y,double z,float volume,float pitch){
   if(sound==null||suppressed.get()>0||!Float.isFinite(volume)||volume<=0||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))return;
   if(world.getServer()!=null&&!world.getServer().isSameThread()){world.getServer().execute(()->playSoundToAllNearExcept(excluded,sound,category,x,y,z,volume,pitch));return;}
   String id=String.valueOf(sound.getLocation()),group=Noise.classify(id);Vec3 at=new Vec3(x,y,z);Entity source=null;
   if(MovementState.isFootstep(group)){
    FootstepSources.Match match=FootstepSources.resolve(at,world.getEntitiesOfClass(LivingEntity.class,new net.minecraft.world.phys.AABB(x-.501,y-.751,z-.501,x+.501,y+.751,z+.501)));
    // Overlapping actors are covered individually by motion sampling, without guessing identity.
    if(match.ambiguous)return;source=match.source;
    // Once tracked, moving actors use one authoritative stride stream even when
    // vanilla and mod broadcasts occur between the sampler's stride boundaries.
    if(source!=null&&source.onGround()&&MovementState.capture(source)!=MovementState.STATIONARY
        &&motion.containsKey(source.getUUID()))return;
    if(source!=null&&source.isSprinting()&&!source.isCrouching())group="sprint";
   }
   enqueue(new Noise(source,null,id,group,at,volume,world.getGameTime(),MovementState.capture(source),true),()->true);
  }
  void onEntityAdded(Entity entity){
   if(entity instanceof LivingEntity living)motionIndex.update(living);
   if(entity instanceof Mob npc&&CnpcBridge.isNpc(npc))cn.cnpcstealth.ai.NpcRegistry.observe(npc,StealthSettings.cached(npc));
  }
  void onLivingTick(LivingEntity living){motionIndex.update(living);}
  void onEntityRemoved(Entity entity){
   motionIndex.remove(entity);motion.remove(entity.getUUID());gates.remove(entity.getUUID());cn.cnpcstealth.ai.NpcRegistry.removed(entity);
  }
  public void playRecord(SoundEvent sound,BlockPos p){if(sound!=null)emit(world,null,null,String.valueOf(sound.getLocation()),"other",Vec3.atLowerCornerOf(p),1,MovementState.UNKNOWN,true);}
  public void broadcastSound(int id,BlockPos p,int data){playEvent(null,id,p,data);}
  public void playEvent(Player excluded,int id,BlockPos p,int data){String category=id==2001?"block":id==1005||id==1006||id==1007||id==1008||id==1011||id==1012||id==1013||id==1014||id==1036||id==1037?"door":id==1002||id==1004?"projectile":"other";if(id<1000||id>=2000&&id!=2001)return;emit(world,null,null,"minecraft:world_event_"+id,category,Vec3.atLowerCornerOf(p).add(.5,.5,.5),1,MovementState.UNKNOWN,true);}
 }
}
