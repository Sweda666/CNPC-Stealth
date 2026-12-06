package cn.cnpcstealth.api;

import cn.cnpcstealth.ai.StealthController;
import cn.cnpcstealth.config.StealthSettings;
import java.util.UUID;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.entity.player.EntityPlayer;
import noppes.npcs.api.entity.IEntity;
import noppes.npcs.entity.EntityNPCInterface;

/** Live server-side script handle; every successful setter commits immediately. */
public final class NpcStealth {
    // Instance fields are visible to Nashorn without importing a Java class.
    public final int UNAWARE = StealthAPI.UNAWARE, STAGE_ZERO = StealthAPI.STAGE_ZERO,
        STAGE_ONE = StealthAPI.STAGE_ONE, STAGE_TWO = StealthAPI.STAGE_TWO;
    public final int PRE_ALERT_NONE = StealthAPI.PRE_ALERT_NONE,
        PRE_ALERT_TURN_ONCE = StealthAPI.PRE_ALERT_TURN_ONCE,
        PRE_ALERT_TRACK_PLAYER = StealthAPI.PRE_ALERT_TRACK_PLAYER,
        PRE_ALERT_HOLD_DIRECTION = StealthAPI.PRE_ALERT_HOLD_DIRECTION;
    public final int SEARCH_LOOK_AROUND = StealthAPI.SEARCH_LOOK_AROUND,
        SEARCH_WANDER_AND_LOOK = StealthAPI.SEARCH_WANDER_AND_LOOK,
        SEARCH_NONE = StealthAPI.SEARCH_NONE, SEARCH_RANDOM = StealthAPI.SEARCH_RANDOM;
    public final int DETECTED_NONE = StealthAPI.DETECTED_NONE,
        DETECTED_CALL_COMPANIONS = StealthAPI.DETECTED_CALL_COMPANIONS;
    public final int LINE_ZERO_ENTER = StealthAPI.LINE_ZERO_ENTER, LINE_ZERO_EXIT = StealthAPI.LINE_ZERO_EXIT,
        LINE_ONE_ENTER = StealthAPI.LINE_ONE_ENTER, LINE_ONE_EXIT = StealthAPI.LINE_ONE_EXIT,
        LINE_TWO_ENTER = StealthAPI.LINE_TWO_ENTER;

    private final EntityNPCInterface npc;
    NpcStealth(EntityNPCInterface npc) { this.npc = npc; }

    private void checkThread() {
        if (npc.world == null || npc.world.isRemote || npc.getServer() == null
            || !npc.getServer().isCallingFromMinecraftThread())
            throw new IllegalStateException("Use the stealth API on the server main thread");
    }
    private StealthSettings settings() { checkThread(); return StealthSettings.validated(npc); }
    public StealthConfig getSettings() { return new StealthConfig(settings()); }
    public void setSettings(StealthConfig config) {
        checkThread();
        if (config == null) throw new IllegalArgumentException("Settings are required");
        StealthController.applySettings(npc, config.settings());
    }
    public void resetSettings() { setSettings(new StealthConfig()); }
    private void edit(Consumer<StealthConfig> edit) {
        StealthConfig config = getSettings();
        edit.accept(config);
        setSettings(config);
    }

    public boolean getEnabled() { return settings().enabled; }
    public boolean isEnabled() { return getEnabled(); }
    public void setEnabled(boolean value) { edit(config -> config.setEnabled(value)); }
    public boolean getIgnoreFriendlyPlayers() { return settings().ignoreFriendlyPlayers; }
    public boolean isIgnoreFriendlyPlayers() { return getIgnoreFriendlyPlayers(); }
    public void setIgnoreFriendlyPlayers(boolean value) { edit(config -> config.setIgnoreFriendlyPlayers(value)); }
    public boolean getIgnoreNeutralPlayers() { return settings().ignoreNeutralPlayers; }
    public boolean isIgnoreNeutralPlayers() { return getIgnoreNeutralPlayers(); }
    public void setIgnoreNeutralPlayers(boolean value) { edit(config -> config.setIgnoreNeutralPlayers(value)); }

    public double getDistance() { return settings().distance; }
    public void setDistance(double value) { edit(config -> config.setDistance(value)); }

