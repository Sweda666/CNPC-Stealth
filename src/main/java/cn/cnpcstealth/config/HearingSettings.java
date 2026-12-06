package cn.cnpcstealth.config;
import net.minecraft.nbt.NBTTagCompound;
import java.util.*;
/** Validated immutable per-NPC hearing settings. All durations are seconds. */
public final class HearingSettings {
 public enum Type { BOOLEAN, NUMBER, CHOICE }
 public enum Option {
 Enabled(0, Type.BOOLEAN, 0, 0, 1),
 MaxDistance(0, Type.NUMBER, 32, 1, 128),
 RangeMultiplier(0, Type.NUMBER, 1, 0, 16),
 MinIntensity(0, Type.NUMBER, 0.05, 0, 1),
 BaseSuspicion(0, Type.NUMBER, 10, 0, 1000),
 GainMultiplier(0, Type.NUMBER, 1, 0, 1000),
 InvestigationPoints(0, Type.NUMBER, 30, -2147483648, 2147483647),
 DecayDelay(0, Type.NUMBER, 2, 0, 3600),
 DecayPerSecond(0, Type.NUMBER, 6, 0, 1000),
 SumSources(0, Type.BOOLEAN, 0, 0, 1),
 SourceStep(1, Type.BOOLEAN, 1, 0, 1),
 SourceSprint(1, Type.BOOLEAN, 1, 0, 1),
 SourceLanding(1, Type.BOOLEAN, 1, 0, 1),
 SourceSwim(1, Type.BOOLEAN, 1, 0, 1),
 SourceDoor(1, Type.BOOLEAN, 1, 0, 1),
 SourceBlock(1, Type.BOOLEAN, 1, 0, 1),
 SourceContainer(1, Type.BOOLEAN, 1, 0, 1),
 SourceMelee(1, Type.BOOLEAN, 1, 0, 1),
 SourceProjectile(1, Type.BOOLEAN, 1, 0, 1),
 SourceExplosion(1, Type.BOOLEAN, 1, 0, 1),
 SourceHurt(1, Type.BOOLEAN, 1, 0, 1),
 SourceDeath(1, Type.BOOLEAN, 1, 0, 1),
 SourceOther(1, Type.BOOLEAN, 1, 0, 1),
 SourceDecoy(1, Type.BOOLEAN, 1, 0, 1),
 Occlusion(2, Type.BOOLEAN, 1, 0, 1),
 OcclusionMultiplier(2, Type.NUMBER, 1, 0, 16),
 PreReaction(3, Type.CHOICE, 1, 0, 4, "none", "once", "updates", "hold", "listen"),
 InvestigationBehavior(3, Type.CHOICE, 2, 0, 3, "observe", "walk", "listen_walk", "call_walk"),
 ListenSeconds(3, Type.NUMBER, 1, 0, 60),
 ArrivalBehavior(3, Type.CHOICE, 0, 0, 3, "look", "wander", "none", "random"),
 SearchSeconds(3, Type.NUMBER, 10, 0, 3600),
 PathTimeout(3, Type.NUMBER, 20, 0.05, 3600),
 MaxInvestigationSeconds(3, Type.NUMBER, 60, 0.05, 3600),
 HoldStage(3, Type.BOOLEAN, 1, 0, 1),
 RefreshSearch(3, Type.BOOLEAN, 1, 0, 1),
 ReturnToOrigin(3, Type.BOOLEAN, 0, 0, 1),
 PathFailure(3, Type.CHOICE, 0, 0, 1, "look", "finish"),
 SwitchPolicy(3, Type.CHOICE, 2, 0, 2, "never", "always", "stronger"),
 SwitchRatio(3, Type.NUMBER, 1.25, 1, 100),
 SwitchInterval(3, Type.NUMBER, 1, 0, 60),
 VisualMultiplier(3, Type.NUMBER, 1, 0, 1000),
 HearPlayers(4, Type.BOOLEAN, 1, 0, 1),
 HearNpcs(4, Type.BOOLEAN, 1, 0, 1),
 HearOtherEntities(4, Type.BOOLEAN, 1, 0, 1),
 HearAnonymous(4, Type.BOOLEAN, 1, 0, 1),
 IgnoreSelf(4, Type.BOOLEAN, 1, 0, 1),
 IgnoreFriendlySteps(4, Type.BOOLEAN, 1, 0, 1),
 HearFriendlyHurt(4, Type.BOOLEAN, 1, 0, 1),
 HearFriendlyDeath(4, Type.BOOLEAN, 1, 0, 1),
 IgnoreCreative(4, Type.BOOLEAN, 1, 0, 1),
 CallCompanions(3, Type.BOOLEAN, 0, 0, 1),
 CallRadius(3, Type.NUMBER, 16, 0, 128),
 CallMode(3, Type.CHOICE, 0, 0, 1, "share", "audible"),
 DialogueCooldown(6, Type.NUMBER, 2, 0, 3600),
 ShowIcon(7, Type.BOOLEAN, 1, 0, 1),
 RelatedPlayersOnly(7, Type.BOOLEAN, 0, 0, 1),
 Debug(7, Type.BOOLEAN, 1, 0, 1),
 // Append to preserve the IDs of existing editor controls and legacy options.
 StationaryMultiplier(0, Type.NUMBER, 0, 0, 1000),
 SneakingMultiplier(0, Type.NUMBER, 0, 0, 1000),
 WalkingMultiplier(0, Type.NUMBER, 1, 0, 1000),
 SprintingMultiplier(0, Type.NUMBER, 4, 0, 1000),
 IgnoreFriendlyPlayers(4, Type.BOOLEAN, 0, 0, 1),
 IgnoreNeutralPlayers(4, Type.BOOLEAN, 0, 0, 1),
 IgnoreThrownItemSounds(4, Type.BOOLEAN, 1, 0, 1);
 public final int group; public final Type type; public final double fallback,min,max; public final String[] choices;
 Option(int group, Type type, double fallback,double min,double max,String... choices) {this.group=group;this.type=type;this.fallback=fallback;this.min=min;this.max=max;this.choices=choices;}
 /** Retained enum positions allow reading old packets; file-only options ignore legacy NPC values. */
 public boolean isGlobal() { return group == 1 || group == 2 || this == Debug; }
 public String globalCategory() { return this == Debug ? "debug" : "hearing"; }
 public String globalKey() { return this == Debug ? "hearing" : Character.toLowerCase(name().charAt(0)) + name().substring(1); }
 public double validate(double value) { if (!Double.isFinite(value)||value<min||value>max||type!=Type.NUMBER&&value!=Math.rint(value)) throw new IllegalArgumentException(name()+" outside "+min+".."+max);return value; }
 }
 private final NBTTagCompound data;
 public final HearingFilters filters;
 public HearingSettings(NBTTagCompound tag) { data=new NBTTagCompound(); for(Option o:Option.values()) { if(o.isGlobal())continue; double v=tag.hasKey(o.name(),99)?tag.getDouble(o.name()):o.fallback; if(!Double.isFinite(v)||v<o.min||v>o.max||o.type!=Type.NUMBER&&v!=Math.rint(v))v=o.fallback;data.setDouble(o.name(),v); } filters=HearingFilters.fromTag(tag);filters.write(data);data.setDouble(Option.IgnoreThrownItemSounds.name(),filters.presetState(SoundFilterPreset.THROWN,Collections.emptyList())==2?1:0); }
 private static final HearingSettings DEFAULTS=new HearingSettings(new NBTTagCompound());
 public static HearingSettings defaults(){return DEFAULTS;}
 public double number(Option o){return o.isGlobal()?GlobalConfig.hearing().number(o):data.getDouble(o.name());}
 public int choice(Option o){return (int)number(o);}
 public boolean flag(Option o){return number(o)!=0;}
 public NBTTagCompound toTag(){return data.copy();}
 public HearingSettings with(Option o,double v){if(o.isGlobal())throw new IllegalArgumentException(o.name()+" is global; edit "+o.globalCategory()+"."+o.globalKey()+" in config/cnpcstealth.cfg and restart the game/server");o.validate(v);if(o==Option.IgnoreThrownItemSounds)return withFilters(filters.withPreset(SoundFilterPreset.THROWN,v!=0,Collections.emptyList()));NBTTagCompound tag=toTag();tag.setDouble(o.name(),v);return new HearingSettings(tag);}
 public HearingSettings withIgnoredSoundEvents(String[] ids){return withFilters(filters.withManual(ids));}
 public HearingSettings withFilters(HearingFilters next){NBTTagCompound tag=toTag();next.write(tag);return new HearingSettings(tag);}
 public boolean same(HearingSettings other){return data.equals(other.data);}
 /** Presentation and dialogue edits preserve the current investigation. */
 public boolean sameAiSettings(HearingSettings other){for(Option o:Option.values())if(!o.isGlobal()&&o.group<6&&number(o)!=other.number(o))return false;return filters.same(other.filters);}
 public boolean accepts(String category){return GlobalConfig.hearing().accepts(category);}
}
