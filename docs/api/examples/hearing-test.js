// CNPC Java 8 Nashorn. Install on a test NPC; no Java.type() required.
// Right click: emit a decoy 8 blocks behind the NPC. Sneak + right click: reset hearing.
function init(event) {
    var s = event.npc.ai.getStealth();
    s.setEnabled(true);
    s.setHearingEnabled(true);
    s.setHearingBaseSuspicion(40);
    s.setHearingInvestigationPoints(15);
    s.setHearingPreReaction(1);
    s.setHearingInvestigationBehavior(2);
    s.setHearingArrivalBehavior(1);
    s.setHearingSearchSeconds(8);
    s.setHearingCallCompanions(false);
    s.setDialogue("noise_heard", 0, "嗯？什么声音？", "minecraft:block.note.harp");
    s.setDialogue("noise_heard", 1, "那边有动静。", "minecraft:block.note.bell");
    s.setDialogue("hearing_start", 0, "过去看看。", "");
    s.setDialogue("hearing_arrive", 0, "声音是从这里传来的……", "");
    s.setDialogue("hearing_end", 0, "暂时没有发现。", "");
    s.setDialogue("corpse_found", 0, "有人倒下了！", "");
    s.setDialogue("called_by_companion", 0, "收到，我来检查。", "");
}

function interact(event) {
    var s = event.npc.ai.getStealth();
    if (event.player.isSneaking()) {
        s.clearAllHearing();
        event.npc.sayTo(event.player, "听觉记录已清除。");
        return;
    }
    var yaw = event.npc.getRotation() * Math.PI / 180;
    s.emitNoise(event.npc.getX() + Math.sin(yaw) * 8,
                event.npc.getY() + 1, event.npc.getZ() - Math.cos(yaw) * 8, "decoy", 1);
}

function stealthHearingStageChanged(event) {
    print("[hearing] " + event.sourceId + " stage=" + event.stage
        + (event.entering ? " enter" : " exit") + " suspicion=" + event.suspicion);
}
function stealthHearingInvestigationStart(event) {
    print("[hearing] investigate " + event.x + ", " + event.y + ", " + event.z);
}
function stealthHearingInvestigationEnd(event) {
    print("[hearing] finished: " + event.reason);
}
// Optional cancellation:
// function stealthNoiseHeard(event) {
//     if (event.category == "other") event.setCanceled(true);
// }