    public double getAngle() { return settings().angle; }
    public void setAngle(double value) { edit(config -> config.setAngle(value)); }

    public double getSpeed() { return settings().speed; }
    public void setSpeed(double value) { edit(config -> config.setSpeed(value)); }

    public int getSearchBehavior() { return settings().searchBehavior.id; }
    public void setSearchBehavior(int value) { edit(config -> config.setSearchBehavior(value)); }

    public boolean getCallCompanionsOnSearch() { return settings().callCompanionsOnSearch; }
    public boolean isCallCompanionsOnSearch() { return getCallCompanionsOnSearch(); }
    public void setCallCompanionsOnSearch(boolean value) { edit(config -> config.setCallCompanionsOnSearch(value)); }
    public int getDetectedBehavior() { return settings().detectedBehavior.id; }
    public void setDetectedBehavior(int value) { edit(config -> config.setDetectedBehavior(value)); }
    public double getCompanionCallRadius() { return settings().companionCallRadius; }
    public void setCompanionCallRadius(double value) { edit(config -> config.setCompanionCallRadius(value)); }

    public boolean getVigilanceEnabled() { return settings().vigilance.enabled; }
    public boolean isVigilanceEnabled() { return getVigilanceEnabled(); }
    public void setVigilanceEnabled(boolean value) { edit(config -> config.setVigilanceEnabled(value)); }
    public int getVigilanceBehavior() { return settings().vigilance.behavior.id; }
    public void setVigilanceBehavior(int value) { edit(config -> config.setVigilanceBehavior(value)); }
    public boolean getVigilanceCallCompanions() { return settings().vigilance.callCompanions; }
    public boolean isVigilanceCallCompanions() { return getVigilanceCallCompanions(); }
    public void setVigilanceCallCompanions(boolean value) { edit(config -> config.setVigilanceCallCompanions(value)); }
    public double getVigilanceMultiplier() { return settings().vigilance.multiplier; }
    public void setVigilanceMultiplier(double value) { edit(config -> config.setVigilanceMultiplier(value)); }
    public double getVigilanceDuration() { return settings().vigilance.duration; }
    public void setVigilanceDuration(double value) { edit(config -> config.setVigilanceDuration(value)); }
    public double getVigilanceCooldown() { return settings().vigilance.cooldown; }
    public void setVigilanceCooldown(double value) { edit(config -> config.setVigilanceCooldown(value)); }
    public boolean isVigilant() { checkThread(); return StealthController.state(npc).vigilance.active(); }
    public double getVigilanceRemainingSeconds() { checkThread(); return StealthController.state(npc).vigilance.remainingSeconds(); }
    public String getVigilanceCorpseUUID() {
        checkThread();
        cn.cnpcstealth.ai.Vigilance vigilance = StealthController.state(npc).vigilance;
        return vigilance.active() && vigilance.corpse() != null ? vigilance.corpse().toString() : "";
    }

    public int getPreAlertBehavior() { return settings().preAlertBehavior.id; }
    public void setPreAlertBehavior(int value) { edit(config -> config.setPreAlertBehavior(value)); }

    public boolean getShowAwarenessIcon() { return settings().showAwarenessIcon; }
    public boolean isShowAwarenessIcon() { return getShowAwarenessIcon(); }
    public void setShowAwarenessIcon(boolean value) { edit(config -> config.setShowAwarenessIcon(value)); }

    public int getIconSize() { return settings().iconSize; }
    public void setIconSize(int value) { edit(config -> config.setIconSize(value)); }

    public int getIconOffset() { return settings().iconOffset; }
    public void setIconOffset(int value) { edit(config -> config.setIconOffset(value)); }

    public boolean getHideIconInCombat() { return settings().hideIconInCombat; }
    public boolean isHideIconInCombat() { return getHideIconInCombat(); }
    public void setHideIconInCombat(boolean value) { edit(config -> config.setHideIconInCombat(value)); }

    public int getAlertPoints() { return settings().alertPoints; }
    public void setAlertPoints(int value) { edit(config -> config.setAlertPoints(value)); }

    public int getDetectedPoints() { return settings().detectedPoints; }
    public void setDetectedPoints(int value) { edit(config -> config.setDetectedPoints(value)); }

