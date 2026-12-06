package cn.cnpcstealth.ai;

import cn.cnpcstealth.compat.CnpcBridge;
import cn.cnpcstealth.compat.StealthScriptHooks;
import cn.cnpcstealth.config.StealthSettings;
import cn.cnpcstealth.config.SearchBehavior;
import cn.cnpcstealth.config.DetectedBehavior;
import cn.cnpcstealth.network.StatePacket;
import cn.cnpcstealth.network.RuntimePacket;
import cn.cnpcstealth.network.StateSync;
import cn.cnpcstealth.network.StealthNetwork;
import java.util.*;
import java.lang.ref.WeakReference;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathPoint;
import noppes.npcs.controllers.data.Line;
import noppes.npcs.entity.EntityNPCInterface;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class StealthController {
    private static void say(EntityLiving npc, cn.cnpcstealth.config.DialogueSettings.Action action) { StealthDialogue.say(npc,action); }
    private static final Map<EntityLiving, State> STATES = new WeakHashMap<>();

    public static final class Memory {
        public final Awareness awareness = new Awareness();
        double x, y, z;
        boolean sampled;
        boolean visible;
        int scriptStage = AwarenessStages.UNAWARE;
        boolean detectionShared;
    }
    public static final class State {
        final Map<UUID, Memory> players = new HashMap<>();
        public final Vigilance vigilance = new Vigilance();
        final Deque<PendingVigilance> vigilanceEvents = new ArrayDeque<>();
        InvestigationPlan investigation;
        InvestigationPlan vigilanceInvestigation;
        final VisualAttention attention = new VisualAttention();
        final PreAlertReaction preAlert = new PreAlertReaction();
        final StageTransition dialogue = new StageTransition();
        WeakReference<InvestigationAI> task = new WeakReference<>(null);
        WeakReference<AttentionAI> lookTask = new WeakReference<>(null);
        public double maximum;
        public int stage;
        final Deque<PendingStage> events = new ArrayDeque<>();
        final List<LivingDamageEvent> pendingDamage = new ArrayList<>();
        boolean changingTarget;
        final StateSync sync = new StateSync();
    }
    private static final class PendingStage {
        final UUID player;
        final int from, to;
        final double before, after;
        final String reason;
        PendingStage(UUID player, int from, int to, double before, double after, String reason) {
            this.player = player; this.from = from; this.to = to;
            this.before = before; this.after = after; this.reason = reason;
        }
    }
    private static final class PendingVigilance {
        final UUID corpse;
        final Vec3d position;
        final boolean entering;
        final double remaining;
        final String reason;
        PendingVigilance(Vigilance vigilance, boolean entering, String reason) {
            corpse = vigilance.corpse(); position = vigilance.position(); this.entering = entering;
            remaining = vigilance.remainingSeconds(); this.reason = reason;
        }
    }
    public static State state(EntityLiving npc) { return STATES.computeIfAbsent(npc, e -> new State()); }
    public static State existingState(EntityLiving npc) { return STATES.get(npc); }
    private static boolean filtersPlayer(EntityLiving npc, EntityPlayer player, StealthSettings settings) {
        return settings.enabled && CnpcBridge.filtersPlayer(npc, player,
            settings.ignoreFriendlyPlayers, settings.ignoreNeutralPlayers);
    }
    public static void reset(EntityLiving npc) {
        reset(npc, "reset");
    }
    public static void reset(EntityLiving npc, String reason) {
        State s = state(npc);
        cn.cnpcstealth.hearing.HearingController.clear(npc, reason);
        StealthDialogue.clear(npc);
        if (s.vigilance.active()) s.vigilanceEvents.addLast(new PendingVigilance(s.vigilance, false, reason));
        s.vigilance.clear();
        s.vigilanceInvestigation = null;
        for (Map.Entry<UUID, Memory> entry : s.players.entrySet()) {
            Memory memory = entry.getValue();
            queueStage(s, entry.getKey(), memory, AwarenessStages.UNAWARE, memory.awareness.value, 0, reason);
        }
        s.players.clear(); s.investigation = null; s.attention.clear(); s.preAlert.clear(); s.maximum = 0; s.stage = 0;
        s.dialogue.clear();
        s.pendingDamage.clear();
    }

    /** Shared commit path for native GUI and scripts. */
    public static void applySettings(EntityLiving npc, StealthSettings next) {
        StealthSettings previous = StealthSettings.cached(npc);
        next.write(npc);
        NpcRegistry.observe(npc, StealthSettings.cached(npc));
        if (!previous.sameAiSettings(next)) {
            reset(npc, "settings");
            if (npc.getAttackTarget() instanceof EntityPlayer) npc.setAttackTarget(null);
            if (npc.getRevengeTarget() instanceof EntityPlayer) npc.setRevengeTarget(null);
            npc.getNavigator().clearPath();
        }
        syncNow(npc);
    }

    public static double getAwareness(EntityLiving npc, UUID player) {
        Memory memory = state(npc).players.get(player);
        return memory == null ? 0 : memory.awareness.value;
    }
    public static int getPlayerStage(EntityLiving npc, UUID player) {
        Memory memory = state(npc).players.get(player);
        return memory == null ? AwarenessStages.UNAWARE : memory.scriptStage;
    }
    public static boolean isDetected(EntityLiving npc, UUID player) {
        Memory memory = state(npc).players.get(player);
        return memory != null && memory.awareness.detected;
    }
    public static void setAwareness(EntityLiving npc, EntityPlayer player, double amount) {
        StealthSettings settings = StealthSettings.cached(npc);
        if (!settings.enabled) throw new IllegalStateException("Enable stealth AI before setting awareness");
        if (!Double.isFinite(amount) || amount < 0) throw new IllegalArgumentException("Awareness must be finite and nonnegative");
        State s = state(npc);
        Memory memory = s.players.computeIfAbsent(player.getUniqueID(), id -> new Memory());
        double before = memory.awareness.value;
        int previousStage = memory.scriptStage;
        memory.awareness.set(amount, settings.detectedPoints);
        memory.visible = false;
        memory.x = player.posX; memory.y = player.posY; memory.z = player.posZ; memory.sampled = true;
        int next = AwarenessStages.stage(memory.awareness.value, amount > 0, settings.alertPoints, settings.detectedPoints);
        queueStage(s, player.getUniqueID(), memory, next, before, memory.awareness.value, "script");
        if (previousStage < 1 && next >= 1 && !memory.awareness.detected && !s.vigilance.active())
            s.investigation = investigation(npc, settings, player.getUniqueID(), player.getPositionVector(), true);
        if ((next < 1 || memory.awareness.detected) && s.investigation != null
            && s.investigation.subject.equals(player.getUniqueID())) s.investigation = null;
        if (next == AwarenessStages.UNAWARE) {
            s.players.remove(player.getUniqueID()); s.attention.clear(); s.preAlert.clear();
        }
        refresh(npc, s, settings);
        syncNow(npc);
    }
    public static void clearAwareness(EntityLiving npc) {
        reset(npc);
        if (npc.getAttackTarget() instanceof EntityPlayer) npc.setAttackTarget(null);
        if (npc.getRevengeTarget() instanceof EntityPlayer) npc.setRevengeTarget(null);
        npc.getNavigator().clearPath();
        syncNow(npc);
    }
    public static void clearPlayerAwareness(EntityLiving npc, UUID player) {
        State s = state(npc);
        Memory memory = s.players.remove(player);
        if (memory == null) return;
        queueStage(s, player, memory, AwarenessStages.UNAWARE, memory.awareness.value, 0, "script");
        if (s.investigation != null && s.investigation.subject.equals(player)) s.investigation = null;
        s.attention.clear(); s.preAlert.clear();
        refresh(npc, s, StealthSettings.cached(npc));
        syncNow(npc);
    }
    private static void queueStage(State s, UUID player, Memory memory, int next,
                                   double before, double after, String reason) {
        if (memory.scriptStage != next)
            s.events.addLast(new PendingStage(player, memory.scriptStage, next, before, after, reason));
        memory.scriptStage = next;
    }

    private static void refresh(EntityLiving npc, State s, StealthSettings settings) {
        double maximum = 0;
        boolean detected = false, accumulating = false;
        EntityPlayer best = null;
        List<EntityPlayer> calls = new ArrayList<>();
        for (Map.Entry<UUID, Memory> entry : s.players.entrySet()) {
            Memory memory = entry.getValue();
            maximum = Math.max(maximum, memory.awareness.value);
            detected |= memory.awareness.detected;
            accumulating |= memory.visible || memory.scriptStage >= 0;
            EntityPlayer player = npc.world.getPlayerEntityByUUID(entry.getKey());
            if (!memory.awareness.detected) memory.detectionShared = false;
            else if (!memory.detectionShared) {
                memory.detectionShared = true;
                if (settings.detectedBehavior == DetectedBehavior.CALL_COMPANIONS && player != null
                    && player.isEntityAlive() && !player.isSpectator() && !player.capabilities.disableDamage)
                    calls.add(player);
            }
            if (memory.awareness.detected && player != null && player.isEntityAlive()
                && !player.isSpectator() && !player.capabilities.disableDamage
                && (CnpcBridge.hostile(npc, player) || npc.getRevengeTarget() == player)
                && (best == null || npc.getDistanceSq(player) < npc.getDistanceSq(best))) best = player;
        }
        s.maximum = maximum;
        if (detected && s.investigation != null && s.investigation.vigilance) s.investigation = null;
        s.stage = detected ? 2 : s.vigilance.active() || s.investigation != null || cn.cnpcstealth.hearing.HearingController.stage(npc) >= 1 || maximum > 0 && maximum >= settings.alertPoints ? 1 : 0;
        speakStageTransition(npc, s.dialogue.tick(maximum, accumulating, settings.alertPoints, settings.detectedPoints,
            s.vigilance.active()), settings);
        if (s.stage != 0) s.preAlert.endTick(settings.preAlertBehavior, maximum, true, settings.alertPoints,
            new Vec3d(npc.posX, npc.posY + npc.getEyeHeight(), npc.posZ), npc.rotationYawHead, npc.rotationPitch);
        if (s.changingTarget) return;
        s.changingTarget = true;
        try {
            if (npc.getAttackTarget() instanceof EntityPlayer && !allowTarget(npc, npc.getAttackTarget())) {
                npc.setAttackTarget(null); npc.getNavigator().clearPath();
            }
            if (npc.getRevengeTarget() instanceof EntityPlayer && !allowTarget(npc, npc.getRevengeTarget()))
                npc.setRevengeTarget(null);
            if (best != null && isDetected(npc, best.getUniqueID())
                && (npc.getAttackTarget() == null || npc.getAttackTarget() instanceof EntityPlayer)) {
                if (npc.getAttackTarget() != best) npc.setAttackTarget(best);
                if (npc.getAttackTarget() == best) s.investigation = null;
            }
        } finally { s.changingTarget = false; }
        shareInvestigation(npc, s, settings);
        for (EntityPlayer player : calls) callCompanions(npc, null, player);
    }

    private static InvestigationPlan investigation(EntityLiving npc, StealthSettings settings,
                                                   UUID subject, Vec3d position, boolean mayCall) {
        return new InvestigationPlan(subject, position, settings.searchBehavior.resolve(npc.getRNG()), mayCall);
    }
    private static void shareInvestigation(EntityLiving npc, State s, StealthSettings settings) {
        if (s.investigation == null || s.investigation.companionsCalled) return;
        InvestigationPlan plan = s.investigation;
        plan.companionsCalled = true;
        if ((plan.vigilance ? settings.vigilance.callCompanions : settings.callCompanionsOnSearch)
            && plan.mayCallCompanions) callCompanions(npc, plan, null);
    }
    private static void advanceInvestigation(EntityLiving npc, State s, StealthSettings settings) {
        if (s.investigation == null) return;
        shareInvestigation(npc, s, settings);
        if (npc.getAttackTarget() != null) { s.investigation = null; return; }
        Vec3d p = s.investigation.position;
        InvestigationPlan.Phase previousPhase = s.investigation.phase();
        s.investigation.tick(npc.getDistanceSq(p.x, p.y, p.z));
        if (previousPhase == InvestigationPlan.Phase.APPROACH && npc.getDistanceSq(p.x,p.y,p.z) <= InvestigationPlan.ARRIVAL_DISTANCE_SQ)
            say(npc, cn.cnpcstealth.config.DialogueSettings.Action.SEARCH_ARRIVE);
        if (s.investigation.phase() == InvestigationPlan.Phase.FINISHED) {
            say(npc, cn.cnpcstealth.config.DialogueSettings.Action.SEARCH_END);
            s.investigation = null;
            npc.getNavigator().clearPath();
        }
    }

    /** A call carries only a fixed search position, or a confirmed hostile player. Never relay calls. */
    private static void callCompanions(EntityLiving caller, InvestigationPlan search, EntityPlayer enemy) {
        double radius = StealthSettings.cached(caller).companionCallRadius;
        if (radius <= 0) return;
        say(caller, cn.cnpcstealth.config.DialogueSettings.Action.CALL_COMPANIONS);
        for (EntityLiving other : caller.world.getEntitiesWithinAABB(EntityLiving.class,
            caller.getEntityBoundingBox().grow(radius))) {
            if (other == caller || !CnpcBridge.isNpc(other) || !other.isEntityAlive() || other.isAIDisabled()
                || other.getAttackTarget() != null || !CnpcBridge.sameFaction(caller, other)) continue;
            double dx = caller.posX - other.posX, dy = caller.posY - other.posY, dz = caller.posZ - other.posZ;
            if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
            StealthSettings settings = StealthSettings.cached(other);
            State s = state(other);
            if (enemy == null) {
                EntityPlayer subject = caller.world.getPlayerEntityByUUID(search.subject);
                if (!search.vigilance && subject != null && filtersPlayer(other, subject, settings)) continue;
                if (s.stage >= 2 || s.investigation != null) continue;
                if (search.vigilance && settings.enabled && settings.vigilance.enabled) {
                    if (!enterVigilance(other, s, settings, search.subject, search.position, false, "companion")) continue;
                } else s.investigation = investigation(other, settings, search.subject, search.position, false);
            } else {
                if (!CnpcBridge.hostile(other, enemy) || filtersPlayer(other, enemy, settings)) continue;
                if (!settings.enabled) {
                    // Keep legacy NPC targeting intact: assistance does not enable stealth AI.
                    s.investigation = null;
                    other.setAttackTarget(enemy);
                    refresh(other, s, settings);
                    syncNow(other);
                    continue;
                }
                Memory memory = s.players.computeIfAbsent(enemy.getUniqueID(), id -> new Memory());
                if (memory.awareness.detected) continue;
                double before = memory.awareness.value;
                memory.awareness.reveal(settings.detectedPoints);
                memory.detectionShared = true;
                queueStage(s, enemy.getUniqueID(), memory, 2, before, memory.awareness.value, "companion");
                s.investigation = null;
            }
            say(other, cn.cnpcstealth.config.DialogueSettings.Action.CALLED_BY_COMPANION);
            refresh(other, s, settings);
            syncNow(other);
        }
    }

    private static boolean enterVigilance(EntityLiving npc, State s, StealthSettings settings,
                                          UUID corpse, Vec3d position, boolean mayCall, String reason) {
        boolean wasActive = s.vigilance.active();
        if (!s.vigilance.trigger(corpse, position, settings.vigilance)) return false;
        if (reason.equals("corpse")) say(npc, cn.cnpcstealth.config.DialogueSettings.Action.CORPSE_FOUND);
        if (!wasActive) s.vigilanceEvents.addLast(new PendingVigilance(s.vigilance, true, reason));
        s.preAlert.clear();
        s.investigation = new InvestigationPlan(corpse, position, settings.vigilance.behavior.resolve(npc.getRNG()),
            mayCall, true, (int) Math.ceil(s.vigilance.remainingSeconds() * 20));
        s.vigilanceInvestigation = s.investigation;
        return true;
    }

    private static void updateVigilance(EntityLiving npc, State s, StealthSettings settings) {
        boolean wasActive = s.vigilance.active();
        s.vigilance.tick();
        if (wasActive && !s.vigilance.active()) {
            say(npc, cn.cnpcstealth.config.DialogueSettings.Action.VIGILANCE_END);
            s.vigilanceEvents.addLast(new PendingVigilance(s.vigilance, false, "expired"));
            s.vigilanceInvestigation = null;
            if (s.investigation != null && s.investigation.vigilance) {
                s.investigation = null;
                if (npc.getAttackTarget() == null) npc.getNavigator().clearPath();
            }
        }
        if (!settings.vigilance.enabled || npc.getAttackTarget() != null || s.stage >= 2) return;
        if (s.vigilance.active() && s.investigation == null && s.vigilanceInvestigation != null
            && s.vigilanceInvestigation.phase() != InvestigationPlan.Phase.FINISHED)
            s.investigation = s.vigilanceInvestigation;
        Vec3d eyes = new Vec3d(npc.posX, npc.posY + npc.getEyeHeight(), npc.posZ);
        // Test the body near the ground, not its former standing eye height.
        for (EntityLiving body : npc.world.getEntitiesWithinAABB(EntityLiving.class,
            npc.getEntityBoundingBox().grow(settings.distance, Math.max(3, settings.distance * 0.5), settings.distance))) {
            if (body == npc || !s.vigilance.ready(body.getUniqueID())
                || !CnpcBridge.isCorpseEvidence(body) || !CnpcBridge.sameFaction(npc, body)) continue;
            if (!Awareness.inSector(body.posX - npc.posX, body.posZ - npc.posZ, npc.rotationYawHead,
                settings.distance, settings.angle) || Math.abs(body.posY - npc.posY) > Math.max(3, settings.distance * 0.5)) continue;
            Vec3d point = new Vec3d(body.posX, body.posY, body.posZ);
            if (!BlockVision.canSee(npc.world, eyes, new Vec3d(point.x, point.y + 0.25, point.z))) continue;
            enterVigilance(npc, s, settings, body.getUniqueID(), point, true, "corpse");
        }
    }

    public static void syncNow(EntityLiving npc) {
        if (npc.isAddedToWorld()) sync(npc, true);
    }

    /** Called from the transformed CNPC method, including script/guard/faction targeting. */
    public static boolean allowTarget(Object source, Object target) {
        if (!(source instanceof EntityLiving) || !(target instanceof EntityPlayer)) return true;
        EntityLiving npc = (EntityLiving) source;
        if (npc.world.isRemote || !StealthSettings.cached(npc).enabled) return true;
        Memory memory = state(npc).players.get(((EntityPlayer) target).getUniqueID());
        return memory != null && memory.awareness.detected;
    }

    @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST, receiveCanceled = true)
    public void damaged(LivingDamageEvent event) {
        if (event.getEntityLiving().world.isRemote
            || !(event.getSource().getTrueSource() instanceof EntityPlayer)
            || !CnpcBridge.isNpc(event.getEntityLiving())) return;
        EntityLiving npc = (EntityLiving) event.getEntityLiving();
        if (!StealthSettings.cached(npc).enabled) return;
        // This event is after armor/absorption but BEFORE health/death resolution.
        // Keep the event until tick END so later cancellation/amount edits also apply.
        state(npc).pendingDamage.add(event);
    }

    private static void commitDamage(EntityLiving npc, State s, boolean loaded) {
        List<LivingDamageEvent> damage = new ArrayList<>(s.pendingDamage);
        s.pendingDamage.clear();
        if (!loaded || !npc.isEntityAlive() || npc.isAIDisabled()) return;
        StealthSettings settings = StealthSettings.cached(npc);
        if (!settings.enabled) return;
        Set<UUID> revealed = new HashSet<>();
        for (LivingDamageEvent event : damage) {
            if (event.isCanceled() || !(event.getAmount() > 0)) continue;
            EntityPlayer player = (EntityPlayer) event.getSource().getTrueSource();
            if (filtersPlayer(npc, player, settings)) continue;
            if (player.world != npc.world || !revealed.add(player.getUniqueID())) continue;
            Memory memory = s.players.computeIfAbsent(player.getUniqueID(), id -> new Memory());
            double before = memory.awareness.value;
            memory.awareness.reveal(settings.detectedPoints);
            queueStage(s, player.getUniqueID(), memory, 2, before, memory.awareness.value, "damage");
        }
        if (revealed.isEmpty()) return;
        refresh(npc, s, settings);
        syncNow(npc);
    }

    @SubscribeEvent
    public void unloaded(WorldEvent.Unload event) {
        // Pending events reference their victim. Release them even if no final tick runs.
        if (!event.getWorld().isRemote) STATES.keySet().removeIf(npc -> npc.world == event.getWorld());
        if (!event.getWorld().isRemote) NpcRegistry.unload(event.getWorld());
        StealthSettings.unload(event.getWorld());
    }

    @SubscribeEvent
    public void tracking(PlayerEvent.StartTracking event) {
        if (CnpcBridge.isNpc(event.getTarget()))
            StealthNetwork.CHANNEL.sendTo(StatePacket.of((EntityLiving) event.getTarget(), false, false),
                (EntityPlayerMP) event.getEntityPlayer());
    }

    @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
    public void died(LivingDeathEvent event) {
        if (!event.getEntityLiving().world.isRemote && CnpcBridge.isNpc(event.getEntityLiving()))
            reset((EntityLiving) event.getEntityLiving(), "unavailable");
    }

    @SubscribeEvent
    public void update(LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote || !(entity instanceof EntityLiving) || !CnpcBridge.isNpc(entity)) return;
        EntityLiving npc = (EntityLiving) entity;
        StealthSettings settings = StealthSettings.cached(npc);
        NpcRegistry.observe(npc, settings);
        State s = STATES.get(npc);
        if (!settings.enabled && s == null) return;
        if (s == null) s = state(npc);
        boolean receivedSearch = s.investigation != null && !s.investigation.mayCallCompanions;
        if ((!settings.enabled && !receivedSearch) || !npc.isEntityAlive() || npc.isAIDisabled()) {
            if (!s.players.isEmpty() || s.investigation != null || s.vigilance.active() || cn.cnpcstealth.hearing.HearingController.stage(npc)>=0)
                reset(npc, settings.enabled ? "unavailable" : "disabled");
            sync(npc);
            return;
        }
        // CNPC rebuilds its AI list after edits; reinstall our task after each rebuild.
        InvestigationAI investigationTask = s.task.get();
        if (investigationTask == null) {
            investigationTask = new InvestigationAI(npc, s);
            s.task = new WeakReference<>(investigationTask);
        }
        final InvestigationAI installedTask = investigationTask;
        if (npc.tasks.taskEntries.stream().noneMatch(entry -> entry.action == installedTask)) npc.tasks.addTask(0, installedTask);
        AttentionAI lookTask = s.lookTask.get();
        if (lookTask == null) {
            lookTask = new AttentionAI(npc, s);
            s.lookTask = new WeakReference<>(lookTask);
        }
        final AttentionAI installedLookTask = lookTask;
        if (npc.tasks.taskEntries.stream().noneMatch(entry -> entry.action == installedLookTask)) npc.tasks.addTask(0, installedLookTask);
        if (!settings.enabled) {
            // A temporary shared search also works for companions using CNPC's original perception.
            advanceInvestigation(npc, s, settings);
            refresh(npc, s, settings);
            sync(npc);
            return;
        }
        updateVigilance(npc, s, settings);
        Set<UUID> present = new HashSet<>();
        s.attention.beginTick();
        s.preAlert.beginTick();
        // Capture before accumulating this tick, so HOLD_DIRECTION preserves the original view.
        float originalYaw = npc.rotationYawHead, originalPitch = npc.rotationPitch;
        Vec3d eyes = new Vec3d(npc.posX, npc.posY + npc.getEyeHeight(), npc.posZ);
        for (EntityPlayer player : npc.world.playerEntities) {
            if (!player.isEntityAlive() || player.isSpectator() || player.capabilities.disableDamage) continue;
            if (filtersPlayer(npc, player, settings)) {
                if (s.investigation != null && !s.investigation.vigilance
                    && player.getUniqueID().equals(s.investigation.subject)) {
                    s.investigation = null;
                    if (npc.getAttackTarget() == null) npc.getNavigator().clearPath();
                }
                continue;
            }
            present.add(player.getUniqueID());
            double dx = player.posX - npc.posX, dz = player.posZ - npc.posZ;
            Memory memory = s.players.get(player.getUniqueID());
            if (memory == null && dx * dx + dz * dz > settings.distance * settings.distance) continue;
            if (memory == null) {
                memory = new Memory(); s.players.put(player.getUniqueID(), memory);
            }
            double mx = player.posX - memory.x, my = player.posY - memory.y, mz = player.posZ - memory.z;
            boolean moving = memory.sampled && mx * mx + my * my + mz * mz > 0.0001;
            memory.x = player.posX; memory.y = player.posY; memory.z = player.posZ; memory.sampled = true;
            boolean inSector = Awareness.inSector(dx, dz, npc.rotationYawHead, settings.distance, settings.angle);
            Vec3d playerEyes = new Vec3d(player.posX, player.posY + player.getEyeHeight(), player.posZ);
            boolean clearSight = dx * dx + dz * dz <= settings.distance * settings.distance
                && Math.abs(player.posY - npc.posY) <= Math.max(3, settings.distance * 0.5)
                && !player.isInvisible() && BlockVision.canSee(npc.world, eyes, playerEyes);
            boolean visible = inSector && clearSight;
            memory.visible = visible;
            double previousAwareness = memory.awareness.value;
            double speed = settings.speed * (s.vigilance.active() ? settings.vigilance.multiplier : cn.cnpcstealth.hearing.HearingController.investigating(npc) ? settings.hearing.number(cn.cnpcstealth.config.HearingSettings.Option.VisualMultiplier) : 1);
            boolean crossed = memory.awareness.tick(visible, speed, moving, player.isSneaking(), player.isSprinting(),
                settings.alertPoints, settings.detectedPoints, settings.stationaryMultiplier,
                settings.sneakingMultiplier, settings.walkingMultiplier, settings.sprintingMultiplier);
            queueStage(s, player.getUniqueID(), memory,
                AwarenessStages.stage(memory.awareness.value, visible, settings.alertPoints, settings.detectedPoints),
                previousAwareness, memory.awareness.value, visible ? "vision" : "decay");
            s.attention.consider(player.getUniqueID(), playerEyes,
                inSector, clearSight, memory.awareness.value, dx * dx + dz * dz);
            s.preAlert.consider(player.getUniqueID(), playerEyes,
                inSector, clearSight, memory.awareness.value, dx * dx + dz * dz);
            if (crossed && !s.vigilance.active()) {
                s.investigation = investigation(npc, settings, player.getUniqueID(), player.getPositionVector(), true);
            }
            if (memory.awareness.detected && s.investigation != null && s.investigation.subject.equals(player.getUniqueID()))
                s.investigation = null;
        }
        s.attention.endTick();
        Iterator<Map.Entry<UUID, Memory>> memories = s.players.entrySet().iterator();
        while (memories.hasNext()) {
            Map.Entry<UUID, Memory> entry = memories.next();
            if (!present.contains(entry.getKey())
                || entry.getValue().awareness.unseenTicks > 220 && entry.getValue().awareness.value == 0) {
                Memory memory = entry.getValue();
                queueStage(s, entry.getKey(), memory, AwarenessStages.UNAWARE, memory.awareness.value, 0, "unavailable");
                memories.remove();
            }
        }
        advanceInvestigation(npc, s, settings);
        cn.cnpcstealth.hearing.HearingController.update(npc, npc.getAttackTarget()!=null || s.investigation!=null || s.vigilance.active() || s.players.values().stream().anyMatch(m->m.scriptStage>=1));
        refresh(npc, s, settings);
        s.preAlert.endTick(settings.preAlertBehavior, s.maximum, s.stage != 0 || npc.getAttackTarget() != null,
            settings.alertPoints,
            eyes, originalYaw, originalPitch);
        sync(npc);
    }
    private static void speakStageTransition(EntityLiving npc, int[] slots, StealthSettings settings) {
        if (!(npc instanceof EntityNPCInterface)) return;
        for (int slot : slots) speak((EntityNPCInterface) npc, settings, slot);
    }
    private static void speak(EntityNPCInterface npc, StealthSettings settings, int lineIndex) {
        say(npc, cn.cnpcstealth.config.DialogueSettings.Action.values()[lineIndex]);
    }
    @SubscribeEvent
    public void worldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        // Drain removed/dead victims too: they may no longer be in loadedEntityList.
        // Finish all damage reactions before dispatching any stage callbacks.
        for (EntityLiving npc : new ArrayList<>(STATES.keySet())) {
            if (npc.world != event.world) continue;
            State s = STATES.get(npc);
            if (s != null && !s.pendingDamage.isEmpty())
                commitDamage(npc, s, event.world.getEntityByID(npc.getEntityId()) == npc);
        }
        for (EntityLiving npc : new ArrayList<>(STATES.keySet())) {
            if (npc.world != event.world || event.world.getEntityByID(npc.getEntityId()) != npc) continue;
            State s = STATES.get(npc);
            if (s != null) {
                int vigilanceCount = Math.min(128, s.vigilanceEvents.size());
                for (int i = 0; i < vigilanceCount; i++) {
                    PendingVigilance pending = s.vigilanceEvents.removeFirst();
                    StealthScriptHooks.fireVigilance(npc, pending.corpse, pending.position,
                        pending.entering, pending.remaining, pending.reason);
                }
                // Snapshot the count so hooks that write awareness run their new events next tick.
                int count = Math.min(128, s.events.size());
                for (int i = 0; i < count; i++) {
                    PendingStage pending = s.events.removeFirst();
                    for (AwarenessStages.Change change : AwarenessStages.changes(pending.from, pending.to)) {
                        StealthScriptHooks.fire(npc, pending.player, change, pending.from, pending.to,
                            pending.before, pending.after, pending.reason);
                    }
                }
            }
            if (s == null || !npc.isEntityAlive() || npc.isAIDisabled() || npc.getAttackTarget() != null
                || s.stage != 0 || !s.preAlert.controlsLook() || !StealthSettings.cached(npc).enabled) continue;
            // Vanilla's body helper clamps a moving NPC's head to its body and can undo a
            // LOOK task. Apply the saved world angles after both helpers to keep fixed
            // modes fixed even while CNPC patrol/navigation continues.
            s.preAlert.advanceTurn();
            npc.rotationYawHead = s.preAlert.yaw();
            npc.rotationPitch = s.preAlert.pitch();
            npc.renderYawOffset = s.preAlert.yaw();
            npc.rotationYaw = s.preAlert.yaw();
        }
    }
    private static void sync(EntityLiving npc) { sync(npc, false); }
    private static void sync(EntityLiving npc, boolean force) {
        State s = state(npc);
        StealthSettings settings = StealthSettings.cached(npc);
        RuntimePacket runtime = RuntimePacket.of(npc);
        StateSync.Delivery delivery = s.sync.next(npc.ticksExisted, settings, runtime, force);
        if (delivery == StateSync.Delivery.FULL) {
            StealthNetwork.CHANNEL.sendToAllTracking(StatePacket.of(npc, false, false), npc);
        } else if (delivery == StateSync.Delivery.RUNTIME) {
            StealthNetwork.CHANNEL.sendToAllTracking(runtime, npc);
        }
    }

    private static final class InvestigationAI extends EntityAIBase {
        private final EntityLiving npc;
        private final State state;
        private int repath, wanderCooldown;
        private InvestigationPlan active;
        private boolean searching;
        // CNPC uses PASSIVE=1 and PATHING=4. Look is owned independently below.
        InvestigationAI(EntityLiving npc, State state) { this.npc = npc; this.state = state; setMutexBits(5); }
        public boolean shouldExecute() {
            return npc.isEntityAlive() && !npc.isAIDisabled() && npc.getAttackTarget() == null && state.investigation != null
                && (StealthSettings.cached(npc).enabled || !state.investigation.mayCallCompanions);
        }
        public boolean shouldContinueExecuting() { return shouldExecute(); }
        public void startExecuting() { active = null; }
        public void updateTask() {
            InvestigationPlan plan = state.investigation;
            if (plan == null) return;
            if (active != plan) { active = plan; repath = 0; searching = false; wanderCooldown = 0; }
            Vec3d p = plan.position;
            if (plan.phase() == InvestigationPlan.Phase.SEARCH) {
                if (!searching) { searching = true; npc.getNavigator().clearPath(); }
                if (plan.behavior == SearchBehavior.LOOK_AROUND || state.attention.position() != null) {
                    npc.getNavigator().clearPath();
                } else if (--wanderCooldown <= 0) {
                    wanderCooldown = 40 + npc.getRNG().nextInt(31);
                    wander(plan);
                }
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                npc.getNavigator().tryMoveToXYZ(p.x, p.y, p.z, 1.0);
            }
        }
        private void wander(InvestigationPlan plan) {
            for (int attempt = 0; attempt < 5; attempt++) {
                double angle = npc.getRNG().nextDouble() * Math.PI * 2;
                double radius = 1 + npc.getRNG().nextDouble() * (InvestigationPlan.SEARCH_RADIUS - 1);
                double x = plan.position.x + Math.cos(angle) * radius, z = plan.position.z + Math.sin(angle) * radius;
                Path path = npc.getNavigator().getPathToXYZ(x, plan.position.y, z);
                if (path == null || path.getFinalPathPoint() == null) continue;
                PathPoint end = path.getFinalPathPoint();
                // Reject partial paths ending far from the sample and destinations
                // outside the original search area. Never chase a hidden player's live position.
                double ex = end.x + 0.5, ez = end.z + 0.5;
                if (!plan.contains(ex, end.y, ez) || (ex - x) * (ex - x) + (ez - z) * (ez - z) > 2.25
                    || npc.getDistanceSq(ex, end.y, ez) < 1) continue;
                if (npc.getNavigator().setPath(path, 0.8)) return;
            }
        }
        public void resetTask() {
            active = null;
            if (npc.getAttackTarget() == null) npc.getNavigator().clearPath();
        }
    }

    private static final class AttentionAI extends EntityAIBase {
        private final EntityLiving npc;
        private final State state;
        private InvestigationPlan active;
        private int scanTicks;
        private float scanYaw;
        AttentionAI(EntityLiving npc, State state) { this.npc = npc; this.state = state; setMutexBits(2); }
        public boolean shouldExecute() {
            return npc.isEntityAlive() && !npc.isAIDisabled() && npc.getAttackTarget() == null
                && (StealthSettings.cached(npc).enabled || state.investigation != null && !state.investigation.mayCallCompanions)
                && (state.preAlert.controlsLook() || state.stage > 0 && state.attention.position() != null
                    || state.investigation != null);
        }
        public boolean shouldContinueExecuting() { return shouldExecute(); }
        public void startExecuting() { active = null; scanTicks = 0; scanYaw = npc.rotationYawHead; }
        public void updateTask() {
            if (state.preAlert.controlsLook()) {
                double yaw = Math.toRadians(state.preAlert.yaw()), pitch = Math.toRadians(state.preAlert.pitch());
                npc.getLookHelper().setLookPosition(npc.posX - Math.sin(yaw) * Math.cos(pitch) * 4,
                    npc.posY + npc.getEyeHeight() - Math.sin(pitch) * 4,
                    npc.posZ + Math.cos(yaw) * Math.cos(pitch) * 4, 20, 20);
                return;
            }
            if (state.stage == 0 && state.investigation == null) return;
            Vec3d visible = state.attention.position();
            if (visible != null) {
                look(visible);
                // Reset the next scan when attention is lost again.
                scanTicks = 0; scanYaw = npc.rotationYawHead;
                return;
            }
            InvestigationPlan plan = state.investigation;
            if (plan == null) return;
            if (active != plan) { active = plan; scanTicks = 0; scanYaw = npc.rotationYawHead; }
            if (plan.phase() == InvestigationPlan.Phase.APPROACH) {
                look(new Vec3d(plan.position.x, plan.position.y + 1, plan.position.z));
            } else {
                if (--scanTicks <= 0) {
                    scanTicks = 25 + npc.getRNG().nextInt(16);
                    scanYaw += 70 + npc.getRNG().nextFloat() * 50;
                }
                double radians = Math.toRadians(scanYaw);
                look(new Vec3d(npc.posX - Math.sin(radians) * 4, npc.posY + npc.getEyeHeight(), npc.posZ + Math.cos(radians) * 4));
            }
        }
        private void look(Vec3d point) {
            // Turn the body while standing so the head is not clamped at +/-75 degrees.
            // While walking, movement keeps control of body direction.
            if (npc.getNavigator().noPath()) {
                float desired = (float) Math.toDegrees(Math.atan2(point.z - npc.posZ, point.x - npc.posX)) - 90;
                float turn = MathHelper.clamp(MathHelper.wrapDegrees(desired - npc.renderYawOffset), -6, 6);
                npc.renderYawOffset += turn;
                npc.rotationYaw = npc.renderYawOffset;
            }
            npc.getLookHelper().setLookPosition(point.x, point.y, point.z, 20, 20);
        }
    }
}
