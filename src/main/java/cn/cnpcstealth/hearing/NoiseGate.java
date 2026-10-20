package cn.cnpcstealth.hearing;
import java.util.*;
/** Coalesces anonymous world broadcasts with Forge action evidence, without merging two known actors. */
public final class NoiseGate {
    private final Map<String,Long> last=new HashMap<>();
    private final Deque<Noise> recent=new ArrayDeque<>();
    private static boolean anonymous(Noise n){return n.source==null&&n.sourceId.startsWith("anonymous:");}
    static String group(Noise n){
        if(n.eventType==Noise.EventType.THROWN_ITEM_LAUNCH||n.eventType==Noise.EventType.PROJECTILE_LAUNCH)return "projectile_launch";
        if(n.eventType==Noise.EventType.PROJECTILE_IMPACT)return "projectile_impact";
        return n.category.equals("sprint")?"step":n.category;
    }
    public boolean accept(Noise n,long now,int interval){
        recent.removeIf(a->now-a.tick>2);
        last.entrySet().removeIf(e->now-e.getValue()>200);
        for(Noise a:recent) if(group(a).equals(group(n))&&Math.abs(a.tick-n.tick)<=1
            &&a.position.squareDistanceTo(n.position)<4&&(anonymous(a)||anonymous(n)
                ||a.sourceId.equals(n.sourceId)&&(a.worldBroadcast||n.worldBroadcast))
            &&(a.sourceId.equals(n.sourceId)||anonymous(a)!=anonymous(n))) return false;
        String key=n.sourceId+":"+group(n);
        Long previous=last.get(key);
        if(previous!=null&&now-previous<interval) return false;
        last.put(key,now);recent.addLast(n);
        while(recent.size()>1024)recent.removeFirst();
        if(last.size()>4096)last.clear();
        return true;
    }
}
