package cn.cnpcstealth.hearing;
import java.util.*;
import java.lang.ref.WeakReference;
import cn.cnpcstealth.ai.*;
import cn.cnpcstealth.compat.*;
import cn.cnpcstealth.config.*;
import cn.cnpcstealth.config.DialogueSettings.Action;
import static cn.cnpcstealth.config.HearingSettings.Option.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

public final class HearingController {
 public static final class Runtime {
  public final HearingMemory memory=new HearingMemory();
  public Noise lastHeard; public double intensity; public boolean busy;
  Job job;long handled=-1,attentionRevision=-1;Vec3d attention;float heldYaw,heldPitch;int listenTicks;
  WeakReference<Task> task=new WeakReference<>(null);
  WeakReference<LookTask> lookTask=new WeakReference<>(null);
 }
 private static final class Job {
  Noise noise;final Vec3d origin;final long started;int ticks,phase,scan,walk;float yaw;final SearchBehavior behavior;
  Job(Noise n,EntityLiving npc,HearingSettings s){noise=n;origin=npc.getPositionVector();started=npc.world.getTotalWorldTime();behavior=SearchBehavior.fromId(s.choice(ArrivalBehavior)).resolve(npc.getRNG());yaw=npc.rotationYawHead;phase=s.choice(InvestigationBehavior)==0?2:s.choice(InvestigationBehavior)==2?0:1;}
 }
 private static final Map<EntityLiving,Runtime> STATES=new WeakHashMap<>();
 private HearingController(){}
 public static Runtime state(EntityLiving npc){return STATES.computeIfAbsent(npc,n->new Runtime());}
 public static Runtime existingState(EntityLiving npc){return STATES.get(npc);}
 public static void unload(World world){STATES.keySet().removeIf(n->n.world==world);}
 public static void clear(EntityLiving npc,String reason){Runtime r=existingState(npc);if(r==null)return;if(r.job!=null)finish(npc,r,reason);r.memory.clearAll(StealthSettings.cached(npc).hearing,reason);r.attention=null;r.lastHeard=null;}
 public static boolean investigating(EntityLiving npc){Runtime r=existingState(npc);return r!=null&&r.memory.investigating&&!r.busy;}
 public static int stage(EntityLiving npc){Runtime r=existingState(npc);return r==null?-1:r.memory.stage();}
 /** Script writes take effect immediately, including canceling the selected investigation. */
 public static void reconcile(EntityLiving npc){Runtime r=state(npc);if(r.job!=null&&r.memory.suspicion(r.job.noise.sourceId)<=0)finish(npc,r,"script");if(r.memory.selected()==null)r.attention=null;}
 public static Vec3d position(EntityLiving npc){Runtime r=existingState(npc);return r==null?null:r.job==null?r.lastHeard==null?null:r.lastHeard.position:r.job.noise.position;}
 public static void hear(EntityLiving npc,Noise noise,double intensity,double gain){
  HearingSettings s=StealthSettings.cached(npc).hearing;Runtime r=state(npc);double before=r.memory.suspicion(noise.sourceId);
  if(!accepts(npc,noise,s))return;
  if(StealthScriptHooks.fireHearing(npc,"stealthNoiseHeard",noise,"noise",intensity,before,before+gain,r.memory.stage(),r.memory.stage()))return;
  // A callback may disable hearing or remove this NPC.
  StealthSettings afterHook=StealthSettings.validated(npc);
  if(!npc.isEntityAlive()||!afterHook.enabled||!afterHook.hearing.flag(Enabled))return;
  s=afterHook.hearing;
  if(!accepts(npc,noise,s))return;
  r.memory.receive(noise,gain,intensity,s);r.lastHeard=noise;r.intensity=intensity;StealthDialogue.say(npc,Action.NOISE_HEARD);
 }
 public static boolean accepts(EntityLiving npc,Noise n,HearingSettings s){
  if(s.filters.ignores(n.sound)||n.filterSound!=null&&s.filters.ignores(n.filterSound)||n.eventType==Noise.EventType.THROWN_ITEM_LAUNCH
    &&n.sound.equals("cnpcstealth:projectile_launch")&&s.filters.ignores(SoundFilterPreset.THROWN_CLUE))return false;
  Entity source=n.source;if(source==null)return s.flag(HearAnonymous);
  if(source==npc&&s.flag(IgnoreSelf))return false;
  if(source instanceof EntityPlayer){EntityPlayer p=(EntityPlayer)source;if(!s.flag(HearPlayers)||p.isSpectator()||s.flag(IgnoreCreative)&&p.capabilities.disableDamage
   ||CnpcBridge.filtersPlayer(npc,p,s.flag(IgnoreFriendlyPlayers),s.flag(IgnoreNeutralPlayers)))return false;}
  else if(CnpcBridge.isNpc(source)){if(!s.flag(HearNpcs))return false;if(CnpcBridge.sameFaction(npc,(EntityLiving)source)){
   if((n.category.equals("step")||n.category.equals("sprint"))&&s.flag(IgnoreFriendlySteps))return false;
   if(n.category.equals("hurt")&&!s.flag(HearFriendlyHurt)||n.category.equals("death")&&!s.flag(HearFriendlyDeath))return false;
  }}else if(!s.flag(HearOtherEntities))return false;
  return true;
 }
 private static boolean filteredPlayerNoise(EntityLiving npc,Noise noise,HearingSettings s){
  return noise.source instanceof EntityPlayer&&CnpcBridge.filtersPlayer(npc,(EntityPlayer)noise.source,s.flag(IgnoreFriendlyPlayers),s.flag(IgnoreNeutralPlayers));
 }
 public static void update(EntityLiving npc,boolean busy){
  HearingSettings s=StealthSettings.cached(npc).hearing;Runtime r=existingState(npc);
  if(r==null&&!s.flag(Enabled))return;
  if(r==null)r=state(npc);r.busy=busy;
  if(!s.flag(Enabled)){if(r.memory.stage()>=0||r.job!=null)clear(npc,"disabled");return;}
  // Reputation can change without editing the NPC. Remove now-filtered evidence immediately.
  for(HearingMemory.Entry entry:new ArrayList<>(r.memory.entries())){
   if(filteredPlayerNoise(npc,entry.noise,s))r.memory.clear(entry.noise.sourceId,s,"faction");
  }
  if(r.lastHeard!=null&&filteredPlayerNoise(npc,r.lastHeard,s))r.lastHeard=r.memory.selected()==null?null:r.memory.selected().noise;
  r.memory.tick(npc.world.getTotalWorldTime(),s);
  Task task=r.task.get();if(task==null){task=new Task(npc,r);r.task=new WeakReference<>(task);}final Task installed=task;
  if(npc.tasks.taskEntries.stream().noneMatch(e->e.action==installed))npc.tasks.addTask(1,installed);
  LookTask lookTask=r.lookTask.get();if(lookTask==null){lookTask=new LookTask(npc,r);r.lookTask=new WeakReference<>(lookTask);}final LookTask installedLook=lookTask;
  if(npc.tasks.taskEntries.stream().noneMatch(e->e.action==installedLook))npc.tasks.addTask(1,installedLook);
  if(r.job!=null&&r.memory.suspicion(r.job.noise.sourceId)<=0)finish(npc,r,"cleared");
  HearingMemory.Entry selected=r.memory.selected();
  if(selected==null){if(r.job!=null)finish(npc,r,"expired");r.attention=null;return;}
  if(r.attentionRevision!=r.memory.revision){boolean first=r.attention==null;r.attentionRevision=r.memory.revision;
   if(first){r.heldYaw=npc.rotationYawHead;r.heldPitch=npc.rotationPitch;}
   if(first||s.choice(PreReaction)==2)r.attention=selected.noise.position;
   r.listenTicks=(int)Math.ceil(s.number(ListenSeconds)*20);
  }
  if(r.listenTicks>0&&!busy)r.listenTicks--;
  if(r.job!=null&&npc.world.getTotalWorldTime()-r.job.started>=s.number(MaxInvestigationSeconds)*20){finish(npc,r,"timeout");r.handled=r.memory.revision;}
  if(busy)return;
  if(r.memory.stage()>=1&&r.memory.revision!=r.handled){
   r.handled=r.memory.revision;
   if(r.job==null){r.job=new Job(selected.noise,npc,s);r.memory.investigating=true;r.memory.event("stealthHearingInvestigationStart","noise",selected.noise,0,1,0,r.memory.maximum(s));StealthDialogue.say(npc,Action.HEARING_START);
    if(s.flag(CallCompanions)||s.choice(InvestigationBehavior)==3)call(npc,r.job.noise,s);
   }else if(s.flag(RefreshSearch)||!r.job.noise.sourceId.equals(selected.noise.sourceId)) {r.job.noise=selected.noise;r.job.phase=s.choice(InvestigationBehavior)==0?2:1;r.job.ticks=0;}
  }
 }
 private static void finish(EntityLiving npc,Runtime r,String reason){
  Job j=r.job;r.job=null;r.memory.investigating=false;
  if(j!=null){r.memory.event("stealthHearingInvestigationEnd",reason,j.noise,r.memory.stage(),r.memory.stage(),r.memory.maximum(StealthSettings.cached(npc).hearing),r.memory.maximum(StealthSettings.cached(npc).hearing));StealthDialogue.say(npc,Action.HEARING_END);}
  if(!r.busy&&npc.getAttackTarget()==null)npc.getNavigator().clearPath();
 }
 private static void call(EntityLiving caller,Noise noise,HearingSettings settings){
  double radius=settings.number(CallRadius);if(radius<=0)return;StealthDialogue.say(caller,Action.CALL_COMPANIONS);
  for(EntityLiving other:caller.world.getEntitiesWithinAABB(EntityLiving.class,caller.getEntityBoundingBox().grow(radius))){
   if(other==caller||!CnpcBridge.isNpc(other)||!other.isEntityAlive()||other.isAIDisabled()||other.getDistanceSq(caller)>radius*radius||!CnpcBridge.sameFaction(caller,other)||other.getAttackTarget()!=null)continue;
   StealthSettings all=StealthSettings.cached(other);HearingSettings s=all.hearing;if(!all.enabled||!s.flag(Enabled))continue;
   if(filteredPlayerNoise(other,noise,s))continue;
   if(settings.choice(CallMode)==1){double transmission=SoundPropagation.transmission(caller.world,caller.getPositionEyes(1),other.getPositionEyes(1),GlobalConfig.hearing());double intensity=SoundPropagation.intensity(caller.getPositionVector().distanceTo(other.getPositionVector()),1,radius/16,radius,transmission);if(intensity<=0||intensity<s.number(MinIntensity))continue;}
   Runtime r=state(other);if(r.job!=null||r.busy)continue;
   Noise shared=new Noise(null,"call:"+caller.getUniqueID(),"cnpcstealth:companion_call","decoy",noise.position,1,caller.world.getTotalWorldTime());
   // Direct collaboration is intentionally not relayed and grants no player identity.
   r.memory.receive(shared,Math.max(.0001,s.number(InvestigationPoints)),s);r.lastHeard=shared;r.handled=r.memory.revision;
   r.job=new Job(shared,other,s);r.memory.investigating=true;
   r.memory.event("stealthHearingInvestigationStart","companion",shared,0,1,0,r.memory.maximum(s));
   StealthDialogue.say(other,Action.CALLED_BY_COMPANION);
  }
 }
 public static void dispatch(World world){for(Map.Entry<EntityLiving,Runtime> item:new ArrayList<>(STATES.entrySet())){EntityLiving npc=item.getKey();if(npc.world!=world)continue;Runtime r=item.getValue();int count=Math.min(128,r.memory.events.size());for(int i=0;i<count;i++){HearingMemory.Change e=r.memory.events.pollFirst();if(e==null)break;if(e.hook.equals("stealthHearingStage0Enter"))StealthDialogue.say(npc,Action.HEARING_ZERO_ENTER);if(e.hook.equals("stealthHearingStage0Exit"))StealthDialogue.say(npc,Action.HEARING_ZERO_EXIT);if(e.hook.equals("stealthHearingStage1Enter"))StealthDialogue.say(npc,Action.HEARING_ONE_ENTER);if(e.hook.equals("stealthHearingStage1Exit"))StealthDialogue.say(npc,Action.HEARING_ONE_EXIT);if(e.hook.equals("stealthHearingTargetChanged"))StealthDialogue.say(npc,Action.HEARING_SOURCE_CHANGED);
   StealthScriptHooks.fireHearing(npc,e.hook,e.noise,e.reason,e.intensity,e.before,e.after,e.from,e.to);}}}
 private static final class LookTask extends EntityAIBase {
  final EntityLiving npc;final Runtime r;
  LookTask(EntityLiving npc,Runtime r){this.npc=npc;this.r=r;setMutexBits(2);}
  public boolean shouldExecute(){HearingSettings s=StealthSettings.cached(npc).hearing;int mode=s.choice(PreReaction);return npc.isEntityAlive()&&!npc.isAIDisabled()&&npc.getAttackTarget()==null&&!r.busy&&r.job==null&&r.attention!=null&&r.memory.stage()==0&&s.flag(Enabled)&&mode!=0&&(mode!=4||r.listenTicks>0);}
  public boolean shouldContinueExecuting(){return shouldExecute();}
  public void updateTask(){HearingSettings s=StealthSettings.cached(npc).hearing;if(s.choice(PreReaction)==3){double yaw=Math.toRadians(r.heldYaw),pitch=Math.toRadians(r.heldPitch);npc.getLookHelper().setLookPosition(npc.posX-Math.sin(yaw)*4,npc.posY+npc.getEyeHeight()-Math.sin(pitch)*4,npc.posZ+Math.cos(yaw)*4,20,20);}else npc.getLookHelper().setLookPosition(r.attention.x,r.attention.y+.6,r.attention.z,20,20);}
 }
 private static final class Task extends EntityAIBase {
  final EntityLiving npc;final Runtime r;Task(EntityLiving n,Runtime r){npc=n;this.r=r;setMutexBits(7);}
  public boolean shouldExecute(){HearingSettings s=StealthSettings.cached(npc).hearing;return npc.isEntityAlive()&&!npc.isAIDisabled()&&npc.getAttackTarget()==null&&!r.busy&&s.flag(Enabled)&&(r.job!=null||r.attention!=null&&r.memory.stage()==0&&s.choice(PreReaction)==4&&r.listenTicks>0);}
  public boolean shouldContinueExecuting(){return shouldExecute();}
  public void updateTask(){HearingSettings s=StealthSettings.cached(npc).hearing;Job j=r.job;
   if(j==null){npc.getNavigator().clearPath();look(r.attention);return;}
   Vec3d p=j.phase==3?j.origin:j.noise.position;look(p);j.ticks++;
   if(j.phase==0){npc.getNavigator().clearPath();if(j.ticks>=s.number(ListenSeconds)*20){j.phase=1;j.ticks=0;}return;}
   if(j.phase==1||j.phase==3){
    if(npc.getDistanceSq(p.x,p.y,p.z)<=2.25){npc.getNavigator().clearPath();if(j.phase==3){finish(npc,r,"returned");return;}j.phase=2;j.ticks=0;StealthDialogue.say(npc,Action.HEARING_ARRIVE);}
    else if(j.ticks>=s.number(PathTimeout)*20){if(j.phase==3||s.choice(PathFailure)==1){finish(npc,r,"unreachable");return;}j.phase=2;j.ticks=0;npc.getNavigator().clearPath();}
    else if(j.ticks%10==1)npc.getNavigator().tryMoveToXYZ(p.x,p.y,p.z,1);return;
   }
   if(j.behavior!=SearchBehavior.NONE){if(--j.scan<=0){j.scan=25+npc.getRNG().nextInt(16);j.yaw+=70+npc.getRNG().nextInt(51);}double a=Math.toRadians(j.yaw);look(new Vec3d(npc.posX-Math.sin(a)*4,npc.posY+npc.getEyeHeight(),npc.posZ+Math.cos(a)*4));
    if(j.behavior==SearchBehavior.WANDER_AND_LOOK&&--j.walk<=0){j.walk=40+npc.getRNG().nextInt(31);double a2=npc.getRNG().nextDouble()*Math.PI*2,rad=1+npc.getRNG().nextDouble()*3;net.minecraft.pathfinding.Path path=npc.getNavigator().getPathToXYZ(p.x+Math.sin(a2)*rad,p.y,p.z+Math.cos(a2)*rad);if(path!=null&&path.getFinalPathPoint()!=null){net.minecraft.pathfinding.PathPoint end=path.getFinalPathPoint();if(new Vec3d(end.x+.5,end.y,end.z+.5).squareDistanceTo(p)<=20)npc.getNavigator().setPath(path,.8);}}
   }
   if(j.behavior==SearchBehavior.NONE||j.ticks>=s.number(SearchSeconds)*20){if(s.flag(ReturnToOrigin)){j.phase=3;j.ticks=0;}else finish(npc,r,"complete");}
  }
  private void look(Vec3d p){if(p!=null)npc.getLookHelper().setLookPosition(p.x,p.y+.6,p.z,20,20);}
  public void resetTask(){if(!r.busy&&npc.getAttackTarget()==null)npc.getNavigator().clearPath();}
 }
}
