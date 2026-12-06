package cn.cnpcstealth.hearing;
import java.util.*;
import java.util.function.BooleanSupplier;
import cn.cnpcstealth.config.*;
import cn.cnpcstealth.compat.CnpcBridge;
import cn.cnpcstealth.ai.NpcRegistry;
import net.minecraft.world.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.entity.projectile.*;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.item.EntityExpBottle;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraftforge.event.world.*;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import static cn.cnpcstealth.config.HearingSettings.Option.*;

/** Public world listener + confirmed Forge actions. No bytecode patching for sound. */
public final class HearingSystem {
 private static final Map<World,Listener> WORLDS=Collections.synchronizedMap(new WeakHashMap<>());
 private static final ThreadLocal<Integer> suppressed=ThreadLocal.withInitial(()->0);
 public static void withSuppressed(Runnable play){suppressed.set(suppressed.get()+1);try{play.run();}finally{suppressed.set(suppressed.get()-1);}}
 public static void suppress(World w,Vec3d at,String sound){if(sound==null||sound.isEmpty())return;Listener l=WORLDS.get(w);if(l!=null)l.suppression.add(new Suppression(at,sound,w.getTotalWorldTime()+2));}
 private static final class Suppression {final Vec3d at;final String sound;final long until;Suppression(Vec3d p,String s,long t){at=p;sound=s;until=t;}}
 private static final class Pending {final Noise noise;final BooleanSupplier valid;Pending(Noise n,BooleanSupplier v){noise=n;valid=v;}}
 private static final class Motion {double x,y,z,stride;boolean grounded,water;}
 public static void emit(World w,Entity source,String sourceId,String sound,String category,Vec3d at,double volume){
 emit(w,source,sourceId,sound,category,at,volume,MovementState.capture(source));
 }
 private static void emit(World w,Entity source,String sourceId,String sound,String category,Vec3d at,double volume,MovementState movement){
 emit(w,source,sourceId,sound,category,at,volume,movement,false);
 }
 private static void emit(World w,Entity source,String sourceId,String sound,String category,Vec3d at,double volume,MovementState movement,boolean broadcast){
 if(w.isRemote||suppressed.get()>0||at==null||!Double.isFinite(at.x)||!Double.isFinite(at.y)||!Double.isFinite(at.z)||!Double.isFinite(volume)||volume<=0)return;
 if(w.getMinecraftServer()!=null&&!w.getMinecraftServer().isCallingFromMinecraftThread()){w.getMinecraftServer().addScheduledTask(()->emit(w,source,sourceId,sound,category,at,volume,movement,broadcast));return;}
 Listener l=WORLDS.get(w);if(l!=null)l.enqueue(new Noise(source,sourceId,sound,category,at,volume,w.getTotalWorldTime(),movement,broadcast),()->true);
 }
 private static void pending(World w,Entity source,String sound,String category,Vec3d at,double volume,BooleanSupplier valid){if(w.isRemote)return;Listener l=WORLDS.get(w);if(l!=null)l.enqueue(new Noise(source,null,sound,category,at,volume,w.getTotalWorldTime()),valid);}
 @SubscribeEvent public void load(WorldEvent.Load e){if(!e.getWorld().isRemote&&!WORLDS.containsKey(e.getWorld())){Listener l=new Listener(e.getWorld());WORLDS.put(e.getWorld(),l);e.getWorld().addEventListener(l);for(Entity entity:e.getWorld().loadedEntityList)l.onEntityAdded(entity);}}
 @SubscribeEvent public void unload(WorldEvent.Unload e){if(e.getWorld().isRemote)return;Listener l=WORLDS.remove(e.getWorld());if(l!=null)e.getWorld().removeEventListener(l);HearingController.unload(e.getWorld());NpcRegistry.unload(e.getWorld());}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void broken(BlockEvent.BreakEvent e){IBlockState before=e.getState();pending(e.getWorld(),e.getPlayer(),"cnpcstealth:block_break","block",new Vec3d(e.getPos()).add(.5,.5,.5),1,()->!e.isCanceled()&&!e.getWorld().getBlockState(e.getPos()).equals(before));}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void placed(BlockEvent.EntityPlaceEvent e){IBlockState after=e.getPlacedBlock();pending(e.getWorld(),e.getEntity(),"cnpcstealth:block_place","block",new Vec3d(e.getPos()).add(.5,.5,.5),1,()->!e.isCanceled()&&e.getWorld().getBlockState(e.getPos()).equals(after));}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void interact(PlayerInteractEvent.RightClickBlock e){IBlockState before=e.getWorld().getBlockState(e.getPos());net.minecraft.inventory.Container container=e.getEntityPlayer().openContainer;Vec3d at=new Vec3d(e.getPos()).add(.5,.5,.5);
 pending(e.getWorld(),e.getEntityPlayer(),"cnpcstealth:door","door",at,1,()->!e.isCanceled()&&hasOpen(before)&&!before.equals(e.getWorld().getBlockState(e.getPos())));
 pending(e.getWorld(),e.getEntityPlayer(),"cnpcstealth:container","container",at,.8,()->!e.isCanceled()&&e.getEntityPlayer().openContainer!=container);
 }
 private static boolean hasOpen(IBlockState state){for(net.minecraft.block.properties.IProperty<?> p:state.getPropertyKeys())if(p.getName().equals("open"))return true;return false;}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void hurt(LivingDamageEvent e){EntityLivingBase victim=e.getEntityLiving();float health=victim.getHealth();Vec3d at=victim.getPositionVector();
 pending(victim.world,victim,"cnpcstealth:hurt","hurt",at,1,()->!e.isCanceled()&&e.getAmount()>0&&(victim.getHealth()<health||!victim.isEntityAlive()));
 Entity attacker=e.getSource().getTrueSource();if(attacker!=null&&e.getSource().getImmediateSource()==attacker)pending(victim.world,attacker,"cnpcstealth:melee","melee",at,1,()->!e.isCanceled()&&e.getAmount()>0&&(victim.getHealth()<health||!victim.isEntityAlive()));
 }
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void death(LivingDeathEvent e){EntityLivingBase victim=e.getEntityLiving();pending(victim.world,victim,"cnpcstealth:death","death",victim.getPositionVector(),1,()->!e.isCanceled()&&!victim.isEntityAlive());}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void fall(LivingFallEvent e){if(e.getDistance()<=1)return;EntityLivingBase entity=e.getEntityLiving();pending(entity.world,entity,"cnpcstealth:landing","landing",entity.getPositionVector(),Math.min(3,.5+e.getDistance()/5),()->!e.isCanceled()&&e.getDistance()>1&&entity.onGround);}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void projectile(ProjectileImpactEvent e){Entity projectile=e.getEntity();Vec3d at=e.getRayTraceResult().hitVec;if(at!=null)pending(projectile.world,owner(projectile),"cnpcstealth:impact","projectile",at,1,()->!e.isCanceled());}
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true)public void joined(EntityJoinWorldEvent e){
  Entity projectile=e.getEntity();if(e.getWorld().isRemote||!(projectile instanceof EntityArrow||projectile instanceof EntityThrowable))return;
  Listener listener=WORLDS.get(e.getWorld());if(listener==null)return;
  String throwSound=throwSound(projectile);
  Noise noise=new Noise(owner(projectile),null,"cnpcstealth:projectile_launch","projectile",projectile.getPositionVector(),1,e.getWorld().getTotalWorldTime())
   .withEventType(throwSound!=null?Noise.EventType.THROWN_ITEM_LAUNCH:Noise.EventType.PROJECTILE_LAUNCH)
   .withFilterSound(throwSound);
  listener.enqueue(noise,()->!e.isCanceled());
 }
 // Keep the script-visible synthetic ID, but let an exact throw-sound filter cover both paths.
 private static String throwSound(Entity projectile){
  if(projectile instanceof EntityEgg)return "minecraft:entity.egg.throw";
  if(projectile instanceof EntitySnowball)return "minecraft:entity.snowball.throw";
  if(projectile instanceof EntityEnderPearl)return "minecraft:entity.enderpearl.throw";
  if(projectile instanceof EntityExpBottle)return "minecraft:entity.experience_bottle.throw";
  if(projectile instanceof EntityPotion)return ((EntityPotion)projectile).getPotion().getItem()==net.minecraft.init.Items.LINGERING_POTION
   ?"minecraft:entity.lingering_potion.throw":"minecraft:entity.splash_potion.throw";
  return null;
 }
 private static Entity owner(Entity e){if(e instanceof EntityArrow)return ((EntityArrow)e).shootingEntity;if(e instanceof EntityThrowable)return ((EntityThrowable)e).getThrower();return null;}
 @SubscribeEvent public void explosion(ExplosionEvent.Detonate e){Explosion x=e.getExplosion();emit(e.getWorld(),x.getExplosivePlacedBy(),null,"minecraft:entity.generic.explode","explosion",x.getPosition(),4);}
 @SubscribeEvent(priority=EventPriority.LOWEST)public void tick(TickEvent.WorldTickEvent e){if(e.phase!=TickEvent.Phase.END||e.world.isRemote)return;Listener l=WORLDS.get(e.world);if(l==null)return;l.flush();HearingController.dispatch(e.world);}
 private static final class Listener implements IWorldEventListener {
  final World world;final List<Pending> queue=new ArrayList<>();final List<Suppression> suppression=new ArrayList<>();final Map<UUID,Motion> motion=new HashMap<>();
  final Map<UUID,NoiseGate> gates=new HashMap<>();final NoiseAttribution attribution=new NoiseAttribution();
  final Set<EntityLivingBase> motionSources=new HashSet<>();
  Listener(World world){this.world=world;}
  synchronized void enqueue(Noise n,BooleanSupplier valid){if(queue.size()<GlobalConfig.hearing().maxNoisesPerTick*2)queue.add(new Pending(n,valid));}
  void flush(){
   Map<EntityLiving,HearingSettings> settings=new HashMap<>();ListenerIndex listeners=new ListenerIndex();
   for(EntityLiving npc:NpcRegistry.listeners(world))if(npc.isEntityAlive()&&!npc.isAIDisabled()){
    StealthSettings s=StealthSettings.cached(npc);if(s.enabled&&s.hearing.flag(Enabled)){listeners.add(npc);settings.put(npc,s.hearing);}
   }
   long tick=world.getTotalWorldTime();suppression.removeIf(s->s.until<tick);
   if(settings.isEmpty()){queue.clear();motion.clear();gates.clear();return;}
   Set<UUID> active=new HashSet<>();for(EntityLiving npc:settings.keySet())active.add(npc.getUniqueID());gates.keySet().retainAll(active);
   sampleMotion(listeners);
   List<Noise> noises=new ArrayList<>();List<Pending> snapshot;
   synchronized(this){snapshot=new ArrayList<>(queue);queue.clear();}
   for(Pending p:snapshot){if(!p.valid.getAsBoolean())continue;if(p.noise.source==null&&p.noise.sourceId.startsWith("anonymous:")&&p.noise.tick>=tick){synchronized(this){queue.add(p);}}else noises.add(p.noise);}
   // Action adapters carry reliable identity; prefer them over matching anonymous broadcasts.
   noises.sort(Comparator.comparingInt(n->n.worldBroadcast?2:n.source==null?1:0));List<Noise> accepted=new ArrayList<>();
   for(Noise n:noises){
    boolean ignored=false;for(Suppression s:suppression)if(s.sound.equals(n.sound)&&s.at.squareDistanceTo(n.position)<4){ignored=true;break;}if(ignored)continue;
    accepted.add(n);if(accepted.size()>=GlobalConfig.hearing().maxNoisesPerTick)break;
   }
   attribution.observe(accepted,tick);
   HearingRules rules=GlobalConfig.hearing();for(Noise candidate:accepted){Noise n=attribution.resolve(candidate);if(n==null)continue;
    // An explicitly disabled real throw sound must not reappear through its known action adapter.
    if(n.filterSound!=null&&!rules.sound(n.filterSound,Noise.classify(n.filterSound)).enabled)continue;
    HearingRules.SoundRule rule=rules.sound(n.sound,n.category);if(!rule.enabled||!rules.accepts(rule.category))continue;Noise noise=rule.category.equals(n.category)?n:n.withCategory(rule.category);
    double volume=Math.min(rules.maxVolume,Math.max(0,noise.volume));
    listeners.forEachNear(noise.position,128,npc->{
     HearingSettings s=settings.get(npc);Vec3d ears=npc.getPositionEyes(1);
     double radius=SoundPropagation.radius(volume,s.number(RangeMultiplier)*rule.range,s.number(MaxDistance));
     if(ears.squareDistanceTo(noise.position)>=radius*radius)return;
     double movementMultiplier=noise.movement.multiplier(s,noise.category);if(movementMultiplier==0)return;
     if(!HearingController.accepts(npc,noise,s))return;
     // Filtering still precedes coalescing, so per-NPC raw-sound overrides remain independent.
     if(!gates.computeIfAbsent(npc.getUniqueID(),id->new NoiseGate()).accept(noise,tick,rules.sourceIntervalTicks))return;
     double distance=ears.distanceTo(noise.position);
     double unobstructed=SoundPropagation.intensity(distance,volume,s.number(RangeMultiplier)*rule.range,s.number(MaxDistance),1);
     if(unobstructed<=0||unobstructed<s.number(MinIntensity))return;
     double transmission=SoundPropagation.transmission(world,noise.position,ears,rules);
     double intensity=unobstructed*transmission;if(intensity<=0||intensity<s.number(MinIntensity))return;
     double gain=Math.min(rules.maxGain,s.number(BaseSuspicion)*s.number(GainMultiplier)*rule.gain*intensity*movementMultiplier);if(gain>0)HearingController.hear(npc,noise,intensity,gain);
    });
   }
  }
  private void sampleMotion(ListenerIndex listeners){Set<UUID> present=new HashSet<>();for(Entity e:motionSources){if(!e.isEntityAlive()||!listeners.anyWithin(e.posX,e.posY,e.posZ,128))continue;
   present.add(e.getUniqueID());Motion m=motion.get(e.getUniqueID());if(m==null){m=new Motion();m.x=e.posX;m.y=e.posY;m.z=e.posZ;m.grounded=e.onGround;m.water=e.isInWater();motion.put(e.getUniqueID(),m);continue;}
   double dx=e.posX-m.x,dz=e.posZ-m.z,travel=Math.sqrt(dx*dx+dz*dz);MovementState movement=MovementState.of(travel*travel>0.0001,e.isSneaking(),e.isSprinting());boolean sprinting=movement==MovementState.SPRINTING;
   if(travel<4&&e.onGround&&!e.isRiding()&&!e.isInWater()) {m.stride+=travel;double interval=sprinting?1.15:.8;if(m.stride>=interval){m.stride%=interval;IBlockState floor=world.getBlockState(new BlockPos(e.posX,e.posY-.2,e.posZ));net.minecraft.block.SoundType type=floor.getBlock().getSoundType(floor,world,new BlockPos(e.posX,e.posY-.2,e.posZ),e);
     if(floor.getMaterial()!=net.minecraft.block.material.Material.AIR)emit(world,e,null,String.valueOf(type.getStepSound().getRegistryName()),sprinting?"sprint":"step",e.getPositionVector(),sprinting?1:type.getVolume()*.3,movement);
   }}else m.stride=0;
   if(e.isInWater()&&(!m.water||travel>.05)&&world.getTotalWorldTime()%8==0)emit(world,e,null,"cnpcstealth:swim","swim",e.getPositionVector(),.6);
   m.x=e.posX;m.y=e.posY;m.z=e.posZ;m.grounded=e.onGround;m.water=e.isInWater();
  }motion.keySet().retainAll(present);}
  static String group(String c){return c.equals("sprint")?"step":c;}
  static boolean sameCategory(String a,String b){return group(a).equals(group(b));}
  public void playSoundToAllNearExcept(EntityPlayer excluded,SoundEvent sound,SoundCategory category,double x,double y,double z,float volume,float pitch){
   if(sound==null||suppressed.get()>0||!Float.isFinite(volume)||volume<=0||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))return;
   if(world.getMinecraftServer()!=null&&!world.getMinecraftServer().isCallingFromMinecraftThread()){world.getMinecraftServer().addScheduledTask(()->playSoundToAllNearExcept(excluded,sound,category,x,y,z,volume,pitch));return;}
   String id=String.valueOf(sound.getRegistryName()),group=Noise.classify(id);Vec3d at=new Vec3d(x,y,z);Entity source=null;
   if(MovementState.isFootstep(group)){
    if(NpcRegistry.listeners(world).isEmpty())return;
    FootstepSources.Match match=FootstepSources.resolve(at,world.getEntitiesWithinAABB(EntityLivingBase.class,new AxisAlignedBB(x-.501,y-.751,z-.501,x+.501,y+.751,z+.501)));
    // Overlapping actors are covered individually by motion sampling, without guessing identity.
    if(match.ambiguous)return;source=match.source;
    // Once tracked, moving actors use one authoritative stride stream even when
    // vanilla and mod broadcasts occur between the sampler's stride boundaries.
    if(source!=null&&source.onGround&&MovementState.capture(source)!=MovementState.STATIONARY
        &&motion.containsKey(source.getUniqueID()))return;
    if(source!=null&&source.isSprinting()&&!source.isSneaking())group="sprint";
   }
   enqueue(new Noise(source,null,id,group,at,volume,world.getTotalWorldTime(),MovementState.capture(source),true),()->true);
  }
  public void playRecord(SoundEvent sound,BlockPos p){if(sound!=null)emit(world,null,null,String.valueOf(sound.getRegistryName()),"other",new Vec3d(p),1,MovementState.UNKNOWN,true);}
  public void broadcastSound(int id,BlockPos p,int data){playEvent(null,id,p,data);}
  public void playEvent(EntityPlayer excluded,int id,BlockPos p,int data){String category=id==2001?"block":id==1005||id==1006||id==1007||id==1008||id==1011||id==1012||id==1013||id==1014||id==1036||id==1037?"door":id==1002||id==1004?"projectile":"other";if(id<1000||id>=2000&&id!=2001)return;emit(world,null,null,"minecraft:world_event_"+id,category,new Vec3d(p).add(.5,.5,.5),1,MovementState.UNKNOWN,true);}
  public void notifyBlockUpdate(World w,BlockPos p,IBlockState a,IBlockState b,int f){}
  public void notifyLightSet(BlockPos p){}public void markBlockRangeForRenderUpdate(int a,int b,int c,int d,int e,int f){}
  public void spawnParticle(int id,boolean a,double x,double y,double z,double dx,double dy,double dz,int... args){}
  public void spawnParticle(int id,boolean a,boolean b,double x,double y,double z,double dx,double dy,double dz,int... args){}
  public void onEntityAdded(Entity e){if(e instanceof EntityLivingBase)motionSources.add((EntityLivingBase)e);if(e instanceof EntityLiving&&CnpcBridge.isNpc(e))NpcRegistry.observe((EntityLiving)e,StealthSettings.cached(e));}
  public void onEntityRemoved(Entity e){motionSources.remove(e);motion.remove(e.getUniqueID());gates.remove(e.getUniqueID());NpcRegistry.removed(e);}
  public void sendBlockBreakProgress(int id,BlockPos p,int n){}
 }
}
