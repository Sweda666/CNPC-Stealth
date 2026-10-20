package cn.cnpcstealth.hearing;

import java.util.*;
import cn.cnpcstealth.config.HearingSettings;
import static cn.cnpcstealth.config.HearingSettings.Option.*;

/** Independent, bounded sound memories. Positions change only when new evidence arrives. */
public final class HearingMemory {
    public static final int MAX_SOURCES = 64;
    public static final double MAX_SUSPICION = 1e12;
    public static final class Entry {
        public Noise noise;
        public double suspicion, intensity;
        public long heard;
        Entry(Noise noise) { this.noise = noise; heard = noise.tick; }
    }
    public static final class Change {
        public final String hook, reason;
        public final Noise noise;
        public final int from, to;
        public final double before, after, intensity;
        Change(String hook, String reason, Noise noise, int from, int to, double before, double after, double intensity) {
            this.hook=hook; this.reason=reason; this.noise=noise; this.from=from; this.to=to;
            this.before=before; this.after=after; this.intensity=intensity;
        }
    }
    private final Map<String, Entry> sources = new LinkedHashMap<>();
    public final Deque<Change> events = new ArrayDeque<>();
    private String selected;
    private int stage = -1;
    private long switched;
    public long revision;
    public boolean investigating;

    public Collection<Entry> entries() { return Collections.unmodifiableCollection(sources.values()); }
    public Entry selected() { return sources.get(selected); }
    public String selectedId() { return selected == null ? "" : selected; }
    public double suspicion(String id) { Entry e=sources.get(id); return e==null ? 0 : e.suspicion; }
    public double maximum(HearingSettings s) {
        double value=0;
        for (Entry e:sources.values()) value=s.flag(SumSources) ? value+e.suspicion : Math.max(value,e.suspicion);
        return value;
    }
    public int stage() { return stage; }
    public void receive(Noise noise, double amount, HearingSettings s) { receive(noise, amount, 0, s); }
    public void receive(Noise noise, double amount, double intensity, HearingSettings s) {
        validate(amount);
        if (amount == 0) return;
        write(noise, Math.min(MAX_SUSPICION,suspicion(noise.sourceId)+amount), intensity, s, "noise");
    }
    public void set(Noise noise, double value, HearingSettings s) {
        validate(value);
        if (value==0) { clear(noise.sourceId,s,"script"); return; }
        write(noise,Math.min(MAX_SUSPICION,value),0,s,"script");
    }
    private static void validate(double value) {
        if (!Double.isFinite(value)||value<0) throw new IllegalArgumentException("Suspicion must be finite and nonnegative");
    }
    private void write(Noise noise, double value, double intensity, HearingSettings s, String reason) {
        double before=maximum(s);
        Entry old=selected();
        Entry entry=sources.get(noise.sourceId);
        if (entry==null) {
            if (sources.size()>=MAX_SOURCES) {
                String victim=Collections.min(sources.entrySet(),Comparator.comparingDouble(e->e.getValue().suspicion)).getKey();
                sources.remove(victim);
            }
            entry=new Entry(noise); sources.put(noise.sourceId,entry);
        }
        entry.suspicion=value; entry.noise=noise; entry.heard=noise.tick; entry.intensity=intensity;
        boolean same=Objects.equals(selected,noise.sourceId);
        boolean change=old==null || !sources.containsValue(old) || same || s.choice(SwitchPolicy)==1
            || s.choice(SwitchPolicy)==2 && noise.tick-switched>=s.number(SwitchInterval)*20
                && entry.suspicion>=old.suspicion*s.number(SwitchRatio);
        if (change) {
            selected=noise.sourceId; revision++;
            if (!same) { switched=noise.tick; event("stealthHearingTargetChanged",reason,noise,stage,stage,before,maximum(s)); }
        }
        updateStage(s,reason,noise,before);
    }
    public void tick(long tick, HearingSettings s) {
        double before=maximum(s);
        Noise noise=selected()==null ? null : selected().noise;
        for (Iterator<Entry> it=sources.values().iterator();it.hasNext();) {
            Entry e=it.next();
            if (tick-e.heard>=s.number(DecayDelay)*20) {
                double floor=investigating && s.flag(HoldStage) && Objects.equals(e.noise.sourceId,selected)
                    ? Math.min(e.suspicion,Math.max(.0001,s.number(InvestigationPoints))) : 0;
                e.suspicion=Math.max(floor,e.suspicion-s.number(DecayPerSecond)/20);
            }
            if (e.suspicion<=0 || tick-e.heard>72000) it.remove();
        }
        selectRemaining(s,"expired",before);
        updateStage(s,"decay",noise,before);
    }
    private void selectRemaining(HearingSettings s, String reason, double before) {
        if (selected()!=null) return;
        String previous=selected;
        selected=null;
        Entry best=null;
        for (Entry e:sources.values()) if (best==null||e.suspicion>best.suspicion) best=e;
        if (best!=null) selected=best.noise.sourceId;
        if (!Objects.equals(previous,selected)) {
            revision++;
            if (best!=null) event("stealthHearingTargetChanged",reason,best.noise,stage,stage,before,maximum(s));
        }
    }
    public void clear(String id, HearingSettings s, String reason) {
        double before=maximum(s);
        Entry e=sources.remove(id);
        if (e==null) return;
        if (Objects.equals(selected,id)) investigating=false;
        selectRemaining(s,reason,before);
        updateStage(s,reason,e.noise,before);
    }
    public void clearAll(HearingSettings s, String reason) {
        double before=maximum(s);
        Noise noise=selected()==null?null:selected().noise;
        sources.clear(); selected=null; investigating=false; revision++;
        updateStage(s,reason,noise,before);
    }
    private void updateStage(HearingSettings s, String reason, Noise noise, double before) {
        double after=maximum(s);
        int next=sources.isEmpty() ? -1 : after>=s.number(InvestigationPoints) ? 1 : 0;
        if (investigating && s.flag(HoldStage) && !sources.isEmpty()) next=Math.max(next,1);
        if (stage==next) return;
        int from=stage; stage=next;
        if (next>from) for (int i=from+1;i<=next;i++) event("stealthHearingStage"+i+"Enter",reason,noise,from,next,before,after);
        else for (int i=from;i>next;i--) event("stealthHearingStage"+i+"Exit",reason,noise,from,next,before,after);
    }
    public void event(String hook,String reason,Noise noise,int from,int to,double before,double after) {
        Entry e=noise==null?null:sources.get(noise.sourceId);
        if(events.size()<256) events.addLast(new Change(hook,reason,noise,from,to,before,after,e==null?0:e.intensity));
    }
}
