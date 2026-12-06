package cn.cnpcstealth.network;

import cn.cnpcstealth.StealthMod;
import cn.cnpcstealth.ai.StealthController;
import cn.cnpcstealth.config.HearingSettings;
import cn.cnpcstealth.config.StealthSettings;
import cn.cnpcstealth.hearing.HearingController;
import cn.cnpcstealth.hearing.HearingMemory;
import io.netty.buffer.ByteBuf;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Dynamic HUD/debug state; settings travel separately on tracking, edits and heartbeat. */
public final class RuntimePacket implements IMessage {
    public int id, dimension, stage, hearingStage = -1;
    public UUID uuid, combatTarget;
    public double awareness, vigilanceRemaining, hearingSuspicion, hearingDecayDelay, hearingIntensity;
    public boolean vigilant, hearingInvestigating, hasHeardPosition;
    public double heardX, heardY, heardZ;
    public String hearingSource = "";

    public static RuntimePacket of(EntityLiving npc) {
        RuntimePacket p = new RuntimePacket();
        p.id = npc.getEntityId(); p.dimension = npc.dimension; p.uuid = npc.getUniqueID();
        StealthController.State s = StealthController.existingState(npc);
        if (s != null) {
            p.awareness = s.maximum; p.stage = s.stage;
            p.vigilant = s.vigilance.active(); p.vigilanceRemaining = s.vigilance.remainingSeconds();
        }
        if (npc.getAttackTarget() instanceof EntityPlayer) p.combatTarget = npc.getAttackTarget().getUniqueID();
        HearingController.Runtime h = HearingController.existingState(npc);
        if (h != null) {
            HearingSettings settings = StealthSettings.cached(npc).hearing;
            p.hearingSuspicion = h.memory.maximum(settings); p.hearingStage = h.memory.stage();
            Vec3d position = HearingController.position(npc);
            p.hasHeardPosition = position != null;
            if (position != null) { p.heardX = position.x; p.heardY = position.y; p.heardZ = position.z; }
            p.hearingSource = h.memory.selectedId(); p.hearingInvestigating = h.memory.investigating && !h.busy;
            HearingMemory.Entry selected = h.memory.selected();
            if (selected != null) {
                p.hearingIntensity = selected.intensity;
                p.hearingDecayDelay = Math.max(0, settings.number(HearingSettings.Option.DecayDelay)
                    - (npc.world.getTotalWorldTime() - selected.heard) / 20.0);
            }
        }
        return p;
    }

    public boolean samePhase(RuntimePacket p) {
        return p != null && stage == p.stage && hearingStage == p.hearingStage && vigilant == p.vigilant
            && hearingInvestigating == p.hearingInvestigating && Objects.equals(combatTarget, p.combatTarget);
    }
    public boolean sameState(RuntimePacket p) {
        return samePhase(p) && id == p.id && dimension == p.dimension && Objects.equals(uuid,p.uuid)
            && awareness == p.awareness && vigilanceRemaining == p.vigilanceRemaining
            && hearingSuspicion == p.hearingSuspicion && hearingDecayDelay == p.hearingDecayDelay
            && hearingIntensity == p.hearingIntensity && hasHeardPosition == p.hasHeardPosition
            && heardX == p.heardX && heardY == p.heardY && heardZ == p.heardZ
            && hearingSource.equals(p.hearingSource);
    }
    public void applyTo(StatePacket p) {
        p.awareness=awareness; p.stage=stage; p.combatTarget=combatTarget;
        p.vigilant=vigilant; p.vigilanceRemaining=vigilanceRemaining;
        p.hearingSuspicion=hearingSuspicion; p.hearingStage=hearingStage;
        p.hearingDecayDelay=hearingDecayDelay; p.hearingIntensity=hearingIntensity;
        p.hearingInvestigating=hearingInvestigating; p.hasHeardPosition=hasHeardPosition;
        p.heardX=heardX; p.heardY=heardY; p.heardZ=heardZ; p.hearingSource=hearingSource;
    }
    @Override public void toBytes(ByteBuf b) {
        b.writeInt(id).writeInt(dimension).writeLong(uuid.getMostSignificantBits()).writeLong(uuid.getLeastSignificantBits());
        b.writeDouble(awareness).writeByte(stage).writeBoolean(combatTarget!=null);
        if(combatTarget!=null)b.writeLong(combatTarget.getMostSignificantBits()).writeLong(combatTarget.getLeastSignificantBits());
        b.writeBoolean(vigilant).writeDouble(vigilanceRemaining).writeDouble(hearingSuspicion).writeByte(hearingStage)
            .writeDouble(hearingDecayDelay).writeDouble(hearingIntensity).writeBoolean(hearingInvestigating).writeBoolean(hasHeardPosition);
        if(hasHeardPosition)b.writeDouble(heardX).writeDouble(heardY).writeDouble(heardZ);
        ByteBufUtils.writeUTF8String(b,hearingSource);
    }
    @Override public void fromBytes(ByteBuf b) {
        id=b.readInt(); dimension=b.readInt(); uuid=new UUID(b.readLong(),b.readLong());
        awareness=b.readDouble(); stage=b.readByte(); combatTarget=b.readBoolean()?new UUID(b.readLong(),b.readLong()):null;
        vigilant=b.readBoolean(); vigilanceRemaining=b.readDouble(); hearingSuspicion=b.readDouble(); hearingStage=b.readByte();
        hearingDecayDelay=b.readDouble(); hearingIntensity=b.readDouble(); hearingInvestigating=b.readBoolean(); hasHeardPosition=b.readBoolean();
        if(hasHeardPosition){heardX=b.readDouble();heardY=b.readDouble();heardZ=b.readDouble();}
        hearingSource=ByteBufUtils.readUTF8String(b);
    }
    public static final class Handler implements IMessageHandler<RuntimePacket,IMessage> {
        @Override public IMessage onMessage(RuntimePacket packet,MessageContext ctx) { StealthMod.proxy.receiveRuntime(packet); return null; }
    }
}
