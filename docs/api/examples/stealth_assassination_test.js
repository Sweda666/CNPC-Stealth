// CNPC 1.12.2 / ECMAScript. Load this file in ONE enabled NPC script tab.
// Survival/adventure: sneak behind the NPC and hit it within 2.75 blocks.
// Right click: status. Sneak + right click: reset this NPC's awareness.
var STEALTH_TEST = {
    applyPresetOnce: true,
    presetVersion: "1",
    range: 2.75,
    rearHalfAngle: 60,
    requireSneaking: true,
    debugStages: true,
    showFailure: true
};
var PRESET_KEY = "cnpcstealth.assassination_test.preset";
var KILL_KEY = "cnpcstealth.assassination_test.attacker";

function init(event) {
    var npc = event.npc;
    npc.getTempdata().remove(KILL_KEY);
    if (!STEALTH_TEST.applyPresetOnce
        || String(npc.getStoreddata().get(PRESET_KEY)) === STEALTH_TEST.presetVersion) return;

    var stealth = npc.ai.getStealth();
    stealth.setEnabled(true);
    stealth.setDistance(16);
    stealth.setAngle(100);
    stealth.setSpeed(25);
    stealth.setAlertPoints(35);
    stealth.setDetectedPoints(100);
    stealth.setStationaryMultiplier(0.15);
    stealth.setSneakingMultiplier(0.35);
    stealth.setWalkingMultiplier(1);
    stealth.setSprintingMultiplier(40);
    stealth.setPreAlertBehavior(stealth.PRE_ALERT_TURN_ONCE);
    stealth.setSearchBehavior(stealth.SEARCH_WANDER_AND_LOOK);
    stealth.setShowAwarenessIcon(true);
    stealth.setIconSize(16);
    stealth.setIconOffset(12);
    stealth.setHideIconInCombat(true);
    var lines = ["嗯？", "大概是风吧。", "那里有人？", "再找找……", "发现你了！"];
    for (var slot = 0; slot < lines.length; slot++) {
        stealth.setStageLine(slot, lines[slot]);
        stealth.setStageSound(slot, "minecraft:entity.villager.ambient");
    }
    npc.getStoreddata().put(PRESET_KEY, STEALTH_TEST.presetVersion);
}

function interact(event) {
    var player = event.player;
    var stealth = event.npc.ai.getStealth();
    event.setCanceled(true);
    if (player.isSneaking()) {
        // Reset every player so an old combat target cannot spoil the next test.
        stealth.clearAllAwareness();
        player.message("§a[潜行测试] 已清空该 NPC 的全部警觉度和战斗记忆。");
        return;
    }
    player.message("§e[潜行测试] 警觉值=" + stealth.getAwareness(player).toFixed(1)
        + "，阶段=" + stageName(stealth.getStage(player))
        + "，发现记忆=" + stealth.isDetected(player));
    player.message("§7潜行，从背后靠近至 " + STEALTH_TEST.range + " 格内后近战攻击。潜行右键可重置。");
}

function damaged(event) {
    var npc = event.npc;
    npc.getTempdata().remove(KILL_KEY);
    var player = event.source;
    // Only a direct player melee hit qualifies, including its normal damage pipeline.
    if (player == null || player.getType() !== 1 || event.damage <= 0
        || event.damageSource.isProjectile() || String(event.damageSource.getType()) !== "player") return;
    var stealth = npc.ai.getStealth();
    var failure = assassinationFailure(npc, player, stealth);
    if (failure !== "") {
        if (STEALTH_TEST.showFailure) player.message("§c[暗杀未触发] " + failure);
        return;
    }
    // Preserve the original attacker, loot and normal CNPC death/respawn flow.
    // Success is announced only by died(), after the lethal hit is confirmed.
    npc.getTempdata().put(KILL_KEY, player.getUUID());
    event.damage = Math.max(1000, (npc.getHealth() + npc.getMaxHealth()) * 100);
}

function assassinationFailure(npc, player, stealth) {
    if (player.getGamemode() !== 0 && player.getGamemode() !== 2) return "请使用生存或冒险模式。";
    if (!stealth.getEnabled()) return "该 NPC 的潜行 AI 尚未启用。";
    if (STEALTH_TEST.requireSneaking && !player.isSneaking()) return "需要按住潜行键。";
    if (stealth.isDetected(player) || stealth.getStage(player) >= stealth.STAGE_ONE)
        return "该 NPC 对你已达到第一阶段；先躲藏或潜行右键重置。";
    if (stealth.getNpcStage() >= stealth.STAGE_TWO || npc.getAttackTarget() != null)
        return "该 NPC 正处于战斗状态。";

    var dx = player.getX() - npc.getX();
    var dy = player.getY() - npc.getY();
    var dz = player.getZ() - npc.getZ();
    if (dx * dx + dy * dy + dz * dz > STEALTH_TEST.range * STEALTH_TEST.range)
        return "距离过远，需要靠近至 " + STEALTH_TEST.range + " 格内。";
    var horizontal = Math.sqrt(dx * dx + dz * dz);
    if (horizontal < 0.05) return "请站在 NPC 背后，避免与其重叠。";
    // Minecraft yaw: 0 faces +Z, 90 faces -X. Use the public NPC body rotation API.
    var yaw = npc.getRotation() * Math.PI / 180;
    var dot = (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / horizontal;
    if (dot > -Math.cos(STEALTH_TEST.rearHalfAngle * Math.PI / 180) + 0.000001)
        return "需要站在 NPC 背后的扇区内。";
    return "";
}

function died(event) {
    var data = event.npc.getTempdata();
    var attacker = data.get(KILL_KEY);
    data.remove(KILL_KEY);
    var player = event.source;
    if (attacker == null || player == null || player.getType() !== 1
        || String(attacker) !== String(player.getUUID())) return;
    player.message("§a[暗杀成功] " + event.npc.getName());
    player.playSound("minecraft:entity.player.attack.crit", 0.7, 1.2);
}

function tick(event) {
    // A later script/mod may cancel the lethal hit. Do not retain a stale killer.
    event.npc.getTempdata().remove(KILL_KEY);
}

function stageName(stage) {
    return stage < 0 ? "未察觉" : "第" + stage + "阶段";
}

function stealthStageChanged(event) {
    if (!STEALTH_TEST.debugStages || !event.npc.isAlive()) return;
    var text = "[警觉测试] " + (event.entering ? "进入" : "退出") + stageName(event.stage)
        + "，" + Number(event.previousAwareness).toFixed(1) + " → " + Number(event.awareness).toFixed(1)
        + "，原因=" + event.reason;
    if (event.player != null) event.player.message("§7" + text);
    print(text + "，player=" + event.playerUUID);
}
