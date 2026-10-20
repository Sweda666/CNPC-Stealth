package cn.cnpcstealth.api.event;
import noppes.npcs.api.entity.*;
import noppes.npcs.api.event.NpcEvent;
import net.minecraftforge.fml.common.eventhandler.Cancelable;
import cn.cnpcstealth.hearing.Noise;
/** Source is null for anonymous world sounds; only Heard is cancelable. */
public class HearingEvent extends NpcEvent {
 public final IEntity source;public final String sourceId,sound,category,reason;public final double x,y,z,volume,intensity,before,suspicion;public final int stage,previousStage,currentStage;public final boolean entering,exiting;
 public HearingEvent(ICustomNpc npc,IEntity source,Noise n,String reason,double intensity,double before,double suspicion,int from,int to,boolean entering,boolean exiting){this(npc,source,n,reason,intensity,before,suspicion,from,to,entering,exiting,entering?to:exiting?from:to);}
 public HearingEvent(ICustomNpc npc,IEntity source,Noise n,String reason,double intensity,double before,double suspicion,int from,int to,boolean entering,boolean exiting,int stage){super(npc);this.source=source;sourceId=n==null?"":n.sourceId;sound=n==null?"":n.sound;category=n==null?"":n.category;x=n==null?0:n.position.x;y=n==null?0:n.position.y;z=n==null?0:n.position.z;volume=n==null?0:n.volume;this.intensity=intensity;this.reason=reason;this.before=before;this.suspicion=suspicion;previousStage=from;currentStage=to;this.stage=stage;this.entering=entering;this.exiting=exiting;}
 @Cancelable public static final class Heard extends HearingEvent {
  public Heard(ICustomNpc npc,IEntity source,Noise n,double intensity,double before,double after,int stage){super(npc,source,n,"noise",intensity,before,after,stage,stage,false,false);}
  @Override public boolean isCancelable(){return true;}
 }
}
