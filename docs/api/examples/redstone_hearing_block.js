// 放入 CNPC 脚本方块的 ECMAScript 脚本页，启用 redstone 事件。
// 红石从 0 变为有信号时发声一次；断电或保持通电均不重复发声。
// NPC 需启用潜行警觉、声音警觉及匿名声音；实际范围和反应遵循 NPC 的听觉设置。
var NOISE_VOLUME = 4.0; // 声音线索强度，影响距离和疑心增长；模组默认上限为 4。
var SOUND_ID = "minecraft:block.note.bell"; // 玩家听到的音效；空字符串表示静音线索。

function redstone(event) {
    if (event.power <= 0 || event.prevPower > 0) return;

    var block = event.block;
    var world = block.getWorld();
    // 128 是模组支持的最大听觉距离，仅用于寻找一个提供广播 API 的 NPC。
    var npcs = world.getNearbyEntities(block.getPos(), 128, 2);
    if (npcs.length > 0) {
        // emitNoise 会向整个世界的听者分发一次，避免对每个 NPC 重复广播。
        var stealth = npcs[0].ai.getStealth();
        stealth.emitNoise(block.getX() + 0.5, block.getY() + 0.5,
                          block.getZ() + 0.5, "decoy", NOISE_VOLUME);
    }

    // CNPC 此方法仅发送客户端音效包，不会重复增加服务端的听觉疑心。
    if (SOUND_ID !== "") world.playSoundAt(block.getPos(), SOUND_ID, 1.0, 1.0);
}
