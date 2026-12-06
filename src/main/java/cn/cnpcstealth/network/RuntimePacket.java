package cn.cnpcstealth.network;

import cn.cnpcstealth.ai.StealthController;
import cn.cnpcstealth.config.HearingSettings;
import cn.cnpcstealth.config.StealthSettings;
import cn.cnpcstealth.hearing.HearingController;
import cn.cnpcstealth.hearing.HearingMemory;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/** Dynamic HUD/debug state. Static settings travel in StatePacket. */
public final class RuntimePacket {
    public int id, stage, hearingStage = -1;
    public String dimension = "minecraft:overworld";
    public UUID uuid, combatTarget;
    public double awareness, vigilanceRemaining, hearingSuspicion, hearingDecayDelay, hearingIntensity;
    public boolean vigilant, hearingInvestigating, hasHeardPosition;
    public double heardX, heardY, heardZ;
    public String hearingSource = "";

    public static RuntimePacket of(Mob npc) {
        return of(npc, StealthController.existingState(npc), StealthSettings.cached(npc).hearing);
    }

    public static RuntimePacket of(Mob npc, StealthController.State state, HearingSettings settings) {
        RuntimePacket p = new RuntimePacket();
        p.id = npc.getId(); p.uuid = npc.getUUID();
        p.dimension = npc.level().dimension().location().toString();
        if (state != null) {
            p.awareness = state.maximum; p.stage = state.stage;
            p.vigilant = state.vigilance.active(); p.vigilanceRemaining = state.vigilance.remainingSeconds();
        }
        if (npc.getTarget() instanceof Player player) p.combatTarget = player.getUUID();
        HearingController.Runtime hearing = HearingController.existingState(npc);
        if (hearing != null) {
            p.hearingSuspicion = hearing.memory.maximum(settings);
            p.hearingStage = hearing.memory.stage();
            net.minecraft.world.phys.Vec3 position = HearingController.position(hearing);
            p.hasHeardPosition = position != null;
            if (position != null) { p.heardX = position.x; p.heardY = position.y; p.heardZ = position.z; }
            p.hearingSource = hearing.memory.selectedId();
            p.hearingInvestigating = hearing.memory.investigating && !hearing.busy;
            HearingMemory.Entry selected = hearing.memory.selected();
            if (selected != null) {
                p.hearingIntensity = selected.intensity;
                p.hearingDecayDelay = Math.max(0, settings.number(HearingSettings.Option.DecayDelay)
                    - (npc.level().getGameTime() - selected.heard) / 20.0);
            }
        }
        return p;
    }

    public boolean matchesPhase(Mob npc, StealthController.State state) {
        HearingController.Runtime hearing = HearingController.existingState(npc);
        UUID target = npc.getTarget() instanceof Player player ? player.getUUID() : null;
        return stage == state.stage && vigilant == state.vigilance.active()
            && hearingStage == (hearing == null ? -1 : hearing.memory.stage())
            && hearingInvestigating == (hearing != null && hearing.memory.investigating && !hearing.busy)
            && Objects.equals(combatTarget, target);
    }

    public boolean sameState(RuntimePacket p) {
        return p != null && id == p.id && Objects.equals(uuid, p.uuid) && Objects.equals(dimension, p.dimension)
            && stage == p.stage && hearingStage == p.hearingStage && vigilant == p.vigilant
            && hearingInvestigating == p.hearingInvestigating && Objects.equals(combatTarget, p.combatTarget)
            && awareness == p.awareness && vigilanceRemaining == p.vigilanceRemaining
            && hearingSuspicion == p.hearingSuspicion && hearingDecayDelay == p.hearingDecayDelay
            && hearingIntensity == p.hearingIntensity && hasHeardPosition == p.hasHeardPosition
            && heardX == p.heardX && heardY == p.heardY && heardZ == p.heardZ
            && Objects.equals(hearingSource, p.hearingSource);
    }

    public void applyTo(StatePacket packet) {
        packet.awareness = awareness; packet.stage = stage; packet.combatTarget = combatTarget;
        packet.vigilant = vigilant; packet.vigilanceRemaining = vigilanceRemaining;
        packet.hearingSuspicion = hearingSuspicion; packet.hearingStage = hearingStage;
        packet.hearingDecayDelay = hearingDecayDelay; packet.hearingIntensity = hearingIntensity;
        packet.hearingInvestigating = hearingInvestigating; packet.hasHeardPosition = hasHeardPosition;
        packet.heardX = heardX; packet.heardY = heardY; packet.heardZ = heardZ; packet.hearingSource = hearingSource;
    }

    public void toBytes(FriendlyByteBuf b) {
        b.writeInt(id); b.writeUtf(dimension); b.writeLong(uuid.getMostSignificantBits()); b.writeLong(uuid.getLeastSignificantBits());
        b.writeDouble(awareness).writeByte(stage).writeBoolean(combatTarget != null);
        if (combatTarget != null) b.writeLong(combatTarget.getMostSignificantBits()).writeLong(combatTarget.getLeastSignificantBits());
        b.writeBoolean(vigilant).writeDouble(vigilanceRemaining).writeDouble(hearingSuspicion).writeByte(hearingStage)
            .writeDouble(hearingDecayDelay).writeDouble(hearingIntensity).writeBoolean(hearingInvestigating).writeBoolean(hasHeardPosition);
        if (hasHeardPosition) b.writeDouble(heardX).writeDouble(heardY).writeDouble(heardZ);
        b.writeUtf(hearingSource == null ? "" : hearingSource);
    }

    public void fromBytes(FriendlyByteBuf b) {
        id = b.readInt(); dimension = b.readUtf(); uuid = new UUID(b.readLong(), b.readLong());
        awareness = b.readDouble(); stage = b.readByte(); combatTarget = b.readBoolean() ? new UUID(b.readLong(), b.readLong()) : null;
        vigilant = b.readBoolean(); vigilanceRemaining = b.readDouble(); hearingSuspicion = b.readDouble(); hearingStage = b.readByte();
        hearingDecayDelay = b.readDouble(); hearingIntensity = b.readDouble(); hearingInvestigating = b.readBoolean(); hasHeardPosition = b.readBoolean();
        if (hasHeardPosition) { heardX = b.readDouble(); heardY = b.readDouble(); heardZ = b.readDouble(); }
        hearingSource = b.readUtf();
    }

    public static void handle(RuntimePacket packet, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> cn.cnpcstealth.StealthMod.proxy.receiveRuntime(packet));
        context.setPacketHandled(true);
    }
}