    public double getStationaryMultiplier() { return settings().stationaryMultiplier; }
    public void setStationaryMultiplier(double value) { edit(config -> config.setStationaryMultiplier(value)); }

    public double getSneakingMultiplier() { return settings().sneakingMultiplier; }
    public void setSneakingMultiplier(double value) { edit(config -> config.setSneakingMultiplier(value)); }

    public double getWalkingMultiplier() { return settings().walkingMultiplier; }
    public void setWalkingMultiplier(double value) { edit(config -> config.setWalkingMultiplier(value)); }

    public double getSprintingMultiplier() { return settings().sprintingMultiplier; }
    public void setSprintingMultiplier(double value) { edit(config -> config.setSprintingMultiplier(value)); }

    public String getStageLine(int slot) { return getSettings().getStageLine(slot); }
    public String getStageSound(int slot) { return getSettings().getStageSound(slot); }
    public void setStageLine(int slot, String text) { edit(config -> config.setStageLine(slot, text)); }
    public void setStageSound(int slot, String sound) { edit(config -> config.setStageSound(slot, sound)); }
    public String[] getStageLines() { return getSettings().getStageLines(); }
    public String[] getStageSounds() { return getSettings().getStageSounds(); }
    public void setStageLines(String[] lines) { edit(config -> config.setStageLines(lines)); }
    public void setStageSounds(String[] sounds) { edit(config -> config.setStageSounds(sounds)); }

    public double getAwareness(Object player) {
        checkThread(); return StealthController.getAwareness(npc, playerId(player));
    }
    public int getStage(Object player) {
        checkThread(); return StealthController.getPlayerStage(npc, playerId(player));
    }
    public boolean isDetected(Object player) {
        checkThread(); return StealthController.isDetected(npc, playerId(player));
    }
    public double getMaximumAwareness() { checkThread(); return StealthController.state(npc).maximum; }
    /** Aggregate AI/HUD stage: calm is 0, investigation is 1, combat memory is 2. */
    public int getNpcStage() { checkThread(); return StealthController.state(npc).stage; }
    public void setAwareness(Object player, double value) {
        checkThread(); StealthController.setAwareness(npc, onlinePlayer(player), value);
    }
    public void addAwareness(Object player, double amount) {
        if (!Double.isFinite(amount)) throw new IllegalArgumentException("Amount must be finite");
        setAwareness(player, Math.max(0, getAwareness(player) + amount));
    }
    public void clearAwareness(Object player) {
        checkThread(); StealthController.clearPlayerAwareness(npc, playerId(player));
    }
    public void clearAllAwareness() { checkThread(); StealthController.clearAwareness(npc); }

