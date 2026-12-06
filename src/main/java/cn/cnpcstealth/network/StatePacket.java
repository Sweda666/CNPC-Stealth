package cn.cnpcstealth.network;

import cn.cnpcstealth.StealthMod;
import cn.cnpcstealth.ai.StealthController;
import cn.cnpcstealth.config.StealthSettings;
import cn.cnpcstealth.config.SearchBehavior;
import cn.cnpcstealth.config.DetectedBehavior;
import cn.cnpcstealth.config.PreAlertBehavior;
import cn.cnpcstealth.config.VigilanceSettings;
import cn.cnpcstealth.config.HearingSettings;
import cn.cnpcstealth.config.DialogueSettings;
import net.minecraft.network.FriendlyByteBuf;
import java.util.UUID;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import cn.cnpcstealth.network.BufferIO;

public final class StatePacket {
    public int id, stage, searchBehavior, preAlertBehavior;
    public String dimension="minecraft:overworld";
    public UUID uuid;
    public UUID combatTarget;
    public boolean enabled, editor, editable;
    public boolean ignoreFriendlyPlayers, ignoreNeutralPlayers;
    public boolean showAwarenessIcon = true;
    public int iconSize = StealthSettings.DEFAULT_ICON_SIZE, iconOffset = StealthSettings.DEFAULT_ICON_OFFSET;
    public boolean hideIconInCombat = true;
    public boolean callCompanionsOnSearch;
    public int detectedBehavior;
    public double companionCallRadius = StealthSettings.DEFAULT_COMPANION_CALL_RADIUS;
    public VigilanceSettings vigilance = VigilanceSettings.defaults();
    public double hearingSuspicion,hearingDecayDelay,hearingIntensity;
    public boolean hearingInvestigating;
    public int hearingStage=-1;
    public double heardX,heardY,heardZ;
    public boolean hasHeardPosition;
    public String hearingSource="";
    public boolean vigilant;
    public double vigilanceRemaining;
    public int alertPoints = StealthSettings.DEFAULT_ALERT_POINTS, detectedPoints = StealthSettings.DEFAULT_DETECTED_POINTS;
    public String[] stageLines = new String[StealthSettings.STAGE_LINE_COUNT];
    public String[] stageSounds = new String[StealthSettings.STAGE_LINE_COUNT];
    public double distance, angle, speed, awareness;
    public double stationaryMultiplier = StealthSettings.DEFAULT_STATIONARY_MULTIPLIER;
    public double sneakingMultiplier = StealthSettings.DEFAULT_SNEAKING_MULTIPLIER;
    public double walkingMultiplier = StealthSettings.DEFAULT_WALKING_MULTIPLIER;
    public double sprintingMultiplier = StealthSettings.DEFAULT_SPRINTING_MULTIPLIER;
    public HearingSettings hearing = HearingSettings.defaults();
    public DialogueSettings dialogues = DialogueSettings.defaults();
    public StatePacket() { }
    public boolean isFighting(UUID viewer) { return viewer != null && viewer.equals(combatTarget); }
    public static StatePacket of(Mob npc, boolean editor, boolean editable) {
        StatePacket p = new StatePacket();
        StealthSettings settings = StealthSettings.cached(npc);
        StealthController.State s = StealthController.existingState(npc);
        p.id = npc.getId(); p.uuid = npc.getUUID(); p.dimension = npc.level().dimension().location().toString();
        p.enabled = settings.enabled; p.distance = settings.distance; p.angle = settings.angle; p.speed = settings.speed;
        p.ignoreFriendlyPlayers = settings.ignoreFriendlyPlayers; p.ignoreNeutralPlayers = settings.ignoreNeutralPlayers;
        p.stationaryMultiplier = settings.stationaryMultiplier; p.sneakingMultiplier = settings.sneakingMultiplier;
        p.walkingMultiplier = settings.walkingMultiplier; p.sprintingMultiplier = settings.sprintingMultiplier;
        p.searchBehavior = settings.searchBehavior.id;
        p.callCompanionsOnSearch = settings.callCompanionsOnSearch;
        p.detectedBehavior = settings.detectedBehavior.id;
        p.companionCallRadius = settings.companionCallRadius;
        p.vigilance = settings.vigilance; p.hearing=settings.hearing; if(editor)p.dialogues=settings.dialogues;
        cn.cnpcstealth.hearing.HearingController.Runtime h=cn.cnpcstealth.hearing.HearingController.existingState(npc);
        p.hearingSuspicion=h==null?0:h.memory.maximum(settings.hearing);p.hearingStage=h==null?-1:h.memory.stage();
        net.minecraft.world.phys.Vec3 hp=h==null?null:cn.cnpcstealth.hearing.HearingController.position(h);
        p.hasHeardPosition=hp!=null;if(hp!=null){p.heardX=hp.x;p.heardY=hp.y;p.heardZ=hp.z;}
        p.hearingSource=h==null?"":h.memory.selectedId();p.hearingInvestigating=h!=null&&cn.cnpcstealth.hearing.HearingController.investigating(npc);
        cn.cnpcstealth.hearing.HearingMemory.Entry selected=h==null?null:h.memory.selected();
        if(selected!=null){p.hearingIntensity=selected.intensity;p.hearingDecayDelay=Math.max(0,settings.hearing.number(cn.cnpcstealth.config.HearingSettings.Option.DecayDelay)-(npc.level().getGameTime()-selected.heard)/20.0);}
        p.vigilant = s!=null&&s.vigilance.active(); p.vigilanceRemaining = s==null?0:s.vigilance.remainingSeconds();
        p.showAwarenessIcon = settings.showAwarenessIcon;
        p.preAlertBehavior = settings.preAlertBehavior.id;
        p.iconSize = settings.iconSize; p.iconOffset = settings.iconOffset; p.hideIconInCombat = settings.hideIconInCombat;
        p.alertPoints = settings.alertPoints; p.detectedPoints = settings.detectedPoints;
        if (editor) { p.stageLines = settings.stageLines.clone(); p.stageSounds = settings.stageSounds.clone(); }
        if (npc.getTarget() instanceof Player) p.combatTarget = npc.getTarget().getUUID();
        p.awareness = s==null?0:s.maximum; p.stage = s==null?0:s.stage; p.editor = editor; p.editable = editable;
        return p;
    }
    public StealthSettings settings() {
        return new StealthSettings(enabled, distance, angle, speed, SearchBehavior.fromId(searchBehavior), showAwarenessIcon,
            PreAlertBehavior.fromId(preAlertBehavior), iconSize, iconOffset, hideIconInCombat,
            alertPoints, detectedPoints, stageLines, stageSounds,
            stationaryMultiplier, sneakingMultiplier, walkingMultiplier, sprintingMultiplier,
            callCompanionsOnSearch, DetectedBehavior.fromId(detectedBehavior), companionCallRadius, vigilance)
            .withPlayerFilters(ignoreFriendlyPlayers, ignoreNeutralPlayers).withExtras(hearing,dialogues);
    }
    public void fromBytes(FriendlyByteBuf b) {
        id = b.readInt(); dimension = b.readUtf(); uuid = new UUID(b.readLong(), b.readLong());
        enabled = b.readBoolean(); distance = b.readDouble(); angle = b.readDouble(); speed = b.readDouble();
        stationaryMultiplier = b.readDouble(); sneakingMultiplier = b.readDouble();
        walkingMultiplier = b.readDouble(); sprintingMultiplier = b.readDouble();
        awareness = b.readDouble(); stage = b.readByte(); editor = b.readBoolean(); editable = b.readBoolean();
        searchBehavior = b.readUnsignedByte();
        callCompanionsOnSearch = b.readBoolean(); detectedBehavior = b.readUnsignedByte();
        companionCallRadius = b.readDouble();
        showAwarenessIcon = b.readBoolean();
        preAlertBehavior = b.readUnsignedByte();
        iconSize = b.readUnsignedByte(); iconOffset = b.readUnsignedByte(); hideIconInCombat = b.readBoolean();
        alertPoints = b.readInt(); detectedPoints = b.readInt();
        if (editor) for (int i = 0; i < StealthSettings.STAGE_LINE_COUNT; i++) {
            stageLines[i] = BufferIO.readUTF8String(b);
            stageSounds[i] = BufferIO.readUTF8String(b);
        }
        combatTarget = b.readBoolean() ? new UUID(b.readLong(), b.readLong()) : null;
        vigilance = VigilanceSettings.fromBytes(b);
        vigilant = b.readBoolean(); vigilanceRemaining = b.readDouble();
        hearingSuspicion=b.readDouble();hearingStage=b.readByte();hasHeardPosition=b.readBoolean();
        if(hasHeardPosition){heardX=b.readDouble();heardY=b.readDouble();heardZ=b.readDouble();}
        hearingSource=BufferIO.readUTF8String(b);hearingDecayDelay=b.readDouble();hearingIntensity=b.readDouble();hearingInvestigating=b.readBoolean();
        net.minecraft.nbt.CompoundTag extra=BufferIO.readTag(b);if(extra==null)throw new IllegalArgumentException("Missing hearing settings");
        hearing=new HearingSettings(extra.getCompound("Hearing"));if(editor)dialogues=new DialogueSettings(extra.getCompound("Dialogues"));
        ignoreFriendlyPlayers = extra.getBoolean("IgnoreFriendlyPlayers"); ignoreNeutralPlayers = extra.getBoolean("IgnoreNeutralPlayers");
    }
    public void toBytes(FriendlyByteBuf b) {
        b.writeInt(id); b.writeUtf(dimension); b.writeLong(uuid.getMostSignificantBits()).writeLong(uuid.getLeastSignificantBits());
        b.writeBoolean(enabled).writeDouble(distance).writeDouble(angle).writeDouble(speed)
            .writeDouble(stationaryMultiplier).writeDouble(sneakingMultiplier)
            .writeDouble(walkingMultiplier).writeDouble(sprintingMultiplier);
        b.writeDouble(awareness).writeByte(stage).writeBoolean(editor).writeBoolean(editable);
        b.writeByte(searchBehavior).writeBoolean(callCompanionsOnSearch).writeByte(detectedBehavior).writeDouble(companionCallRadius);
        b.writeBoolean(showAwarenessIcon);
        b.writeByte(preAlertBehavior);
        b.writeByte(iconSize).writeByte(iconOffset).writeBoolean(hideIconInCombat);
        b.writeInt(alertPoints).writeInt(detectedPoints);
        if (editor) for (int i = 0; i < StealthSettings.STAGE_LINE_COUNT; i++) {
            BufferIO.writeUTF8String(b, stageLines[i] == null ? "" : stageLines[i]);
            BufferIO.writeUTF8String(b, stageSounds[i] == null ? "" : stageSounds[i]);
        }
        b.writeBoolean(combatTarget != null);
        if (combatTarget != null) b.writeLong(combatTarget.getMostSignificantBits()).writeLong(combatTarget.getLeastSignificantBits());
        vigilance.toBytes(b);
        b.writeBoolean(vigilant).writeDouble(vigilanceRemaining);
        b.writeDouble(hearingSuspicion).writeByte(hearingStage).writeBoolean(hasHeardPosition);
        if(hasHeardPosition)b.writeDouble(heardX).writeDouble(heardY).writeDouble(heardZ);
        BufferIO.writeUTF8String(b,hearingSource);b.writeDouble(hearingDecayDelay).writeDouble(hearingIntensity).writeBoolean(hearingInvestigating);net.minecraft.nbt.CompoundTag extra=new net.minecraft.nbt.CompoundTag();extra.put("Hearing",hearing.toTag());if(editor)extra.put("Dialogues",dialogues.toTag());
        extra.putBoolean("IgnoreFriendlyPlayers", ignoreFriendlyPlayers); extra.putBoolean("IgnoreNeutralPlayers", ignoreNeutralPlayers);
        BufferIO.writeTag(b,extra);
    }
    public static void handle(StatePacket p, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> supplier){
        var ctx=supplier.get();ctx.enqueueWork(()->StealthMod.proxy.receiveState(p));ctx.setPacketHandled(true);
    }
}
