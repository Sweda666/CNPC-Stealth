// Paste into an enabled CNPC ECMAScript script tab.
// Every NPC callback can access the live API without importing a Java class:
// var stealth = event.npc.ai.getStealth();
// stealth.setSpeed(25);
// stealth.setPreAlertBehavior(stealth.PRE_ALERT_TRACK_PLAYER);
// stealth.getAwareness(event.player); // callbacks with a non-null player

function stealthStageChanged(event) {
    print("[Stealth] " + event.playerUUID + " stage " + event.stage
        + (event.entering ? " enter" : " exit") + " awareness=" + event.awareness
        + " reason=" + event.reason);
}

function stealthStage0Enter(event) { }
function stealthStage0Exit(event) { }
function stealthStage1Enter(event) { }
function stealthStage1Exit(event) { }
function stealthStage2Enter(event) { }
function stealthStage2Exit(event) { }
