// CNPC 1.12.2：加载到“脚本物品”的 ECMAScript 脚本页，启用 init、interact。
// 自动设置末影之眼外观和“幸存者感知”名称；右键感知周围存活的 CNPC。
// NPC 需关闭“药水免疫”，原版发光轮廓对周围玩家均可见。
var SENSE_RADIUS = 8;          // 球形半径，单位：格；隔墙同样生效。
var GLOW_SECONDS = 8;          // 发光持续时间，CNPC addPotionEffect 使用秒。
var COOLDOWN_SECONDS = 8;      // 按玩家共享冷却，换物品、重新登录均保留剩余冷却。
var COOLDOWN_KEY = "cnpcstealth.survivorSense.readyTick";

function init(event) {
    var item = event.item;
    var model = "minecraft:ender_eye";
    // CNPC 的外观编号全局共享，选择空闲编号，避免覆盖其他脚本物品。
    var textureId = 1;
    while (item.hasTexture(textureId) && String(item.getTexture(textureId)) !== model) {
        textureId++;
    }
    item.setTexture(textureId, model);
    item.setItemDamage(textureId);
    item.setColor(0xFFFFFF);
    item.setCustomName("§a幸存者感知");
    item.setMaxStackSize(1);
    item.setDurabilityShow(false);
    item.setLore([
        "§7右键：使 " + SENSE_RADIUS + " 格内的 NPC 发光 " + GLOW_SECONDS + " 秒",
        "§7冷却：" + COOLDOWN_SECONDS + " 秒"
    ]);
}

function interact(event) {
    // 右键空气、方块、实体均可使用，并取消此次默认交互。
    event.setCanceled(true);
    var player = event.player;
    var world = player.getWorld();
    var data = player.getStoreddata();
    var now = Number(world.getTotalTime());
    var readyTick = data.has(COOLDOWN_KEY) ? Number(data.get(COOLDOWN_KEY)) : 0;
    if (readyTick > now) {
        player.message("§7幸存者感知冷却中，剩余 "
            + ((readyTick - now) / 20).toFixed(1) + " 秒。");
        return;
    }

    // 冷却使用游戏 tick，与药水效果保持一致；暂停游戏时暂停倒计时。
    data.put(COOLDOWN_KEY, now + COOLDOWN_SECONDS * 20);
    var npcs = world.getNearbyEntities(player.getPos(), Math.ceil(SENSE_RADIUS), 2);
    var radiusSquared = SENSE_RADIUS * SENSE_RADIUS;
    var count = 0;
    for (var i = 0; i < npcs.length; i++) {
        var npc = npcs[i];
        if (!npc.isAlive() || npc.getHealth() <= 0) continue;
        // getNearbyEntities 是方形查询，补充距离判定以得到真正的球形范围。
        var dx = npc.getX() - player.getX();
        var dy = npc.getY() - player.getY();
        var dz = npc.getZ() - player.getZ();
        if (dx * dx + dy * dy + dz * dz > radiusSquared) continue;
        npc.addPotionEffect(24, GLOW_SECONDS, 0, false); // 24 = 发光；不显示药水粒子。
        count++;
    }
    // 发光为原版效果，周围玩家也能看见；空范围使用同样进入冷却。
    player.message("§a幸存者感知：已标记 " + count + " 个 NPC，持续 " + GLOW_SECONDS + " 秒。");
}
