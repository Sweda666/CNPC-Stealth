// 加载到一个 NPC 的 ECMAScript 脚本标签中。
// 普通空手右键：在 NPC 身后 8 格生成声音线索；潜行右键：清除记录。
// 预设只应用一次，之后可直接在编辑页调整参数。
var PRESET_KEY = "cnpcstealth.hearing.simple.v1";

function init(event) {
    var npc = event.npc;
    if (npc.getStoreddata().has(PRESET_KEY)) return;
    var s = npc.ai.getStealth();
    s.edit(function (cfg) {
        cfg.enable().hearing().enable().range(32)
            .set("RangeMultiplier", 1).set("BaseSuspicion", 20).set("GainMultiplier", 1)
            .set("InvestigationPoints", 15).set("DecayDelay", 5)
            .set("PreReaction", 1).set("InvestigationBehavior", 2)
            .set("ArrivalBehavior", s.SEARCH_WANDER_AND_LOOK).set("SearchSeconds", 6)
            .set("CallCompanions", 0).set("HearAnonymous", 1)
            .set("ShowIcon", 1).set("RelatedPlayersOnly", 0);
    });
    s.setDialogue("noise_heard", 0, "嗯？什么声音？", "minecraft:block.note.harp");
    s.setDialogue("noise_heard", 1, "那边好像有动静。", "minecraft:block.note.bell");
    s.setDialogue("hearing_start", 0, "过去检查一下。", "");
    s.setDialogue("hearing_arrive", 0, "声音是从这里传来的……", "");
    s.setDialogue("hearing_end", 0, "暂时没有发现。", "");
    npc.getStoreddata().put(PRESET_KEY, true);
}

function interact(event) {
    var npc = event.npc;
    var s = npc.ai.getStealth();
    if (event.player.isSneaking()) {
        s.clearAllHearing();
        event.player.message("§a听觉疑心和调查已清除。");
        return;
    }
    var yaw = npc.getRotation() * Math.PI / 180;
    s.noise(npc.getX() + Math.sin(yaw) * 8, npc.getY() + 1,
            npc.getZ() - Math.cos(yaw) * 8, 1);
    event.player.message("§e已发出身后 8 格的声音线索。当前疑心："
        + s.hearing().getSuspicion().toFixed(1) + "（本次声音将在 tick 末尾处理）");
}

function stealthHearingStageChanged(event) {
    print("[听觉测试] " + (event.entering ? "进入" : "退出") + "第"
        + event.stage + "阶段，疑心=" + event.suspicion.toFixed(1));
}