    private UUID playerId(Object value) {
        if (value instanceof IEntity) value = ((IEntity<?>) value).getMCEntity();
        if (value instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) value;
            if (player.world != npc.world) throw new IllegalArgumentException("Player and NPC must be in the same world");
            return player.getUniqueID();
        }
        if (value instanceof UUID) return (UUID) value;
        if (value instanceof CharSequence) {
            String name = value.toString();
            try { return UUID.fromString(name); }
            catch (IllegalArgumentException ignored) {
                EntityPlayer player = npc.world.getPlayerEntityByName(name);
                if (player != null) return player.getUniqueID();
            }
        }
        throw new IllegalArgumentException("Use an IPlayer, EntityPlayer, UUID or online player name");
    }
    private EntityPlayer onlinePlayer(Object value) {
        EntityPlayer player = npc.world.getPlayerEntityByUUID(playerId(value));
        if (player == null || !player.isEntityAlive() || player.isSpectator() || player.capabilities.disableDamage)
            throw new IllegalArgumentException("Awareness writes require a living, vulnerable player in the NPC world");
        return player;
    }

    private void extra(cn.cnpcstealth.config.HearingSettings hearing,cn.cnpcstealth.config.DialogueSettings dialogues) {
        checkThread();StealthController.applySettings(npc,settings().withExtras(hearing,dialogues));
    }
    public double getHearingOption(String name){return settings().hearing.number(cn.cnpcstealth.config.HearingSettings.Option.valueOf(name));}
    public void setHearingOption(String name,double value){cn.cnpcstealth.config.HearingSettings.Option o=cn.cnpcstealth.config.HearingSettings.Option.valueOf(name);extra(settings().hearing.with(o,value),settings().dialogues);}
    public boolean getHearingEnabled(){return getHearingOption("Enabled") != 0;}
    public void setHearingEnabled(boolean value){setHearingOption("Enabled",value?1:0);}
    public double getHearingMaxDistance(){return getHearingOption("MaxDistance");}
    public void setHearingMaxDistance(double value){setHearingOption("MaxDistance",value);}
    public double getHearingRangeMultiplier(){return getHearingOption("RangeMultiplier");}
    public void setHearingRangeMultiplier(double value){setHearingOption("RangeMultiplier",value);}
    public double getHearingMinIntensity(){return getHearingOption("MinIntensity");}
    public void setHearingMinIntensity(double value){setHearingOption("MinIntensity",value);}
    public double getHearingBaseSuspicion(){return getHearingOption("BaseSuspicion");}
    public void setHearingBaseSuspicion(double value){setHearingOption("BaseSuspicion",value);}
    public double getHearingGainMultiplier(){return getHearingOption("GainMultiplier");}
    public void setHearingGainMultiplier(double value){setHearingOption("GainMultiplier",value);}
    public double getHearingStationaryMultiplier(){return getHearingOption("StationaryMultiplier");}
    public void setHearingStationaryMultiplier(double value){setHearingOption("StationaryMultiplier",value);}
    public double getHearingSneakingMultiplier(){return getHearingOption("SneakingMultiplier");}
    public void setHearingSneakingMultiplier(double value){setHearingOption("SneakingMultiplier",value);}
    public double getHearingWalkingMultiplier(){return getHearingOption("WalkingMultiplier");}
    public void setHearingWalkingMultiplier(double value){setHearingOption("WalkingMultiplier",value);}
    public double getHearingSprintingMultiplier(){return getHearingOption("SprintingMultiplier");}
    public void setHearingSprintingMultiplier(double value){setHearingOption("SprintingMultiplier",value);}
    public double getHearingInvestigationPoints(){return getHearingOption("InvestigationPoints");}
    public void setHearingInvestigationPoints(double value){setHearingOption("InvestigationPoints",value);}
    public double getHearingDecayDelay(){return getHearingOption("DecayDelay");}
    public void setHearingDecayDelay(double value){setHearingOption("DecayDelay",value);}
    public double getHearingDecayPerSecond(){return getHearingOption("DecayPerSecond");}
    public void setHearingDecayPerSecond(double value){setHearingOption("DecayPerSecond",value);}
    public boolean getHearingSumSources(){return getHearingOption("SumSources") != 0;}
    public void setHearingSumSources(boolean value){setHearingOption("SumSources",value?1:0);}
    public boolean getHearingSourceStep(){return getHearingOption("SourceStep") != 0;}
    public void setHearingSourceStep(boolean value){setHearingOption("SourceStep",value?1:0);}
    public boolean getHearingSourceSprint(){return getHearingOption("SourceSprint") != 0;}
    public void setHearingSourceSprint(boolean value){setHearingOption("SourceSprint",value?1:0);}
    public boolean getHearingSourceLanding(){return getHearingOption("SourceLanding") != 0;}
    public void setHearingSourceLanding(boolean value){setHearingOption("SourceLanding",value?1:0);}
    public boolean getHearingSourceSwim(){return getHearingOption("SourceSwim") != 0;}
    public void setHearingSourceSwim(boolean value){setHearingOption("SourceSwim",value?1:0);}
    public boolean getHearingSourceDoor(){return getHearingOption("SourceDoor") != 0;}
    public void setHearingSourceDoor(boolean value){setHearingOption("SourceDoor",value?1:0);}
    public boolean getHearingSourceBlock(){return getHearingOption("SourceBlock") != 0;}
    public void setHearingSourceBlock(boolean value){setHearingOption("SourceBlock",value?1:0);}
    public boolean getHearingSourceContainer(){return getHearingOption("SourceContainer") != 0;}
    public void setHearingSourceContainer(boolean value){setHearingOption("SourceContainer",value?1:0);}
    public boolean getHearingSourceMelee(){return getHearingOption("SourceMelee") != 0;}
    public void setHearingSourceMelee(boolean value){setHearingOption("SourceMelee",value?1:0);}
    public boolean getHearingSourceProjectile(){return getHearingOption("SourceProjectile") != 0;}
    public void setHearingSourceProjectile(boolean value){setHearingOption("SourceProjectile",value?1:0);}
    public boolean getHearingSourceExplosion(){return getHearingOption("SourceExplosion") != 0;}
    public void setHearingSourceExplosion(boolean value){setHearingOption("SourceExplosion",value?1:0);}
    public boolean getHearingSourceHurt(){return getHearingOption("SourceHurt") != 0;}
    public void setHearingSourceHurt(boolean value){setHearingOption("SourceHurt",value?1:0);}
    public boolean getHearingSourceDeath(){return getHearingOption("SourceDeath") != 0;}
    public void setHearingSourceDeath(boolean value){setHearingOption("SourceDeath",value?1:0);}
    public boolean getHearingSourceOther(){return getHearingOption("SourceOther") != 0;}
    public void setHearingSourceOther(boolean value){setHearingOption("SourceOther",value?1:0);}
    public boolean getHearingSourceDecoy(){return getHearingOption("SourceDecoy") != 0;}
    public void setHearingSourceDecoy(boolean value){setHearingOption("SourceDecoy",value?1:0);}
    public boolean getHearingOcclusion(){return getHearingOption("Occlusion") != 0;}
    public void setHearingOcclusion(boolean value){setHearingOption("Occlusion",value?1:0);}
    public double getHearingOcclusionMultiplier(){return getHearingOption("OcclusionMultiplier");}
    public void setHearingOcclusionMultiplier(double value){setHearingOption("OcclusionMultiplier",value);}
    public int getHearingPreReaction(){return (int)getHearingOption("PreReaction");}
    public void setHearingPreReaction(int value){setHearingOption("PreReaction",value);}
    public int getHearingInvestigationBehavior(){return (int)getHearingOption("InvestigationBehavior");}
    public void setHearingInvestigationBehavior(int value){setHearingOption("InvestigationBehavior",value);}
    public double getHearingListenSeconds(){return getHearingOption("ListenSeconds");}
    public void setHearingListenSeconds(double value){setHearingOption("ListenSeconds",value);}
    public int getHearingArrivalBehavior(){return (int)getHearingOption("ArrivalBehavior");}
    public void setHearingArrivalBehavior(int value){setHearingOption("ArrivalBehavior",value);}
    public double getHearingSearchSeconds(){return getHearingOption("SearchSeconds");}
    public void setHearingSearchSeconds(double value){setHearingOption("SearchSeconds",value);}
    public double getHearingPathTimeout(){return getHearingOption("PathTimeout");}
    public void setHearingPathTimeout(double value){setHearingOption("PathTimeout",value);}
    public double getHearingMaxInvestigationSeconds(){return getHearingOption("MaxInvestigationSeconds");}
    public void setHearingMaxInvestigationSeconds(double value){setHearingOption("MaxInvestigationSeconds",value);}
    public boolean getHearingHoldStage(){return getHearingOption("HoldStage") != 0;}
    public void setHearingHoldStage(boolean value){setHearingOption("HoldStage",value?1:0);}
    public boolean getHearingRefreshSearch(){return getHearingOption("RefreshSearch") != 0;}
    public void setHearingRefreshSearch(boolean value){setHearingOption("RefreshSearch",value?1:0);}
    public boolean getHearingReturnToOrigin(){return getHearingOption("ReturnToOrigin") != 0;}
    public void setHearingReturnToOrigin(boolean value){setHearingOption("ReturnToOrigin",value?1:0);}
    public int getHearingPathFailure(){return (int)getHearingOption("PathFailure");}
    public void setHearingPathFailure(int value){setHearingOption("PathFailure",value);}
    public int getHearingSwitchPolicy(){return (int)getHearingOption("SwitchPolicy");}
    public void setHearingSwitchPolicy(int value){setHearingOption("SwitchPolicy",value);}
    public double getHearingSwitchRatio(){return getHearingOption("SwitchRatio");}
    public void setHearingSwitchRatio(double value){setHearingOption("SwitchRatio",value);}
    public double getHearingSwitchInterval(){return getHearingOption("SwitchInterval");}
    public void setHearingSwitchInterval(double value){setHearingOption("SwitchInterval",value);}
    public double getHearingVisualMultiplier(){return getHearingOption("VisualMultiplier");}
    public void setHearingVisualMultiplier(double value){setHearingOption("VisualMultiplier",value);}
    public boolean getHearingHearPlayers(){return getHearingOption("HearPlayers") != 0;}
    public void setHearingHearPlayers(boolean value){setHearingOption("HearPlayers",value?1:0);}
    public boolean getHearingHearNpcs(){return getHearingOption("HearNpcs") != 0;}
    public void setHearingHearNpcs(boolean value){setHearingOption("HearNpcs",value?1:0);}
    public boolean getHearingHearOtherEntities(){return getHearingOption("HearOtherEntities") != 0;}
    public void setHearingHearOtherEntities(boolean value){setHearingOption("HearOtherEntities",value?1:0);}
    public boolean getHearingHearAnonymous(){return getHearingOption("HearAnonymous") != 0;}
    public void setHearingHearAnonymous(boolean value){setHearingOption("HearAnonymous",value?1:0);}
    public boolean getHearingIgnoreSelf(){return getHearingOption("IgnoreSelf") != 0;}
    public void setHearingIgnoreSelf(boolean value){setHearingOption("IgnoreSelf",value?1:0);}
    public boolean getHearingIgnoreFriendlySteps(){return getHearingOption("IgnoreFriendlySteps") != 0;}
    public void setHearingIgnoreFriendlySteps(boolean value){setHearingOption("IgnoreFriendlySteps",value?1:0);}
    public boolean getHearingHearFriendlyHurt(){return getHearingOption("HearFriendlyHurt") != 0;}
    public void setHearingHearFriendlyHurt(boolean value){setHearingOption("HearFriendlyHurt",value?1:0);}
    public boolean getHearingHearFriendlyDeath(){return getHearingOption("HearFriendlyDeath") != 0;}
    public void setHearingHearFriendlyDeath(boolean value){setHearingOption("HearFriendlyDeath",value?1:0);}
    public boolean getHearingIgnoreCreative(){return getHearingOption("IgnoreCreative") != 0;}
    public void setHearingIgnoreCreative(boolean value){setHearingOption("IgnoreCreative",value?1:0);}
    public boolean getHearingIgnoreFriendlyPlayers(){return getHearingOption("IgnoreFriendlyPlayers") != 0;}
    public boolean isHearingIgnoreFriendlyPlayers(){return getHearingIgnoreFriendlyPlayers();}
    public void setHearingIgnoreFriendlyPlayers(boolean value){setHearingOption("IgnoreFriendlyPlayers",value?1:0);}
    public boolean getHearingIgnoreNeutralPlayers(){return getHearingOption("IgnoreNeutralPlayers") != 0;}
    public boolean isHearingIgnoreNeutralPlayers(){return getHearingIgnoreNeutralPlayers();}
    public void setHearingIgnoreNeutralPlayers(boolean value){setHearingOption("IgnoreNeutralPlayers",value?1:0);}
    public boolean getHearingIgnoreThrownItemSounds(){return getHearingOption("IgnoreThrownItemSounds") != 0;}
    public boolean isHearingIgnoreThrownItemSounds(){return getHearingIgnoreThrownItemSounds();}
    public void setHearingIgnoreThrownItemSounds(boolean value){setHearingOption("IgnoreThrownItemSounds",value?1:0);}
    public String[] getHearingIgnoredSoundEvents(){return settings().hearing.filters.events();}
    public void setHearingIgnoredSoundEvents(String[] ids){
        checkThread();StealthSettings current=settings();
        extra(current.hearing.withIgnoredSoundEvents(ids),current.dialogues);
    }
    public void addHearingIgnoredSoundEvent(String id){
        checkThread();List<String> events=new ArrayList<>(Arrays.asList(getHearingIgnoredSoundEvents()));
        events.add(id);setHearingIgnoredSoundEvents(events.toArray(new String[0]));
    }
    public void removeHearingIgnoredSoundEvent(String id){
        checkThread();List<String> events=new ArrayList<>(Arrays.asList(getHearingIgnoredSoundEvents()));
        events.remove(id);setHearingIgnoredSoundEvents(events.toArray(new String[0]));
    }
    public String[] getHearingFilteredSoundEvents(){return settings().hearing.filters.allEvents();}
    public String[] getHearingSoundFilterPresets(){return settings().hearing.filters.presetIds();}
    public int getHearingSoundFilterPresetState(String id){
        return settings().hearing.filters.presetState(cn.cnpcstealth.config.SoundFilterPreset.of(id),
            cn.cnpcstealth.config.SoundFilterPreset.candidates());
    }
    public void setHearingSoundFilterPreset(String id,boolean enabled){
        checkThread();StealthSettings current=settings();
        extra(current.hearing.withFilters(current.hearing.filters.withPreset(cn.cnpcstealth.config.SoundFilterPreset.of(id),
            enabled,cn.cnpcstealth.config.SoundFilterPreset.candidates())),current.dialogues);
    }
    public void removeHearingFilteredSoundEvent(String id){
        checkThread();cn.cnpcstealth.config.HearingFilters.of(new String[]{id});
        StealthSettings current=settings();
        extra(current.hearing.withFilters(current.hearing.filters.without(java.util.Collections.singleton(id.trim()))),current.dialogues);
    }
    public boolean getHearingCallCompanions(){return getHearingOption("CallCompanions") != 0;}
    public void setHearingCallCompanions(boolean value){setHearingOption("CallCompanions",value?1:0);}
    public double getHearingCallRadius(){return getHearingOption("CallRadius");}
    public void setHearingCallRadius(double value){setHearingOption("CallRadius",value);}
    public int getHearingCallMode(){return (int)getHearingOption("CallMode");}
    public void setHearingCallMode(int value){setHearingOption("CallMode",value);}
    public double getHearingDialogueCooldown(){return getHearingOption("DialogueCooldown");}
    public void setHearingDialogueCooldown(double value){setHearingOption("DialogueCooldown",value);}
    public boolean getHearingShowIcon(){return getHearingOption("ShowIcon") != 0;}
    public void setHearingShowIcon(boolean value){setHearingOption("ShowIcon",value?1:0);}
    public boolean getHearingRelatedPlayersOnly(){return getHearingOption("RelatedPlayersOnly") != 0;}
    public void setHearingRelatedPlayersOnly(boolean value){setHearingOption("RelatedPlayersOnly",value?1:0);}
    public boolean getHearingDebug(){return getHearingOption("Debug") != 0;}
    public void setHearingDebug(boolean value){setHearingOption("Debug",value?1:0);}

    public String[] getDialogueActions(){return java.util.Arrays.stream(cn.cnpcstealth.config.DialogueSettings.Action.values()).map(cn.cnpcstealth.config.DialogueSettings.Action::id).toArray(String[]::new);}
    public String getDialogueLine(String action,int slot){return settings().dialogues.get(cn.cnpcstealth.config.DialogueSettings.Action.of(action),slot).text;}
    public String getDialogueSound(String action,int slot){return settings().dialogues.get(cn.cnpcstealth.config.DialogueSettings.Action.of(action),slot).sound;}
    public void setDialogue(String action,int slot,String text,String sound){
        checkThread();
        if(text!=null&&text.length()>256||sound!=null&&sound.length()>128)throw new IllegalArgumentException("Text max 256, sound max 128");
        cn.cnpcstealth.config.DialogueSettings.Action a=cn.cnpcstealth.config.DialogueSettings.Action.of(action);
        cn.cnpcstealth.config.DialogueSettings d=settings().dialogues.with(a,slot,text,sound);
        net.minecraft.nbt.NBTTagCompound tag=settings().withExtras(settings().hearing,d).toTag();
        if(a.ordinal()<5&&slot==0){tag.setString("Line"+a.ordinal(),text==null?"":text);tag.setString("Sound"+a.ordinal(),sound==null?"":sound);}
        StealthController.applySettings(npc,StealthSettings.fromTag(tag));
    }
    public void clearDialogue(String action){for(int i=0;i<8;i++)setDialogue(action,i,"","");}
    public static final class HearingSource {
        public final String sourceId,sound,category;public final double suspicion,x,y,z,volume;public final long lastHeardTick;
        HearingSource(cn.cnpcstealth.hearing.HearingMemory.Entry e){sourceId=e.noise.sourceId;sound=e.noise.sound;category=e.noise.category;suspicion=e.suspicion;x=e.noise.position.x;y=e.noise.position.y;z=e.noise.position.z;volume=e.noise.volume;lastHeardTick=e.heard;}
    }
    public HearingSource[] getHearingSources(){checkThread();return cn.cnpcstealth.hearing.HearingController.state(npc).memory.entries().stream().map(HearingSource::new).toArray(HearingSource[]::new);}
    public double getHearingSuspicion(){checkThread();return cn.cnpcstealth.hearing.HearingController.state(npc).memory.maximum(settings().hearing);}
    public double getHearingSuspicion(String sourceId){checkThread();return cn.cnpcstealth.hearing.HearingController.state(npc).memory.suspicion(sourceId);}
    public int getHearingStage(){checkThread();return cn.cnpcstealth.hearing.HearingController.stage(npc);}
    public double[] getLastHeardPosition(){checkThread();cn.cnpcstealth.hearing.Noise n=cn.cnpcstealth.hearing.HearingController.state(npc).lastHeard;return n==null?new double[0]:new double[]{n.position.x,n.position.y,n.position.z};}
    public boolean isHearingInvestigating(){checkThread();return cn.cnpcstealth.hearing.HearingController.investigating(npc);}
    public void setHearingSuspicion(String sourceId,double value){
        checkThread();cn.cnpcstealth.hearing.Noise previous=null;for(cn.cnpcstealth.hearing.HearingMemory.Entry e:cn.cnpcstealth.hearing.HearingController.state(npc).memory.entries())if(e.noise.sourceId.equals(sourceId))previous=e.noise;
        net.minecraft.util.math.Vec3d p=previous==null?npc.getPositionVector():previous.position;setHearingSuspicion(sourceId,value,p.x,p.y,p.z);
    }
    public void setHearingSuspicion(String sourceId,double value,double x,double y,double z){
        checkThread();if(!settings().enabled||!getHearingEnabled())throw new IllegalStateException("Enable stealth and hearing first");
        if(sourceId==null||sourceId.isEmpty()||sourceId.length()>128||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))throw new IllegalArgumentException("Valid sourceId and finite coordinates required");
        cn.cnpcstealth.hearing.HearingController.Runtime r=cn.cnpcstealth.hearing.HearingController.state(npc);
        cn.cnpcstealth.hearing.Noise n=new cn.cnpcstealth.hearing.Noise(null,sourceId,"cnpcstealth:script","decoy",new net.minecraft.util.math.Vec3d(x,y,z),1,npc.world.getTotalWorldTime());
        r.memory.set(n,value,settings().hearing);if(value>0)r.lastHeard=n;cn.cnpcstealth.hearing.HearingController.reconcile(npc);StealthController.syncNow(npc);
    }
    public void clearHearingSuspicion(String sourceId){checkThread();cn.cnpcstealth.hearing.HearingController.state(npc).memory.clear(sourceId,settings().hearing,"script");cn.cnpcstealth.hearing.HearingController.reconcile(npc);StealthController.syncNow(npc);}
    public void clearAllHearing(){checkThread();cn.cnpcstealth.hearing.HearingController.clear(npc,"script");StealthController.syncNow(npc);}
    public void emitNoise(double x,double y,double z,String category,double volume){
        checkThread();if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||!Double.isFinite(volume)||volume<=0)throw new IllegalArgumentException("Finite position and positive volume required");
        if(!java.util.Arrays.asList("step","sprint","landing","swim","door","block","container","melee","projectile","explosion","hurt","death","other","decoy").contains(category))throw new IllegalArgumentException("Unknown noise category");
        cn.cnpcstealth.hearing.HearingSystem.emit(npc.world,null,"script:"+npc.getUniqueID(),"cnpcstealth:script_"+category,category,new net.minecraft.util.math.Vec3d(x,y,z),volume);
    }
}
