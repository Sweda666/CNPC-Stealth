package cn.cnpcstealth.network;

import cn.cnpcstealth.ai.StealthController;
import cn.cnpcstealth.compat.CnpcBridge;
import cn.cnpcstealth.config.StealthSettings;
import cn.cnpcstealth.config.SearchBehavior;
import cn.cnpcstealth.config.DetectedBehavior;
import cn.cnpcstealth.config.PreAlertBehavior;
import cn.cnpcstealth.config.VigilanceSettings;
import cn.cnpcstealth.config.HearingSettings;
import cn.cnpcstealth.config.DialogueSettings;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.*;

public final class EditPacket implements IMessage {
    private int id;
    private UUID uuid;
    private boolean save, enabled;
    private boolean ignoreFriendlyPlayers, ignoreNeutralPlayers;
    private double distance, angle, speed;
    private double stationaryMultiplier = StealthSettings.DEFAULT_STATIONARY_MULTIPLIER;
    private double sneakingMultiplier = StealthSettings.DEFAULT_SNEAKING_MULTIPLIER;
    private double walkingMultiplier = StealthSettings.DEFAULT_WALKING_MULTIPLIER;
    private double sprintingMultiplier = StealthSettings.DEFAULT_SPRINTING_MULTIPLIER;
    private int searchBehavior, preAlertBehavior;
    private boolean showAwarenessIcon = true;
    private int iconSize = StealthSettings.DEFAULT_ICON_SIZE, iconOffset = StealthSettings.DEFAULT_ICON_OFFSET;
    private boolean hideIconInCombat = true;
    private boolean callCompanionsOnSearch;
    private int detectedBehavior;
    private double companionCallRadius = StealthSettings.DEFAULT_COMPANION_CALL_RADIUS;
    private VigilanceSettings vigilance = VigilanceSettings.defaults();
    private int alertPoints = StealthSettings.DEFAULT_ALERT_POINTS, detectedPoints = StealthSettings.DEFAULT_DETECTED_POINTS;
    private String[] stageLines = new String[StealthSettings.STAGE_LINE_COUNT];
    private String[] stageSounds = new String[StealthSettings.STAGE_LINE_COUNT];
    private HearingSettings hearing = HearingSettings.defaults();
    private DialogueSettings dialogues = new DialogueSettings(new net.minecraft.nbt.NBTTagCompound());
    public EditPacket() { }
    public EditPacket(Entity npc, StealthSettings settings) {
        id = npc.getEntityId(); uuid = npc.getUniqueID(); save = settings != null;
        if (save) {
            enabled = settings.enabled; distance = settings.distance; angle = settings.angle; speed = settings.speed;
            ignoreFriendlyPlayers = settings.ignoreFriendlyPlayers; ignoreNeutralPlayers = settings.ignoreNeutralPlayers;
            stationaryMultiplier = settings.stationaryMultiplier; sneakingMultiplier = settings.sneakingMultiplier;
            walkingMultiplier = settings.walkingMultiplier; sprintingMultiplier = settings.sprintingMultiplier;
            searchBehavior = settings.searchBehavior.id;
            callCompanionsOnSearch = settings.callCompanionsOnSearch;
            detectedBehavior = settings.detectedBehavior.id;
            companionCallRadius = settings.companionCallRadius;
            vigilance = settings.vigilance; hearing=settings.hearing; dialogues=settings.dialogues;
            showAwarenessIcon = settings.showAwarenessIcon;
            preAlertBehavior = settings.preAlertBehavior.id;
            iconSize = settings.iconSize; iconOffset = settings.iconOffset; hideIconInCombat = settings.hideIconInCombat;
            alertPoints = settings.alertPoints; detectedPoints = settings.detectedPoints;
            stageLines = settings.stageLines.clone(); stageSounds = settings.stageSounds.clone();
        }
    }
    public void fromBytes(ByteBuf b) {
        id = b.readInt(); uuid = new UUID(b.readLong(), b.readLong()); save = b.readBoolean();
        if (save) {
            enabled = b.readBoolean(); distance = b.readDouble(); angle = b.readDouble(); speed = b.readDouble();
            stationaryMultiplier = b.readDouble(); sneakingMultiplier = b.readDouble();
            walkingMultiplier = b.readDouble(); sprintingMultiplier = b.readDouble();
            searchBehavior = b.readUnsignedByte();
            callCompanionsOnSearch = b.readBoolean(); detectedBehavior = b.readUnsignedByte();
            companionCallRadius = b.readDouble();
            showAwarenessIcon = b.readBoolean();
            preAlertBehavior = b.readUnsignedByte();
            iconSize = b.readUnsignedByte(); iconOffset = b.readUnsignedByte(); hideIconInCombat = b.readBoolean();
            alertPoints = b.readInt(); detectedPoints = b.readInt();
            for (int i = 0; i < StealthSettings.STAGE_LINE_COUNT; i++) {
                stageLines[i] = ByteBufUtils.readUTF8String(b);
                stageSounds[i] = ByteBufUtils.readUTF8String(b);
            }
            vigilance = VigilanceSettings.fromBytes(b);
            net.minecraft.nbt.NBTTagCompound extra=ByteBufUtils.readTag(b);
            if(extra==null)throw new IllegalArgumentException("Missing hearing/dialogue settings");
            hearing=new HearingSettings(extra.getCompoundTag("Hearing")); dialogues=new DialogueSettings(extra.getCompoundTag("Dialogues"));
            ignoreFriendlyPlayers = extra.getBoolean("IgnoreFriendlyPlayers"); ignoreNeutralPlayers = extra.getBoolean("IgnoreNeutralPlayers");
        }
    }
    public void toBytes(ByteBuf b) {
        b.writeInt(id).writeLong(uuid.getMostSignificantBits()).writeLong(uuid.getLeastSignificantBits()).writeBoolean(save);
        if (save) b.writeBoolean(enabled).writeDouble(distance).writeDouble(angle).writeDouble(speed)
            .writeDouble(stationaryMultiplier).writeDouble(sneakingMultiplier)
            .writeDouble(walkingMultiplier).writeDouble(sprintingMultiplier)
            .writeByte(searchBehavior).writeBoolean(callCompanionsOnSearch).writeByte(detectedBehavior)
            .writeDouble(companionCallRadius)
            .writeBoolean(showAwarenessIcon).writeByte(preAlertBehavior)
            .writeByte(iconSize).writeByte(iconOffset).writeBoolean(hideIconInCombat)
            .writeInt(alertPoints).writeInt(detectedPoints);
        if (save) for (int i = 0; i < StealthSettings.STAGE_LINE_COUNT; i++) {
            ByteBufUtils.writeUTF8String(b, stageLines[i] == null ? "" : stageLines[i]);
            ByteBufUtils.writeUTF8String(b, stageSounds[i] == null ? "" : stageSounds[i]);
        }
        if (save) {
            vigilance.toBytes(b); net.minecraft.nbt.NBTTagCompound extra=new net.minecraft.nbt.NBTTagCompound();
            extra.setTag("Hearing",hearing.toTag()); extra.setTag("Dialogues",dialogues.toTag());
            extra.setBoolean("IgnoreFriendlyPlayers", ignoreFriendlyPlayers); extra.setBoolean("IgnoreNeutralPlayers", ignoreNeutralPlayers);
            ByteBufUtils.writeTag(b,extra);
        }
    }
    public static final class Handler implements IMessageHandler<EditPacket, IMessage> {
        public IMessage onMessage(EditPacket packet, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                Entity entity = player.world.getEntityByID(packet.id);
                if (!(entity instanceof EntityLiving) || !entity.getUniqueID().equals(packet.uuid) || !CnpcBridge.isNpc(entity)) return;
                EntityLiving npc = (EntityLiving) entity;
                boolean allowed = CnpcBridge.mayEdit(player, npc);
                if (allowed && packet.save) {
                    if (!Double.isFinite(packet.distance) || !Double.isFinite(packet.angle) || !Double.isFinite(packet.speed)) return;
                    StealthSettings next = new StealthSettings(packet.enabled, packet.distance, packet.angle, packet.speed,
                        SearchBehavior.fromId(packet.searchBehavior), packet.showAwarenessIcon,
                        PreAlertBehavior.fromId(packet.preAlertBehavior), packet.iconSize, packet.iconOffset, packet.hideIconInCombat,
                        packet.alertPoints, packet.detectedPoints, packet.stageLines, packet.stageSounds,
                        packet.stationaryMultiplier, packet.sneakingMultiplier,
                        packet.walkingMultiplier, packet.sprintingMultiplier, packet.callCompanionsOnSearch,
                        DetectedBehavior.fromId(packet.detectedBehavior), packet.companionCallRadius, packet.vigilance)
                        .withPlayerFilters(packet.ignoreFriendlyPlayers, packet.ignoreNeutralPlayers).withExtras(packet.hearing,packet.dialogues);
                    StealthController.applySettings(npc, next);
                }
                StealthNetwork.CHANNEL.sendTo(StatePacket.of(npc, true, allowed), player);
            });
            return null;
        }
    }
}
