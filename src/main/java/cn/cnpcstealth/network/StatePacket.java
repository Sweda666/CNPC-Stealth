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
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.common.network.ByteBufUtils;

public final class StatePacket implements IMessage {
    public int id, dimension, stage, searchBehavior, preAlertBehavior;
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
    public DialogueSettings dialogues = new DialogueSettings(new net.minecraft.nbt.NBTTagCompound());
    public StatePacket() { }
    public boolean isFighting(UUID viewer) { return viewer != null && viewer.equals(combatTarget); }
    public static StatePacket of(EntityLiving npc, boolean editor, boolean editable) {
        StatePacket p = new StatePacket();
        StealthSettings settings = StealthSettings.read(npc);
        StealthController.State s = StealthController.state(npc);
        p.id = npc.getEntityId(); p.uuid = npc.getUniqueID(); p.dimension = npc.dimension;
        p.enabled = settings.enabled; p.distance = settings.distance; p.angle = settings.angle; p.speed = settings.speed;
        p.ignoreFriendlyPlayers = settings.ignoreFriendlyPlayers; p.ignoreNeutralPlayers = settings.ignoreNeutralPlayers;
        p.stationaryMultiplier = settings.stationaryMultiplier; p.sneakingMultiplier = settings.sneakingMultiplier;
        p.walkingMultiplier = settings.walkingMultiplier; p.sprintingMultiplier = settings.sprintingMultiplier;
        p.searchBehavior = settings.searchBehavior.id;
        p.callCompanionsOnSearch = settings.callCompanionsOnSearch;
        p.detectedBehavior = settings.detectedBehavior.id;
        p.companionCallRadius = settings.companionCallRadius;
        p.vigilance = settings.vigilance; p.hearing=settings.hearing; if(editor)p.dialogues=settings.dialogues;
        cn.cnpcstealth.hearing.HearingController.Runtime h=cn.cnpcstealth.hearing.HearingController.state(npc);
        p.hearingSuspicion=h.memory.maximum(settings.hearing);p.hearingStage=h.memory.stage();
        net.minecraft.util.math.Vec3d hp=cn.cnpcstealth.hearing.HearingController.position(npc);
        p.hasHeardPosition=hp!=null;if(hp!=null){p.heardX=hp.x;p.heardY=hp.y;p.heardZ=hp.z;}
        p.hearingSource=h.memory.selectedId();p.hearingInvestigating=cn.cnpcstealth.hearing.HearingController.investigating(npc);
        cn.cnpcstealth.hearing.HearingMemory.Entry selected=h.memory.selected();
        if(selected!=null){p.hearingIntensity=selected.intensity;p.hearingDecayDelay=Math.max(0,settings.hearing.number(cn.cnpcstealth.config.HearingSettings.Option.DecayDelay)-(npc.world.getTotalWorldTime()-selected.heard)/20.0);}
        p.vigilant = s.vigilance.active(); p.vigilanceRemaining = s.vigilance.remainingSeconds();
        p.showAwarenessIcon = settings.showAwarenessIcon;
        p.preAlertBehavior = settings.preAlertBehavior.id;
        p.iconSize = settings.iconSize; p.iconOffset = settings.iconOffset; p.hideIconInCombat = settings.hideIconInCombat;
        p.alertPoints = settings.alertPoints; p.detectedPoints = settings.detectedPoints;
        if (editor) { p.stageLines = settings.stageLines.clone(); p.stageSounds = settings.stageSounds.clone(); }
        if (npc.getAttackTarget() instanceof EntityPlayer) p.combatTarget = npc.getAttackTarget().getUniqueID();
        p.awareness = s.maximum; p.stage = s.stage; p.editor = editor; p.editable = editable;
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
    public void fromBytes(ByteBuf b) {
        id = b.readInt(); dimension = b.readInt(); uuid = new UUID(b.readLong(), b.readLong());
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
            stageLines[i] = ByteBufUtils.readUTF8String(b);
            stageSounds[i] = ByteBufUtils.readUTF8String(b);
        }
        combatTarget = b.readBoolean() ? new UUID(b.readLong(), b.readLong()) : null;
        vigilance = VigilanceSettings.fromBytes(b);
        vigilant = b.readBoolean(); vigilanceRemaining = b.readDouble();
        hearingSuspicion=b.readDouble();hearingStage=b.readByte();hasHeardPosition=b.readBoolean();
        if(hasHeardPosition){heardX=b.readDouble();heardY=b.readDouble();heardZ=b.readDouble();}
        hearingSource=ByteBufUtils.readUTF8String(b);hearingDecayDelay=b.readDouble();hearingIntensity=b.readDouble();hearingInvestigating=b.readBoolean();
        net.minecraft.nbt.NBTTagCompound extra=ByteBufUtils.readTag(b);if(extra==null)throw new IllegalArgumentException("Missing hearing settings");
        hearing=new HearingSettings(extra.getCompoundTag("Hearing"));if(editor)dialogues=new DialogueSettings(extra.getCompoundTag("Dialogues"));
        ignoreFriendlyPlayers = extra.getBoolean("IgnoreFriendlyPlayers"); ignoreNeutralPlayers = extra.getBoolean("IgnoreNeutralPlayers");
    }
    public void toBytes(ByteBuf b) {
        b.writeInt(id).writeInt(dimension).writeLong(uuid.getMostSignificantBits()).writeLong(uuid.getLeastSignificantBits());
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
            ByteBufUtils.writeUTF8String(b, stageLines[i] == null ? "" : stageLines[i]);
            ByteBufUtils.writeUTF8String(b, stageSounds[i] == null ? "" : stageSounds[i]);
        }
        b.writeBoolean(combatTarget != null);
        if (combatTarget != null) b.writeLong(combatTarget.getMostSignificantBits()).writeLong(combatTarget.getLeastSignificantBits());
        vigilance.toBytes(b);
        b.writeBoolean(vigilant).writeDouble(vigilanceRemaining);
        b.writeDouble(hearingSuspicion).writeByte(hearingStage).writeBoolean(hasHeardPosition);
        if(hasHeardPosition)b.writeDouble(heardX).writeDouble(heardY).writeDouble(heardZ);
        ByteBufUtils.writeUTF8String(b,hearingSource);b.writeDouble(hearingDecayDelay).writeDouble(hearingIntensity).writeBoolean(hearingInvestigating);net.minecraft.nbt.NBTTagCompound extra=new net.minecraft.nbt.NBTTagCompound();extra.setTag("Hearing",hearing.toTag());if(editor)extra.setTag("Dialogues",dialogues.toTag());
        extra.setBoolean("IgnoreFriendlyPlayers", ignoreFriendlyPlayers); extra.setBoolean("IgnoreNeutralPlayers", ignoreNeutralPlayers);
        ByteBufUtils.writeTag(b,extra);
    }
    public static final class Handler implements IMessageHandler<StatePacket, IMessage> {
        public IMessage onMessage(StatePacket p, MessageContext ctx) { StealthMod.proxy.receiveState(p); return null; }
    }
}
