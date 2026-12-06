package cn.cnpcstealth.ai;

import cn.cnpcstealth.compat.CnpcBridge;
import cn.cnpcstealth.compat.StealthScriptHooks;
import cn.cnpcstealth.config.StealthSettings;
import cn.cnpcstealth.config.SearchBehavior;
import cn.cnpcstealth.config.DetectedBehavior;
import cn.cnpcstealth.network.StatePacket;
import cn.cnpcstealth.network.RuntimePacket;
import cn.cnpcstealth.network.StealthNetwork;
import java.util.*;
import java.lang.ref.WeakReference;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.Node;
import noppes.npcs.controllers.data.Line;
import noppes.npcs.entity.EntityNPCInterface;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.TickEvent;

public final class StealthController {
 public static net.minecraft.world.entity.ai.goal.GoalSelector goals(Mob npc){return ((cn.cnpcstealth.mixin.MobAccessor)npc).stealth$goals();}
 public static java.util.List<Entity> entities(Level level){java.util.List<Entity> result=new java.util.ArrayList<>();if(level instanceof net.minecraft.server.level.ServerLevel server)server.getAllEntities().forEach(result::add);return result;}

    private static void say(Mob npc, cn.cnpcstealth.config.DialogueSettings.Action action) { StealthDialogue.say(npc,action); }
    private static final Map<Mob, State> STATES = new WeakHashMap<>();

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
        StealthSettings syncedSettings;
        RuntimePacket syncedRuntime;
        int fullSyncTick;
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
        final Vec3 position;
        final boolean entering;
        final double remaining;
        final String reason;
        PendingVigilance(Vigilance vigilance, boolean entering, String reason) {
            corpse = vigilance.corpse(); position = vigilance.position(); this.entering = entering;
            remaining = vigilance.remainingSeconds(); this.reason = reason;
        }
    }
    public static State state(Mob npc) { return STATES.computeIfAbsent(npc, e -> new State()); }
    public static State existingState(Mob npc) { return STATES.get(npc); }
    private static boolean filtersPlayer(Mob npc, Player player, StealthSettings settings) {
        return settings.enabled && CnpcBridge.filtersPlayer(npc, player,
            settings.ignoreFriendlyPlayers, settings.ignoreNeutralPlayers);
    }
    public static void reset(Mob npc) {
        reset(npc, "reset");
    }
    public static void reset(Mob npc, String reason) {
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
    public static void applySettings(Mob npc, StealthSettings next) {
        StealthSettings previous = StealthSettings.cached(npc);
        next.write(npc);
        NpcRegistry.observe(npc, next);
        if (!previous.sameAiSettings(next)) {
            reset(npc, "settings");
            if (npc.getTarget() instanceof Player) npc.setTarget(null);
            if (npc.getLastHurtByMob() instanceof Player) npc.setLastHurtByMob(null);
            npc.getNavigation().stop();
        }
        syncNow(npc);
    }

    public static double getAwareness(Mob npc, UUID player) {
        Memory memory = state(npc).players.get(player);
        return memory == null ? 0 : memory.awareness.value;
    }
    public static int getPlayerStage(Mob npc, UUID player) {
        Memory memory = state(npc).players.get(player);
        return memory == null ? AwarenessStages.UNAWARE : memory.scriptStage;
    }
    public static boolean isDetected(Mob npc, UUID player) {
        Memory memory = state(npc).players.get(player);
        return memory != null && memory.awareness.detected;
    }
    public static void setAwareness(Mob npc, Player player, double amount) {
        StealthSettings settings = StealthSettings.cached(npc);
        if (!settings.enabled) throw new IllegalStateException("Enable stealth AI before setting awareness");
        if (!Double.isFinite(amount) || amount < 0) throw new IllegalArgumentException("Awareness must be finite and nonnegative");
        State s = state(npc);
        Memory memory = s.players.computeIfAbsent(player.getUUID(), id -> new Memory());
        double before = memory.awareness.value;
        int previousStage = memory.scriptStage;
        memory.awareness.set(amount, settings.detectedPoints);
        memory.visible = false;
        memory.x = player.getX(); memory.y = player.getY(); memory.z = player.getZ(); memory.sampled = true;
        int next = AwarenessStages.stage(memory.awareness.value, amount > 0, settings.alertPoints, settings.detectedPoints);
        queueStage(s, player.getUUID(), memory, next, before, memory.awareness.value, "script");
        if (previousStage < 1 && next >= 1 && !memory.awareness.detected && !s.vigilance.active())
            s.investigation = investigation(npc, settings, player.getUUID(), player.position(), true);
        if ((next < 1 || memory.awareness.detected) && s.investigation != null
            && s.investigation.subject.equals(player.getUUID())) s.investigation = null;
        if (next == AwarenessStages.UNAWARE) {
            s.players.remove(player.getUUID()); s.attention.clear(); s.preAlert.clear();
        }
        refresh(npc, s, settings);
        syncNow(npc);
    }
    public static void clearAwareness(Mob npc) {
        reset(npc);
        if (npc.getTarget() instanceof Player) npc.setTarget(null);
        if (npc.getLastHurtByMob() instanceof Player) npc.setLastHurtByMob(null);
        npc.getNavigation().stop();
        syncNow(npc);
    }
    public static void clearPlayerAwareness(Mob npc, UUID player) {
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

    private static void refresh(Mob npc, State s, StealthSettings settings) {
        double maximum = 0;
        boolean detected = false, accumulating = false;
        Player best = null;
        List<Player> calls = new ArrayList<>();
        for (Map.Entry<UUID, Memory> entry : s.players.entrySet()) {
            Memory memory = entry.getValue();
            maximum = Math.max(maximum, memory.awareness.value);
            detected |= memory.awareness.detected;
            accumulating |= memory.visible || memory.scriptStage >= 0;
            Player player = npc.level().getPlayerByUUID(entry.getKey());
            if (!memory.awareness.detected) memory.detectionShared = false;
            else if (!memory.detectionShared) {
                memory.detectionShared = true;
                if (settings.detectedBehavior == DetectedBehavior.CALL_COMPANIONS && player != null
                    && player.isAlive() && !player.isSpectator() && !player.getAbilities().invulnerable)
                    calls.add(player);
            }
            if (memory.awareness.detected && player != null && player.isAlive()
                && !player.isSpectator() && !player.getAbilities().invulnerable
                && (CnpcBridge.hostile(npc, player) || npc.getLastHurtByMob() == player)
                && (best == null || npc.distanceToSqr(player) < npc.distanceToSqr(best))) best = player;
        }
        s.maximum = maximum;
        if (detected && s.investigation != null && s.investigation.vigilance) s.investigation = null;
        s.stage = detected ? 2 : s.vigilance.active() || s.investigation != null || cn.cnpcstealth.hearing.HearingController.stage(npc) >= 1 || maximum > 0 && maximum >= settings.alertPoints ? 1 : 0;
        speakStageTransition(npc, s.dialogue.tick(maximum, accumulating, settings.alertPoints, settings.detectedPoints,
            s.vigilance.active()), settings);
        if (s.stage != 0) s.preAlert.endTick(settings.preAlertBehavior, maximum, true, settings.alertPoints,
            new Vec3(npc.getX(), npc.getY() + npc.getEyeHeight(), npc.getZ()), npc.yHeadRot, npc.getXRot());
        if (s.changingTarget) return;
        s.changingTarget = true;
        try {
            if (npc.getTarget() instanceof Player && !allowTarget(npc, npc.getTarget())) {
                npc.setTarget(null); npc.getNavigation().stop();
            }
            if (npc.getLastHurtByMob() instanceof Player && !allowTarget(npc, npc.getLastHurtByMob()))
                npc.setLastHurtByMob(null);
            if (best != null && isDetected(npc, best.getUUID())
                && (npc.getTarget() == null || npc.getTarget() instanceof Player)) {
                if (npc.getTarget() != best) npc.setTarget(best);
                if (npc.getTarget() == best) s.investigation = null;
            }
        } finally { s.changingTarget = false; }
        shareInvestigation(npc, s, settings);
        for (Player player : calls) callCompanions(npc, null, player);
    }

    private static InvestigationPlan investigation(Mob npc, StealthSettings settings,
                                                   UUID subject, Vec3 position, boolean mayCall) {
        return new InvestigationPlan(subject, position, settings.searchBehavior.resolve(npc.getRandom()), mayCall);
    }
    private static void shareInvestigation(Mob npc, State s, StealthSettings settings) {
        if (s.investigation == null || s.investigation.companionsCalled) return;
        InvestigationPlan plan = s.investigation;
        plan.companionsCalled = true;
        if ((plan.vigilance ? settings.vigilance.callCompanions : settings.callCompanionsOnSearch)
            && plan.mayCallCompanions) callCompanions(npc, plan, null);
    }
    private static void advanceInvestigation(Mob npc, State s, StealthSettings settings) {
        if (s.investigation == null) return;
        shareInvestigation(npc, s, settings);
        if (npc.getTarget() != null) { s.investigation = null; return; }
        Vec3 p = s.investigation.position;
        InvestigationPlan.Phase previousPhase = s.investigation.phase();
        s.investigation.tick(npc.distanceToSqr(p.x, p.y, p.z));
        if (previousPhase == InvestigationPlan.Phase.APPROACH && npc.distanceToSqr(p.x,p.y,p.z) <= InvestigationPlan.ARRIVAL_DISTANCE_SQ)
            say(npc, cn.cnpcstealth.config.DialogueSettings.Action.SEARCH_ARRIVE);
        if (s.investigation.phase() == InvestigationPlan.Phase.FINISHED) {
            say(npc, cn.cnpcstealth.config.DialogueSettings.Action.SEARCH_END);
            s.investigation = null;
            npc.getNavigation().stop();
        }
    }

    /** A call carries only a fixed search position, or a confirmed hostile player. Never relay calls. */
    private static void callCompanions(Mob caller, InvestigationPlan search, Player enemy) {
        double radius = StealthSettings.cached(caller).companionCallRadius;
        if (radius <= 0) return;
        say(caller, cn.cnpcstealth.config.DialogueSettings.Action.CALL_COMPANIONS);
        for (Mob other : caller.level().getEntitiesOfClass(Mob.class,
            caller.getBoundingBox().inflate(radius))) {
            if (other == caller || !CnpcBridge.isNpc(other) || !other.isAlive() || other.isNoAi()
                || other.getTarget() != null || !CnpcBridge.sameFaction(caller, other)) continue;
            double dx = caller.getX() - other.getX(), dy = caller.getY() - other.getY(), dz = caller.getZ() - other.getZ();
            if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
            StealthSettings settings = StealthSettings.cached(other);
            State s = state(other);
            if (enemy == null) {
                Player subject = caller.level().getPlayerByUUID(search.subject);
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
                    other.setTarget(enemy);
                    refresh(other, s, settings);
                    syncNow(other);
                    continue;
                }
                Memory memory = s.players.computeIfAbsent(enemy.getUUID(), id -> new Memory());
                if (memory.awareness.detected) continue;
                double before = memory.awareness.value;
                memory.awareness.reveal(settings.detectedPoints);
                memory.detectionShared = true;
                queueStage(s, enemy.getUUID(), memory, 2, before, memory.awareness.value, "companion");
                s.investigation = null;
            }
            say(other, cn.cnpcstealth.config.DialogueSettings.Action.CALLED_BY_COMPANION);
            refresh(other, s, settings);
            syncNow(other);
        }
    }

    private static boolean enterVigilance(Mob npc, State s, StealthSettings settings,
                                          UUID corpse, Vec3 position, boolean mayCall, String reason) {
        boolean wasActive = s.vigilance.active();
        if (!s.vigilance.trigger(corpse, position, settings.vigilance)) return false;
        if (reason.equals("corpse")) say(npc, cn.cnpcstealth.config.DialogueSettings.Action.CORPSE_FOUND);
        if (!wasActive) s.vigilanceEvents.addLast(new PendingVigilance(s.vigilance, true, reason));
        s.preAlert.clear();
        s.investigation = new InvestigationPlan(corpse, position, settings.vigilance.behavior.resolve(npc.getRandom()),
            mayCall, true, (int) Math.ceil(s.vigilance.remainingSeconds() * 20));
        s.vigilanceInvestigation = s.investigation;
        return true;
    }

    private static void updateVigilance(Mob npc, State s, StealthSettings settings) {
        boolean wasActive = s.vigilance.active();
        s.vigilance.tick();
        if (wasActive && !s.vigilance.active()) {
            say(npc, cn.cnpcstealth.config.DialogueSettings.Action.VIGILANCE_END);
            s.vigilanceEvents.addLast(new PendingVigilance(s.vigilance, false, "expired"));
            s.vigilanceInvestigation = null;
            if (s.investigation != null && s.investigation.vigilance) {
                s.investigation = null;
                if (npc.getTarget() == null) npc.getNavigation().stop();
            }
        }
        if (!settings.vigilance.enabled || npc.getTarget() != null || s.stage >= 2) return;
        if (s.vigilance.active() && s.investigation == null && s.vigilanceInvestigation != null
            && s.vigilanceInvestigation.phase() != InvestigationPlan.Phase.FINISHED)
            s.investigation = s.vigilanceInvestigation;
        Vec3 eyes = new Vec3(npc.getX(), npc.getY() + npc.getEyeHeight(), npc.getZ());
        // Test the body near the ground, not its former standing eye height.
        for (Mob body : npc.level().getEntitiesOfClass(Mob.class,
            npc.getBoundingBox().inflate(settings.distance, Math.max(3, settings.distance * 0.5), settings.distance))) {
            if (body == npc || !s.vigilance.ready(body.getUUID())
                || !CnpcBridge.isCorpseEvidence(body) || !CnpcBridge.sameFaction(npc, body)) continue;
            if (!Awareness.inSector(body.getX() - npc.getX(), body.getZ() - npc.getZ(), npc.yHeadRot,
                settings.distance, settings.angle) || Math.abs(body.getY() - npc.getY()) > Math.max(3, settings.distance * 0.5)) continue;
            Vec3 point = new Vec3(body.getX(), body.getY(), body.getZ());
            if (!BlockVision.canSee(npc.level(), eyes, new Vec3(point.x, point.y + 0.25, point.z))) continue;
            enterVigilance(npc, s, settings, body.getUUID(), point, true, "corpse");
        }
    }

    public static void syncNow(Mob npc) {
        if (npc.isAddedToWorld()) sync(npc, state(npc), true);
    }

    /** Called from the transformed CNPC method, including script/guard/faction targeting. */
    public static boolean allowTarget(Object source, Object target) {
        if (!(source instanceof Mob) || !(target instanceof Player)) return true;
        Mob npc = (Mob) source;
        if (npc.level().isClientSide || !StealthSettings.cached(npc).enabled) return true;
        Memory memory = state(npc).players.get(((Player) target).getUUID());
        return memory != null && memory.awareness.detected;
    }

    @SubscribeEvent
    public void targetChanged(net.minecraftforge.event.entity.living.LivingChangeTargetEvent event){
        if(!allowTarget(event.getEntity(),event.getNewTarget()))event.setCanceled(true);
    }
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST, receiveCanceled = true)
    public void damaged(LivingDamageEvent event) {
        if (event.getEntity().level().isClientSide
            || !(event.getSource().getEntity() instanceof Player)
            || !CnpcBridge.isNpc(event.getEntity())) return;
        Mob npc = (Mob) event.getEntity();
        if (!StealthSettings.cached(npc).enabled) return;
        // This event is after armor/absorption but BEFORE health/death resolution.
        // Keep the event until tick END so later cancellation/amount edits also apply.
        state(npc).pendingDamage.add(event);
    }

    private static void commitDamage(Mob npc, State s, boolean loaded) {
        List<LivingDamageEvent> damage = new ArrayList<>(s.pendingDamage);
        s.pendingDamage.clear();
        if (!loaded || !npc.isAlive() || npc.isNoAi()) return;
        StealthSettings settings = StealthSettings.cached(npc);
        if (!settings.enabled) return;
        Set<UUID> revealed = new HashSet<>();
        for (LivingDamageEvent event : damage) {
            if (event.isCanceled() || !(event.getAmount() > 0)) continue;
            Player player = (Player) event.getSource().getEntity();
            if (filtersPlayer(npc, player, settings)) continue;
            if (player.level() != npc.level() || !revealed.add(player.getUUID())) continue;
            Memory memory = s.players.computeIfAbsent(player.getUUID(), id -> new Memory());
            double before = memory.awareness.value;
            memory.awareness.reveal(settings.detectedPoints);
            queueStage(s, player.getUUID(), memory, 2, before, memory.awareness.value, "damage");
        }
        if (revealed.isEmpty()) return;
        refresh(npc, s, settings);
        syncNow(npc);
    }

    @SubscribeEvent
    public void unloaded(LevelEvent.Unload event) {
        // Pending events reference their victim. Release them even if no final tick runs.
        if (!event.getLevel().isClientSide()) {
            STATES.keySet().removeIf(npc -> npc.level() == event.getLevel());
            if (event.getLevel() instanceof Level level) NpcRegistry.unload(level);
        }
    }

    @SubscribeEvent
    public void tracking(PlayerEvent.StartTracking event) {
        if (CnpcBridge.isNpc(event.getTarget()))
            StealthNetwork.CHANNEL.sendTo(StatePacket.of((Mob) event.getTarget(), false, false),
                (ServerPlayer) event.getEntity());
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public void died(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide && CnpcBridge.isNpc(event.getEntity()))
            reset((Mob) event.getEntity(), "unavailable");
    }

    @SubscribeEvent
    public void update(LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity instanceof Mob) || !CnpcBridge.isNpc(entity)) return;
        Mob npc = (Mob) entity;
        StealthSettings settings = StealthSettings.cached(npc);
        // Direct NBT/script edits are detected here without making the hearing tick
        // rediscover every entity in the world.
        NpcRegistry.observe(npc, settings);
        State s = existingState(npc);
        if (!settings.enabled && s == null) return;
        if (s == null) s = state(npc);
        boolean receivedSearch = s.investigation != null && !s.investigation.mayCallCompanions;
        if ((!settings.enabled && !receivedSearch) || !npc.isAlive() || npc.isNoAi()) {
            if (!s.players.isEmpty() || s.investigation != null || s.vigilance.active() || cn.cnpcstealth.hearing.HearingController.stage(npc)>=0)
                reset(npc, settings.enabled ? "unavailable" : "disabled");
            if (settings.enabled || s.syncedSettings != settings) sync(npc, s, false);
            return;
        }
        // CNPC rebuilds its AI list after edits; reinstall our task after each rebuild.
        InvestigationAI investigationTask = s.task.get();
        if (investigationTask == null) {
            investigationTask = new InvestigationAI(npc, s);
            s.task = new WeakReference<>(investigationTask);
        }
        final InvestigationAI installedTask = investigationTask;
        if (goals(npc).getAvailableGoals().stream().noneMatch(entry -> entry.getGoal() == installedTask)) goals(npc).addGoal(0, installedTask);
        AttentionAI lookTask = s.lookTask.get();
        if (lookTask == null) {
            lookTask = new AttentionAI(npc, s);
            s.lookTask = new WeakReference<>(lookTask);
        }
        final AttentionAI installedLookTask = lookTask;
        if (goals(npc).getAvailableGoals().stream().noneMatch(entry -> entry.getGoal() == installedLookTask)) goals(npc).addGoal(0, installedLookTask);
        if (!settings.enabled) {
            // A temporary shared search also works for companions using CNPC's original perception.
            advanceInvestigation(npc, s, settings);
            refresh(npc, s, settings);
            sync(npc, s, false);
            return;
        }
        updateVigilance(npc, s, settings);
        Set<UUID> present = new HashSet<>();
        s.attention.beginTick();
        s.preAlert.beginTick();
        // Capture before accumulating this tick, so HOLD_DIRECTION preserves the original view.
        float originalYaw = npc.yHeadRot, originalPitch = npc.getXRot();
        Vec3 eyes = new Vec3(npc.getX(), npc.getY() + npc.getEyeHeight(), npc.getZ());
        for (Player player : npc.level().players()) {
            if (!player.isAlive() || player.isSpectator() || player.getAbilities().invulnerable) continue;
            if (filtersPlayer(npc, player, settings)) {
                if (s.investigation != null && !s.investigation.vigilance
                    && player.getUUID().equals(s.investigation.subject)) {
                    s.investigation = null;
                    if (npc.getTarget() == null) npc.getNavigation().stop();
                }
                continue;
            }
            present.add(player.getUUID());
            double dx = player.getX() - npc.getX(), dz = player.getZ() - npc.getZ();
            Memory memory = s.players.get(player.getUUID());
            if (memory == null && dx * dx + dz * dz > settings.distance * settings.distance) continue;
            if (memory == null) {
                memory = new Memory(); s.players.put(player.getUUID(), memory);
            }
            double mx = player.getX() - memory.x, my = player.getY() - memory.y, mz = player.getZ() - memory.z;
            boolean moving = memory.sampled && mx * mx + my * my + mz * mz > 0.0001;
            memory.x = player.getX(); memory.y = player.getY(); memory.z = player.getZ(); memory.sampled = true;
            boolean inSector = Awareness.inSector(dx, dz, npc.yHeadRot, settings.distance, settings.angle);
            Vec3 playerEyes = new Vec3(player.getX(), player.getY() + player.getEyeHeight(), player.getZ());
            boolean clearSight = dx * dx + dz * dz <= settings.distance * settings.distance
                && Math.abs(player.getY() - npc.getY()) <= Math.max(3, settings.distance * 0.5)
                && !player.isInvisible() && BlockVision.canSee(npc.level(), eyes, playerEyes);
            boolean visible = inSector && clearSight;
            memory.visible = visible;
            double previousAwareness = memory.awareness.value;
            double speed = settings.speed * (s.vigilance.active() ? settings.vigilance.multiplier : cn.cnpcstealth.hearing.HearingController.investigating(npc) ? settings.hearing.number(cn.cnpcstealth.config.HearingSettings.Option.VisualMultiplier) : 1);
            boolean crossed = memory.awareness.tick(visible, speed, moving, player.isCrouching(), player.isSprinting(),
                settings.alertPoints, settings.detectedPoints, settings.stationaryMultiplier,
                settings.sneakingMultiplier, settings.walkingMultiplier, settings.sprintingMultiplier);
            queueStage(s, player.getUUID(), memory,
                AwarenessStages.stage(memory.awareness.value, visible, settings.alertPoints, settings.detectedPoints),
                previousAwareness, memory.awareness.value, visible ? "vision" : "decay");
            s.attention.consider(player.getUUID(), playerEyes,
                inSector, clearSight, memory.awareness.value, dx * dx + dz * dz);
            s.preAlert.consider(player.getUUID(), playerEyes,
                inSector, clearSight, memory.awareness.value, dx * dx + dz * dz);
            if (crossed && !s.vigilance.active()) {
                s.investigation = investigation(npc, settings, player.getUUID(), player.position(), true);
            }
            if (memory.awareness.detected && s.investigation != null && s.investigation.subject.equals(player.getUUID()))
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
        cn.cnpcstealth.hearing.HearingController.update(npc, npc.getTarget()!=null || s.investigation!=null || s.vigilance.active() || s.players.values().stream().anyMatch(m->m.scriptStage>=1));
        refresh(npc, s, settings);
        s.preAlert.endTick(settings.preAlertBehavior, s.maximum, s.stage != 0 || npc.getTarget() != null,
            settings.alertPoints,
            eyes, originalYaw, originalPitch);
        sync(npc, s, false);
    }
    private static void speakStageTransition(Mob npc, int[] slots, StealthSettings settings) {
        if (!(npc instanceof EntityNPCInterface)) return;
        for (int slot : slots) speak((EntityNPCInterface) npc, settings, slot);
    }
    private static void speak(EntityNPCInterface npc, StealthSettings settings, int lineIndex) {
        say(npc, cn.cnpcstealth.config.DialogueSettings.Action.values()[lineIndex]);
    }
    @SubscribeEvent
    public void worldTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide) return;
        // Drain removed/dead victims too: they may no longer be in loadedEntityList.
        // Finish all damage reactions before dispatching any stage callbacks.
        for (Mob npc : new ArrayList<>(STATES.keySet())) {
            if (npc.level() != event.level) continue;
            State s = STATES.get(npc);
            if (s != null && !s.pendingDamage.isEmpty())
                commitDamage(npc, s, !npc.isRemoved());
        }
        for (Mob npc : new ArrayList<>(STATES.keySet())) {
            if (npc.level() != event.level || npc.isRemoved()) continue;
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
            if (s == null || !npc.isAlive() || npc.isNoAi() || npc.getTarget() != null
                || s.stage != 0 || !s.preAlert.controlsLook() || !StealthSettings.cached(npc).enabled) continue;
            // Vanilla's body helper clamps a moving NPC's head to its body and can undo a
            // LOOK task. Apply the saved world angles after both helpers to keep fixed
            // modes fixed even while CNPC patrol/navigation continues.
            s.preAlert.advanceTurn();
            npc.yHeadRot = s.preAlert.yaw();
            npc.setXRot(s.preAlert.pitch());
            npc.yBodyRot = s.preAlert.yaw();
            npc.setYRot(s.preAlert.yaw());
        }
    }
    private static void sync(Mob npc, State state, boolean force) {
        if (!npc.isAddedToWorld()) return;
        StealthSettings settings = StealthSettings.cached(npc);
        int tick = npc.tickCount;
        boolean full = state.syncedSettings != settings || tick < state.fullSyncTick || tick - state.fullSyncTick >= 200;
        RuntimePacket previous = state.syncedRuntime;
        if (!full && !force && tick % 5 != 0 && previous.matchesPhase(npc, state)) return;

        RuntimePacket next = RuntimePacket.of(npc, state, settings.hearing);
        if (full) {
            StealthNetwork.CHANNEL.sendToAllTracking(StatePacket.of(next, settings, false, false), npc);
            state.syncedSettings = settings;
            state.fullSyncTick = tick;
        } else if (force || !next.sameState(previous)) {
            StealthNetwork.CHANNEL.sendToAllTracking(next, npc);
        } else {
            return;
        }
        state.syncedRuntime = next;
    }

    private static final class InvestigationAI extends Goal {
        private final Mob npc;
        private final State state;
        private int repath, wanderCooldown;
        private InvestigationPlan active;
        private boolean searching;
        // CNPC uses PASSIVE=1 and PATHING=4. Look is owned independently below.
        InvestigationAI(Mob npc, State state) { this.npc = npc; this.state = state; setFlags(EnumSet.of(Goal.Flag.MOVE,Goal.Flag.JUMP)); }
        public boolean canUse() {
            return npc.isAlive() && !npc.isNoAi() && npc.getTarget() == null && state.investigation != null
                && (StealthSettings.cached(npc).enabled || !state.investigation.mayCallCompanions);
        }
        public boolean canContinueToUse() { return canUse(); }
        public void start() { active = null; }
        public void tick() {
            InvestigationPlan plan = state.investigation;
            if (plan == null) return;
            if (active != plan) { active = plan; repath = 0; searching = false; wanderCooldown = 0; }
            Vec3 p = plan.position;
            if (plan.phase() == InvestigationPlan.Phase.SEARCH) {
                if (!searching) { searching = true; npc.getNavigation().stop(); }
                if (plan.behavior == SearchBehavior.LOOK_AROUND || state.attention.position() != null) {
                    npc.getNavigation().stop();
                } else if (--wanderCooldown <= 0) {
                    wanderCooldown = 40 + npc.getRandom().nextInt(31);
                    wander(plan);
                }
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                npc.getNavigation().moveTo(p.x, p.y, p.z, 1.0);
            }
        }
        private void wander(InvestigationPlan plan) {
            for (int attempt = 0; attempt < 5; attempt++) {
                double angle = npc.getRandom().nextDouble() * Math.PI * 2;
                double radius = 1 + npc.getRandom().nextDouble() * (InvestigationPlan.SEARCH_RADIUS - 1);
                double x = plan.position.x + Math.cos(angle) * radius, z = plan.position.z + Math.sin(angle) * radius;
                Path path = npc.getNavigation().createPath(x, plan.position.y, z,0);
                if (path == null || path.getEndNode() == null) continue;
                Node end = path.getEndNode();
                // Reject partial paths ending far from the sample and destinations
                // outside the original search area. Never chase a hidden player's live position.
                double ex = end.x + 0.5, ez = end.z + 0.5;
                if (!plan.contains(ex, end.y, ez) || (ex - x) * (ex - x) + (ez - z) * (ez - z) > 2.25
                    || npc.distanceToSqr(ex, end.y, ez) < 1) continue;
                if (npc.getNavigation().moveTo(path, 0.8)) return;
            }
        }
        public void stop() {
            active = null;
            if (npc.getTarget() == null) npc.getNavigation().stop();
        }
    }

    private static final class AttentionAI extends Goal {
        private final Mob npc;
        private final State state;
        private InvestigationPlan active;
        private int scanTicks;
        private float scanYaw;
        AttentionAI(Mob npc, State state) { this.npc = npc; this.state = state; setFlags(EnumSet.of(Goal.Flag.LOOK)); }
        public boolean canUse() {
            return npc.isAlive() && !npc.isNoAi() && npc.getTarget() == null
                && (StealthSettings.cached(npc).enabled || state.investigation != null && !state.investigation.mayCallCompanions)
                && (state.preAlert.controlsLook() || state.stage > 0 && state.attention.position() != null
                    || state.investigation != null);
        }
        public boolean canContinueToUse() { return canUse(); }
        public void start() { active = null; scanTicks = 0; scanYaw = npc.yHeadRot; }
        public void tick() {
            if (state.preAlert.controlsLook()) {
                double yaw = Math.toRadians(state.preAlert.yaw()), pitch = Math.toRadians(state.preAlert.pitch());
                npc.getLookControl().setLookAt(npc.getX() - Math.sin(yaw) * Math.cos(pitch) * 4,
                    npc.getY() + npc.getEyeHeight() - Math.sin(pitch) * 4,
                    npc.getZ() + Math.cos(yaw) * Math.cos(pitch) * 4, 20, 20);
                return;
            }
            if (state.stage == 0 && state.investigation == null) return;
            Vec3 visible = state.attention.position();
            if (visible != null) {
                look(visible);
                // Reset the next scan when attention is lost again.
                scanTicks = 0; scanYaw = npc.yHeadRot;
                return;
            }
            InvestigationPlan plan = state.investigation;
            if (plan == null) return;
            if (active != plan) { active = plan; scanTicks = 0; scanYaw = npc.yHeadRot; }
            if (plan.phase() == InvestigationPlan.Phase.APPROACH) {
                look(new Vec3(plan.position.x, plan.position.y + 1, plan.position.z));
            } else {
                if (--scanTicks <= 0) {
                    scanTicks = 25 + npc.getRandom().nextInt(16);
                    scanYaw += 70 + npc.getRandom().nextFloat() * 50;
                }
                double radians = Math.toRadians(scanYaw);
                look(new Vec3(npc.getX() - Math.sin(radians) * 4, npc.getY() + npc.getEyeHeight(), npc.getZ() + Math.cos(radians) * 4));
            }
        }
        private void look(Vec3 point) {
            // Turn the body while standing so the head is not clamped at +/-75 degrees.
            // While walking, movement keeps control of body direction.
            if (npc.getNavigation().isDone()) {
                float desired = (float) Math.toDegrees(Math.atan2(point.z - npc.getZ(), point.x - npc.getX())) - 90;
                float turn = Mth.clamp(Mth.wrapDegrees(desired - npc.yBodyRot), -6, 6);
                npc.yBodyRot += turn;
                npc.setYRot(npc.yBodyRot);
            }
            npc.getLookControl().setLookAt(point.x, point.y, point.z, 20, 20);
        }
    }
}
