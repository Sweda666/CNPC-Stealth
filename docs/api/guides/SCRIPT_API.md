# CNPC Stealth 1.12.0 脚本 API

适用于 Forge 1.12.2 + 官方 CustomNPCs 1.12.2 (05Jul20)。在 NPC 的脚本编辑器启用脚本，语言选择 ECMAScript。下面的回调函数可直接写在 NPC 的脚本标签内，不需要给 CNPC 的事件下拉列表增加项目。脚本库中声明的同名函数也会被 CNPC 加载。

## 直接使用

```javascript
function init(event) {
    var stealth = event.npc.ai.getStealth();
    stealth.setEnabled(true);
    stealth.setDistance(20);
    stealth.setSpeed(25);
    stealth.setPreAlertBehavior(stealth.PRE_ALERT_TRACK_PLAYER);
}
```

`event.npc.ai.getStealth()` 返回该 NPC 的实时 `NpcStealth` 对象，直接提供本文全部配置和警觉度方法，无需 `Java.type()`。`event.npc.getAi().getStealth()` 同样适用；所有 NPC 事件及潜行阶段事件都使用这一入口。CNPC 原有的 `npc.ai` 方法仍可照常使用。

直接调用 `stealth.setDistance(24)` 等单项 setter 会立即提交并保存。`stealth.resetSettings()` 恢复全部默认设置，包括关闭潜行 AI。

多项配置推荐用 `edit(fn)`。回调内只修改传入的草稿，正常返回后保存并同步一次；如果造成 AI 设置变化，只重置一次。回调抛错或发现同一 NPC 的实时配置已被其他调用改动时，草稿不提交；回调自行触发的其他操作不回滚。

```javascript
function init(event) {
    var s = event.npc.ai.getStealth();
    s.edit(function (cfg) {
        cfg.enable().vision(24, 100).points(35, 100);
        cfg.hearing().enable().range(32).set("BaseSuspicion", 20);
    });
}
```

草稿 `vision(distance, angle)` 设置视野距离和角度，`points(alert, detected)` 设置两个阶段阈值。草稿 `hearing().get(name)` / `set(name, value)` 使用下文相同的听觉选项名和数值约定；全局听觉选项仍只从配置文件读取。

获取实时对象并不自动启用潜行 AI。旧入口 `Java.type("cn.cnpcstealth.api.StealthAPI").get(event.npc)` 保持兼容，返回相同类型的实时对象；Java 附属模组仍可调用 `StealthAPI.get(npc)`。`get` 接受 CNPC 的 `ICustomNpc` 包装对象及原生 `EntityNPCInterface`。

配置会写入该 NPC 的存档并同步给追踪该 NPC 的客户端；重开编辑页读取相同数据。改变 AI 设置会清空该 NPC 对所有玩家的警觉度、排查和相关战斗目标，并为已有的阶段排队退出事件。只改图标或台词设置会保留当前 AI 状态。重复提交相同的 AI 设置也会保留状态。

这些操作在服务器主线程执行；NPC 的 `init`、`tick`、`interact` 和下面的警觉回调均适用。异步线程调用会抛出带原因的异常。

透明方块视线规则统一由服务端 `config/cnpcstealth.cfg` 控制，覆盖玩家、尸体和跟踪检测，详见 [全局视线配置](GLOBAL_VISION.md)。它不属于单个 NPC 配置，脚本设置警觉度也不会改变全局方块列表。

## 所有编辑项的读写

下表中的方法均可通过 `stealth` 对象直接调用。布尔项除 `getX()` 外也支持 `isX()`。

| 编辑项 | 读取 | 修改 | 类型 / 范围 |
| --- | --- | --- | --- |
| 启用潜行 AI | `getEnabled()` | `setEnabled(value)` | boolean |
| 视觉过滤友好玩家 | `getIgnoreFriendlyPlayers()` | `setIgnoreFriendlyPlayers(value)` | boolean，默认 false |
| 视觉过滤中立玩家 | `getIgnoreNeutralPlayers()` | `setIgnoreNeutralPlayers(value)` | boolean，默认 false |
| 警觉距离 | `getDistance()` | `setDistance(value)` | double，1–128 |
| 警觉角度 | `getAngle()` | `setAngle(value)` | double，1–360 |
| 警觉速度 | `getSpeed()` | `setSpeed(value)` | double，1–1000 |
| 第一阶段点数 | `getAlertPoints()` | `setAlertPoints(value)` | 完整有符号 32 位整数 |
| 第二阶段点数 | `getDetectedPoints()` | `setDetectedPoints(value)` | 完整有符号 32 位整数 |
| 第一阶段前行为 | `getPreAlertBehavior()` | `setPreAlertBehavior(id)` | int，0–3 |
| 到达后的检查行为 | `getSearchBehavior()` | `setSearchBehavior(id)` | int，0–3 |
| 检查时呼唤同伴 | `getCallCompanionsOnSearch()` | `setCallCompanionsOnSearch(value)` | boolean，默认 false |
| 发现敌人后的行为 | `getDetectedBehavior()` | `setDetectedBehavior(id)` | int，0–1，默认 0 |
| 呼唤同伴范围（半径） | `getCompanionCallRadius()` | `setCompanionCallRadius(value)` | double，0–128 格，默认 16，0 表示不呼唤 |
| 启用尸体警惕 AI | `getVigilanceEnabled()` | `setVigilanceEnabled(value)` | boolean，默认 false |
| 警惕检查预设 | `getVigilanceBehavior()` | `setVigilanceBehavior(id)` | int，0–3，沿用 SEARCH 常量，默认 0 |
| 警惕时呼唤同伴 | `getVigilanceCallCompanions()` | `setVigilanceCallCompanions(value)` | boolean，默认 false |
| 警惕积累倍率 | `getVigilanceMultiplier()` | `setVigilanceMultiplier(value)` | double，1–1000，默认 2 |
| 同一尸体警惕时间 | `getVigilanceDuration()` | `setVigilanceDuration(value)` | double，秒，0.05–86400，默认 30 |
| 同一尸体触发 CD | `getVigilanceCooldown()` | `setVigilanceCooldown(value)` | double，秒，0–86400，默认 60 |
| 显示警觉图标 | `getShowAwarenessIcon()` | `setShowAwarenessIcon(value)` | boolean |
| 图标大小 | `getIconSize()` | `setIconSize(value)` | int，8–32 |
| 图标上移 | `getIconOffset()` | `setIconOffset(value)` | int，0–48 |
| 战斗时隐藏图标 | `getHideIconInCombat()` | `setHideIconInCombat(value)` | boolean |
| 静止倍率 | `getStationaryMultiplier()` | `setStationaryMultiplier(value)` | double，0–1000 |
| 潜行移动倍率 | `getSneakingMultiplier()` | `setSneakingMultiplier(value)` | double，0–1000 |
| 普通移动倍率 | `getWalkingMultiplier()` | `setWalkingMultiplier(value)` | double，0–1000 |
| 疾跑倍率 | `getSprintingMultiplier()` | `setSprintingMultiplier(value)` | double，0–1000 |
| 指定槽位台词 | `getStageLine(slot)` | `setStageLine(slot, text)` | String，至多 128 个 UTF-16 单元 |
| 指定槽位音效 | `getStageSound(slot)` | `setStageSound(slot, sound)` | String，同上；通常为 `namespace:id` |
| 全部台词 | `getStageLines()` | `setStageLines(lines)` | 长度为 5 的 `String[]` |
| 全部音效 | `getStageSounds()` | `setStageSounds(sounds)` | 长度为 5 的 `String[]` |

所有 double 值应为有限数值。范围、行为编号、槽位或文本长度有误时抛出 `IllegalArgumentException`，本次配置保持原值。阶段点数不限制大小顺序。台词和音效使用空字符串或 `null` 清空；数组长度必须为 5，数组内部允许 `null`。读取数组返回独立副本。

```javascript
function interact(event) {
    var stealth = event.npc.ai.getStealth();
    stealth.setShowAwarenessIcon(!stealth.getShowAwarenessIcon());
    event.npc.say("警觉速度：" + stealth.getSpeed());
}
```

行为、阶段与台词常量可通过实时对象读取，例如 `stealth.PRE_ALERT_TRACK_PLAYER`、`stealth.STAGE_ONE` 和 `stealth.LINE_ZERO_ENTER`。旧 `StealthAPI` 上的同名常量也保留：

| 常量 | 值 | 含义 |
| --- | --- | --- |
| `PRE_ALERT_NONE` | 0 | 无逻辑 |
| `PRE_ALERT_TURN_ONCE` | 1 | 转向一次后保持 |
| `PRE_ALERT_TRACK_PLAYER` | 2 | 持续注视玩家 |
| `PRE_ALERT_HOLD_DIRECTION` | 3 | 保持原角度 |
| `SEARCH_LOOK_AROUND` | 0 | 四处转头 |
| `SEARCH_WANDER_AND_LOOK` | 1 | 随机走动并转头 |
| `SEARCH_NONE` | 2 | 到达后结束本轮排查，恢复 CNPC 原有行为 |
| `SEARCH_RANDOM` | 3 | 每轮在四处转头、随机走动并转头中等概率抽选一次 |
| `DETECTED_NONE` | 0 | 不额外呼唤；敌对 NPC 仍正常开战 |
| `DETECTED_CALL_COMPANIONS` | 1 | 发现时呼唤同伴协助战斗 |
| `LINE_ZERO_ENTER` | 0 | 第零阶段进入台词 / 音效 |
| `LINE_ZERO_EXIT` | 1 | 第零阶段退出台词 / 音效 |
| `LINE_ONE_ENTER` | 2 | 第一阶段进入台词 / 音效 |
| `LINE_ONE_EXIT` | 3 | 第一阶段退出台词 / 音效 |
| `LINE_TWO_ENTER` | 4 | 第二阶段进入台词 / 音效 |

搜索行为保留原有编号 0 / 1；新增无行为为 2、随机为 3。随机结果在建立本次排查时固定，到达后执行，被呼唤的同伴使用各自的检查预设。

呼唤范围通过 `stealth.setCompanionCallRadius(24.5)` 设置，默认为 **16 格球形半径**；以呼唤者为中心，两种呼唤共用该半径，支持 0–128 格的小数，0 表示不呼唤。旧存档缺少该字段时默认 16。限定同世界、已加载、存活、AI 启用、同阵营编号的 NPC；正在战斗的同伴保留原目标。检查呼唤在建立排查、开始前往最后发现位置时发出，每轮一次；已有排查或发现记忆的同伴保留自己的任务。同伴仅获得固定检查位置，原有按玩家警觉值保持，仍需自行看见玩家并积累；因此共享排查本身不触发玩家阶段钩子，但整体 AI 阶段为 1。

发现呼唤每轮发现记忆一次；同伴还须对该玩家阵营敌对。收到目标后按同伴自己的第二阶段点数确认发现，交给 CNPC 战斗 AI，并产生原因为 `companion` 的阶段进入钩子及对应阶段台词。已有其他玩家的警觉值保持。同伴收到呼唤后不会转发本次呼唤；以后自己新发现玩家时可正常呼唤。未开启潜行 AI 的同伴也可接收临时排查与战斗目标，保持 CNPC 原有索敌、不创建按玩家警觉记录，也不触发潜行阶段事件。两项设置默认关闭，修改会重置当前 AI 状态。

第二阶段退出有脚本钩子；编辑页的台词槽位仍为上述五个。

## 对指定玩家的警觉度

以下方法属于 `NpcStealth`。`player` 可以是 CNPC `IPlayer`、原生 `EntityPlayer`、`java.util.UUID`、UUID 字符串，或与 NPC 在同一世界的在线玩家名。

| 方法 | 效果 |
| --- | --- |
| `getAwareness(player)` | 该 NPC 对该玩家的当前警觉值；没有记录时返回 0 |
| `setAwareness(player, value)` | 设置该玩家的警觉值，同时更新战斗发现状态、排查、整体状态和客户端提示 |
| `addAwareness(player, amount)` | 在现值上增加 amount；负数表示减少，结果最低为 0 |
| `clearAwareness(player)` | 清除该玩家的警觉度、发现记忆及其排查；其他玩家的值保留 |
| `clearAllAwareness()` | 清除所有玩家的警觉度、发现记忆和排查 |
| `getStage(player)` | 对该玩家按警觉值划分的阶段：-1 / 0 / 1 / 2 |
| `isDetected(player)` | 对该玩家是否还保留完整发现 / 战斗记忆 |
| `getMaximumAwareness()` | NPC 对所有玩家警觉值的最大值 |
| `getNpcStage()` | NPC 整体 AI / 图标阶段：平静 0、排查 1、发现记忆 2 |

`setAwareness` 接受非负有限值，上限为 `max(0, 第二阶段点数)`，超出时取上限。值设为 0 等价于清除该玩家；设到第二阶段阈值会确认发现，降低到该阈值以下会立即撤销该玩家的发现记忆，并清除由其引起的战斗目标。跨过第一阶段时会按该玩家的位置建立排查。友好 NPC 保留阵营规则；脚本设置警觉值本身不将阵营改为敌对。

`setAwareness` 和 `addAwareness` 要求已启用潜行 AI，玩家应在 NPC 所在世界、存活、非旁观且可受伤害。这与自然检测的玩家筛选一致。`getAwareness`、`getStage`、`isDetected` 和 `clearAwareness` 支持不在线的 UUID；玩家名查询需玩家在线。玩家对象来自其他世界时会报错。`clearAllAwareness` 和配置 API 也适用于尚未启用潜行 AI 的 NPC。

数值变化立即生效，但不会冻结后续自然积累或衰减。当前警觉度和战斗记忆只在内存中保存，不跨重启持久化。脚本写入警觉度不代表真正看到了玩家，也不会让 NPC 获得穿墙视线。

`getStage(player)` 的 `-1` 表示未察觉，和已开始察觉的第零阶段有区别。常量为 `stealth.UNAWARE`、`stealth.STAGE_ZERO`、`stealth.STAGE_ONE`、`stealth.STAGE_TWO`。阶段钩子按这个玩家的警觉值触发；自然丢失视线后，警觉值可能已经退回较低阶段，但 `isDetected(player)` 仍在 10 秒战斗记忆期间返回 true，NPC 的整体图标也可能保持红色。

```javascript
// 测试玩家使用生存模式。
function interact(event) {
    var stealth = event.npc.ai.getStealth();
    stealth.setEnabled(true);
    var value = stealth.getAwareness(event.player);
    stealth.addAwareness(event.player, 10);
    event.npc.say("警觉值：" + value + " → " + stealth.getAwareness(event.player));
}
```

## 阶段事件钩子

每个事件都属于一个 **NPC × 玩家** 组合。两名玩家分别跨过阈值时各自触发，不受另一个玩家的最高警觉值遮蔽。可只写统一钩子，或只写需要的具体钩子；同时声明时二者都会执行。

| 回调函数名 | 时机 |
| --- | --- |
| `stealthStageChanged(event)` | 每一次进入或退出阶段边界时执行 |
| `stealthStage0Enter(event)` | 从未察觉开始察觉玩家，包括首次可见 tick |
| `stealthStage0Exit(event)` | 警觉归零并结束本轮察觉，或记录被清除 |
| `stealthStage1Enter(event)` | 向上达到第一阶段点数 |
| `stealthStage1Exit(event)` | 向下退到第一阶段点数以下，或记录被清除 |
| `stealthStage2Enter(event)` | 向上达到第二阶段点数，或受到玩家有效伤害且结算后存活而暴露 |
| `stealthStage2Exit(event)` | 向下退到第二阶段点数以下，或记录被清除 |

采用与已有台词相同的累计边界规则：**升阶段只触发进入，退阶段只触发退出**。例如第零阶段升到第一阶段只执行 `stealthStage1Enter`，随后退回第零阶段只执行 `stealthStage1Exit`，不重播 `stealthStage0Enter`。从未察觉直接跳到第二阶段依次进入 0、1、2；从第二阶段清零依次退出 2、1、0。连续同一阶段不重复触发；归零后再看到玩家会重新进入第零阶段。

当阶段点数为负数或逆序时，按当前实际阶段从 -1 / 0 / 1 / 2 中判定，跨过的边界按上述顺序分发。无警觉记录时为 -1，即使阈值为负数也不会自行进入阶段。

事件在**服务器世界 tick 末尾**、自然积累及 AI 状态更新完成后分发。对每个边界先执行统一钩子，再执行具体钩子，遍历该 NPC 的脚本标签。回调中再次调用 setter，其数值立即生效，新增阶段事件在该 NPC 的下一次分发批次执行，避免递归调用同一个脚本引擎。单 NPC 每 tick 最多处理 128 次阶段变化，多余变化顺延且不合并丢失。事件不是可取消事件。

受伤暴露也在世界 tick 末尾确认：伤害经护甲和吸收处理后仍大于 0、事件未被取消，且 NPC 仍存活，才产生 `damage` 阶段变化、台词、音效和同步。直接死亡的 NPC 跳过该次受伤暴露；受到致命伤害但通过免死机制继续存活时正常暴露。同一 tick 对同一 NPC 的多次受击按攻击玩家分别合并，若 NPC 在该 tick 内死亡则跳过所有尚未提交的受伤暴露。此规则适用于近战与远程攻击，受伤反应最多延后一 tick。自然视野及脚本主动设置产生的阶段变化照常处理；死亡清理已有警觉记录仍可能发出 `unavailable` 原因的退出事件。

事件是不可变快照；例如同一 tick 先设置 100 再清零，会依次收到进入与退出事件，收到较早的事件时实时 API 可能已经是之后的值。`previousStage/newStage` 表示整次变化的起点和终点：直接从 -1 到 2 时，三个进入事件均携带 -1 / 2，`stage` 分别为 0、1、2。

| 字段 | 含义 |
| --- | --- |
| `event.npc` | CNPC `ICustomNpc` |
| `event.player` | CNPC `IPlayer`；玩家已离线或离开世界时为 null |
| `event.playerUUID` | 玩家 UUID 字符串，总是存在 |
| `event.stage` | 本次进入 / 退出的边界：0、1 或 2 |
| `event.entering` / `event.exiting` | 本次是否进入 / 退出 |
| `event.previousStage` / `event.newStage` | 本次警觉变化前后的阶段，允许 -1 |
| `event.previousAwareness` / `event.awareness` | 本次警觉变化前后的数值 |
| `event.reason` | 变化原因，见下表 |
| `event.API` | CNPC 原生 `NpcAPI`，与其他 CNPC 事件相同 |

| reason | 来源 |
| --- | --- |
| `vision` | 自然看见玩家并积累 |
| `decay` | 失去视线后衰减 |
| `damage` | 玩家造成有效伤害，NPC 在结算后存活并暴露攻击者 |
| `companion` | 收到同阵营 NPC 的发现呼唤，确认敌对玩家 |
| `script` | 脚本设置、增减或清除指定玩家 |
| `settings` | 编辑页 / 脚本改变 AI 配置，清空已有警觉记录 |
| `reset` | 清除全部警觉记录，或 Java 侧直接重置控制器 |
| `unavailable` | 玩家死亡、离线、换世界、转为不参与检测，或 NPC 死亡 / AI 停用 |
| `disabled` | 外部直接关闭潜行 AI，控制器清理记录 |

卸载世界 / NPC、关服或重启不额外启动已经卸载的 NPC 脚本；警觉记录随内存清理。

```javascript
// 统一事件示例：建议先用这一段检查时机和玩家身份。
function stealthStageChanged(event) {
    print("[Stealth] player=" + event.playerUUID
        + " stage=" + event.stage
        + (event.entering ? " enter" : " exit")
        + " value=" + event.awareness
        + " reason=" + event.reason);
}

function stealthStage0Enter(event) {
    // 首次察觉但尚未确定玩家身份。
}
function stealthStage0Exit(event) {
    // 本轮察觉结束。
}
function stealthStage1Enter(event) {
    if (event.player != null) event.npc.sayTo(event.player, "那里有动静……");
}
function stealthStage1Exit(event) {
    // 已退回第一阶段以下。
}
function stealthStage2Enter(event) {
    if (event.player != null) event.npc.sayTo(event.player, "发现你了！");
}
function stealthStage2Exit(event) {
    // 警觉值退出第二阶段；自然战斗记忆可能仍保留。
    print("第二阶段退出：" + event.playerUUID);
}
```

Java 附属模组也可通过 `NpcAPI.Instance().events()` 注册 `AwarenessStageEvent` 监听器；该事件和 NPC 脚本使用同一份快照。

## 警惕阶段与脚本尸体

同时启用潜行 AI 和尸体警惕 AI 后，视野内出现同阵营、可复活、未隐藏的真实尸体，或存活但 `fakeAlive == false` 的同阵营 NPC，都会触发独立警惕检查。两者均需非隐身、在扇形内且无遮挡。真实死亡优先判断，仍保留复活和隐藏尸体的限制。

警惕是 NPC 级的第一阶段下限，不向任意玩家凭空添加警觉值或发现标记。`getNpcStage()` 至少为 1（战斗为 2），`getStage(player)` 仍反映该玩家的实际阶段。普通每秒积累量额外乘警惕倍率。计时和 CD、独立检查及同伴行为的完整规则见 [警惕说明](VIGILANCE.md)。

| `stealth` 方法 | 返回值 |
| --- | --- |
| `isVigilant()` | boolean，当前是否仍在警惕持续时间内；战斗可暂时覆盖行为 |
| `getVigilanceRemainingSeconds()` | double，剩余秒数，未警惕为 0 |
| `getVigilanceCorpseUUID()` | String，最近触发 / 延长警惕的尸体 UUID，未警惕为空字符串 |

脚本专用属性直接位于 `event.npc`，无需导入 Java 类：

```javascript
function interact(event) {
    event.npc.setFakeAlive(!event.npc.isFakeAlive());
}
```

`npc.isFakeAlive()` 返回保存的布尔属性，未设置时为 `true`，不会根据生命值自动改写。`npc.setFakeAlive(boolean)` 在服务器主线程立即写入 `ForgeData/CNPCFakeAlive`，随 NPC 保存，独立于潜行配置；没有编辑页选项。存活且属性为 `false` 时作为尸体线索，不要求复活类型或死亡尸体显示设置。属性不改变血量、死亡、动画或原有 AI。恢复 `true` 只停止新线索，已经触发的警惕按剩余时间继续。

尸体没有对应的玩家，因此采用独立事件，不触发 `stealthStageChanged` 或玩家的阶段钩子：

| 回调 | 时机 |
| --- | --- |
| `stealthVigilanceChanged(event)` | 警惕进入 / 退出，每次先于下面的具体回调 |
| `stealthVigilanceEnter(event)` | 从非警惕进入警惕；不同尸体延长当前警惕不重复进入 |
| `stealthVigilanceExit(event)` | 警惕到期、重置或 NPC 不再可用 |

事件在服务器世界 tick 末尾分发，回调内修改产生的新事件留待下一批次，单 NPC 每 tick 最多处理 128 次警惕变化。事件快照字段为 `npc`、`corpseUUID`、`x/y/z`（记录位置）、`entering/exiting`、`remainingSeconds`、`reason`。原因包含 `corpse`（亲眼看到）、`companion`（同伴分享）、`expired`（到期），以及清理时的 `settings/reset/unavailable/disabled`。事件中没有玩家字段；Java 侧对应 `cn.cnpcstealth.api.event.VigilanceEvent`。

```javascript
function stealthVigilanceEnter(event) {
    print("发现尸体线索：" + event.corpseUUID);
    event.npc.say("检查周围！");
}
function stealthVigilanceExit(event) {
    print("警惕结束：" + event.reason);
}
```

## 验证范围

自动测试包含官方 CNPC DataAI 字节码注入、真实 NPCWrapper 配合 Java 8 Nashorn 执行 `event.npc.ai.getStealth()` 和 `event.npc.getAi().getStealth()`、配置与常量读写、旧入口兼容、真实 CNPC ScriptContainer 自定义回调、两名玩家独立记录、自然积累与衰减、立即更新战斗目标、阶段跳跃顺序、配置重置退出、离线 UUID、回调内写入、主线程校验，以及受伤结算后存活、近战/远程致死、伤害取消/归零、免死、多次受击、死亡清理和世界卸载。服务器、世界、NPC / 玩家实体和网络环境在单测中使用替身；实际游戏中的脚本加载、台词音效及多人联网仍可使用以上示例验证。

## 听觉 API（1.12.0）

入口仍为 `var s = event.npc.ai.getStealth();`。查询时可用 `var h = s.hearing();`，再调用 `h.isEnabled()`、`h.getStage()`、`h.isInvestigating()`、`h.getSuspicion()`、`h.getSuspicion(sourceId)` 或 `h.getSources()`。`s.noise(x, y, z, volume)` 等同于 `s.emitNoise(x, y, z, "decoy", volume)`，在世界 tick 末尾按原规则处理。旧方法均保留。

先启用潜行总开关与听觉：

```javascript
s.setEnabled(true);
s.setHearingEnabled(true);
s.setHearingMaxDistance(32);
s.setHearingInvestigationPoints(30);
s.setHearingArrivalBehavior(s.SEARCH_WANDER_AND_LOOK);
s.setHearingStationaryMultiplier(0.0);
s.setHearingSneakingMultiplier(0.0);
s.setHearingWalkingMultiplier(1.0);
s.setHearingSprintingMultiplier(4.0);
```

声音使用独立疑心，不直接写入某玩家的视觉警觉值。阶段为 `-1`（无记忆）、`0`（疑心）、`1`（调查阈值）；没有声音第二阶段。`getNpcStage()` 会计入声音调查的第一阶段，`getStage(player)` 保持玩家自己的视觉阶段。单位、默认行为和广播兼容范围见 [声音警觉说明](HEARING.md)。

下表为每个 NPC 的设置，每个名称 `X` 都提供 `getHearingX()` 与 `setHearingX(value)`。布尔 getter 使用 `get` 前缀；数字类型是 double，选项编号是 int。也支持 `getHearingOption("X")` 与 `setHearingOption("X", number)`，布尔使用 0/1。写入超范围、非有限数值、无效选项编号会抛出参数异常；所有调用在服务端主线程执行。

| X | 编辑项 | 类型 | 默认 | 范围/选项编号 |
| --- | --- | --- | --- | --- |
| Enabled | 启用声音警觉 | boolean | false | false / true |
| MaxDistance | 最大听觉距离（格） | double | 32 | 1–128 |
| RangeMultiplier | 听觉范围倍率 | double | 1 | 0–16 |
| MinIntensity | 最低可听强度 | double | 0.05 | 0–1 |
| BaseSuspicion | 每次声音基础疑心 | double | 10 | 0–1000 |
| GainMultiplier | 声音疑心积累倍率 | double | 1 | 0–1000 |
| StationaryMultiplier | 静止脚步疑心倍率 | double | 0.0 | 0–1000 |
| SneakingMultiplier | 潜行移动脚步疑心倍率 | double | 0.0 | 0–1000 |
| WalkingMultiplier | 走路脚步疑心倍率 | double | 1.0 | 0–1000 |
| SprintingMultiplier | 疾跑脚步疑心倍率 | double | 4.0 | 0–1000 |
| InvestigationPoints | 声音调查点数 | double | 30 | -2147483648–2147483647 |
| DecayDelay | 疑心衰减延迟（秒） | double | 2 | 0–3600 |
| DecayPerSecond | 每秒疑心衰减 | double | 6 | 0–1000 |
| SumSources | 叠加不同声源的疑心 | boolean | false | false / true |
| PreReaction | 调查点数前的反应 | int | 1 | 0=无行为；1=转向首次声源位置并保持；2=仅随新声音更新朝向；3=保持原来的朝向；4=短暂停下并倾听 |
| InvestigationBehavior | 达到调查点数后的行为 | int | 2 | 0=原地观察；1=走向声源检查；2=先倾听再走向声源；3=呼唤同伴后走向声源 |
| ListenSeconds | 停下倾听时间（秒） | double | 1 | 0–60 |
| ArrivalBehavior | 到达后的检查行为 | int | 0 | 0=四处转头；1=随机走动并转头；2=无行为；3=随机行为（不含无行为） |
| SearchSeconds | 到达后的检查时间（秒） | double | 10 | 0–3600 |
| PathTimeout | 寻路超时时间（秒） | double | 20 | 0.05–3600 |
| MaxInvestigationSeconds | 单次调查最长时间（秒） | double | 60 | 0.05–3600 |
| HoldStage | 调查时保持听觉第一阶段 | boolean | true | false / true |
| RefreshSearch | 新声音刷新调查 | boolean | true | false / true |
| ReturnToOrigin | 结束后返回出发点 | boolean | false | false / true |
| PathFailure | 寻路失败时的行为 | int | 0 | 0=原地检查；1=结束调查 |
| SwitchPolicy | 调查声源切换策略 | int | 2 | 0=保持当前声源；1=切换至最新声源；2=切换至更强声源 |
| SwitchRatio | 更强声源切换倍率 | double | 1.25 | 1–100 |
| SwitchInterval | 声源切换间隔（秒） | double | 1 | 0–60 |
| VisualMultiplier | 听觉调查时视觉积累倍率 | double | 1 | 0–1000 |
| HearPlayers | 听取玩家声音 | boolean | true | false / true |
| HearNpcs | 听取NPC声音 | boolean | true | false / true |
| HearOtherEntities | 听取其他实体声音 | boolean | true | false / true |
| HearAnonymous | 听取匿名世界声音 | boolean | true | false / true |
| IgnoreSelf | 忽略自身声音 | boolean | true | false / true |
| IgnoreFriendlySteps | 忽略同阵营脚步声 | boolean | true | false / true |
| HearFriendlyHurt | 听取同阵营受伤声 | boolean | true | false / true |
| HearFriendlyDeath | 听取同阵营死亡声 | boolean | true | false / true |
| IgnoreCreative | 忽略创造与无敌玩家 | boolean | true | false / true |
| IgnoreFriendlyPlayers | 过滤友好玩家 | boolean | false | false / true |
| IgnoreNeutralPlayers | 过滤中立玩家 | boolean | false | false / true |
| IgnoreThrownItemSounds | 过滤鸡蛋、雪球等物品的投出声，保留命中落点声 | boolean | true | false / true |
| CallCompanions | 调查时呼唤同伴 | boolean | false | false / true |
| CallRadius | 呼唤同伴范围（格） | double | 16 | 0–128 |
| CallMode | 呼唤同伴方式 | int | 0 | 0=共享固定声源位置；1=仅呼唤可听到声音的同伴 |
| DialogueCooldown | 相同行为台词间隔（秒） | double | 2 | 0–3600 |
| ShowIcon | 显示耳朵提示图标 | boolean | true | false / true |
| RelatedPlayersOnly | 只向已知声源玩家显示 | boolean | false | false / true |

声源筛选位于 **声音警觉 → 声源筛选**，其中 **自定义声音过滤...** 打开预设与声音目录。`getHearingIgnoreThrownItemSounds()` / `setHearingIgnoreThrownItemSounds(boolean)` 兼容旧脚本，读取和操作投掷物品预设（完整启用时 getter 为 true），兼容 `isHearingIgnoreThrownItemSounds()`。预设覆盖原版鸡蛋、雪球、末影珍珠、经验瓶和药水的投出音效与补充投出线索，保留落点和弓箭，只影响 NPC 感知。

| 自定义过滤方法 | 行为 |
| --- | --- |
| `getHearingIgnoredSoundEvents()` | 手动列表的 String[] 副本，默认空；不含预设贡献 |
| `setHearingIgnoredSoundEvents(ids)` | 替换手动列表；空数组或 null 清空手动项；保留预设 |
| `addHearingIgnoredSoundEvent(id)` | 手动添加一个事件，重复项合并 |
| `removeHearingIgnoredSoundEvent(id)` | 仅删除手动贡献，保留预设贡献 |
| `getHearingFilteredSoundEvents()` | 当前实际过滤的全部 ID 的 String[] 副本，包含所有来源并去重 |
| `getHearingSoundFilterPresets()` | 保存有条目的预设 ID 的 String[] 副本，含部分启用的预设 |
| `getHearingSoundFilterPresetState(id)` | int：0 未启用、1 部分启用、2 全部启用；只计算此预设的贡献 |
| `setHearingSoundFilterPreset(id, enabled)` | 启用/补齐预设或取消预设；保留手动与其他预设贡献 |
| `removeHearingFilteredSoundEvent(id)` | 移除该 ID 的所有来源，行为与编辑页右侧移除相同 |

预设 ID：`thrown` 投掷物品（默认启用）、`idle` 生物闲置、`environment` 环境天气、`doors` 门与容器、`blocks` 方块操作。API 启用时从服务端注册声音及内建线索生成具体快照；客户端目录额外包含资源包声音，可在编辑页添加后随 NPC 保存。新增声音不会在加载时自动加入已有预设。

ID 按 `namespace:path` 精确匹配，手动及预设合计最多 4096 条来源记录，每条 ID 最多 128 字符；支持 JavaScript 数组。非法 ID、未知预设 ID 或超出数量时抛出参数异常，原配置保留。过滤应用于可靠来源及匿名广播，跳过听到事件、台词与疑心增长。某种原版投出音效的 ID 会同时过滤该物品的补充投出线索，例如 `minecraft:entity.egg.throw` 同时覆盖鸡蛋的两条路径；已有仅包含六种原版投出音效的预设也适用。`cnpcstealth:thrown_item_launch` 统一过滤物品投出的补充线索；`cnpcstealth:projectile_launch` 过滤所有补充发射线索，`cnpcstealth:impact` 过滤补充命中。移除某种原版声音 ID 即可恢复该物品的原版投出音效警觉；保留补充线索过滤项时，补充路径仍被过滤。补充发射事件对脚本的声音 ID 保持 `cnpcstealth:projectile_launch`。修改会持久保存并同步编辑页，与其他听觉 AI 设置一样清理已有听觉记录。

```javascript
var stealth = event.npc.ai.getStealth();
stealth.setHearingIgnoreThrownItemSounds(true);
stealth.setHearingIgnoredSoundEvents(["minecraft:block.note.harp"]);
stealth.addHearingIgnoredSoundEvent("examplemod:machine.hum");
stealth.removeHearingIgnoredSoundEvent("examplemod:machine.hum");
stealth.setHearingSoundFilterPreset("idle", true);
stealth.removeHearingFilteredSoundEvent("minecraft:entity.pig.ambient"); // 使预设变成部分启用
var state = stealth.getHearingSoundFilterPresetState("idle");
var allFiltered = stealth.getHearingFilteredSoundEvents();
```

四种听觉移动倍率只作用于 `step`、`sprint` 的疑心增长，不改变距离、强度和其他动作声音；使用发声时的静止、潜行、疾跑或走路状态。静止本身不产生脚步。倍率为 `0` 时跳过本次脚步接收，不触发听到事件或台词；不会清空已有疑心。匿名且未匹配到实体的 `step` 使用走路倍率、`sprint` 使用疾跑倍率。默认潜行移动为 `0.0`，与视觉的潜行倍率独立。完整方法例如 `getHearingSneakingMultiplier()`、`setHearingSneakingMultiplier(0.2)`，写入会持久保存并同步到编辑页。

声源类型 `SourceStep/SourceSprint/SourceLanding/SourceSwim/SourceDoor/SourceBlock/SourceContainer/SourceMelee/SourceProjectile/SourceExplosion/SourceHurt/SourceDeath/SourceOther/SourceDecoy` 和 `Occlusion/OcclusionMultiplier` 已移到全局 `config/cnpcstealth.cfg` 的 `hearing` 分类；键名首字母小写，开发客户端文件为 `run/config/cnpcstealth.cfg`。原 getter 及 `getHearingOption` 返回全局值，原 setter 及 `setHearingOption` 写入这些名称时抛出参数异常并提示文件路径。旧 NPC 保存的局部值会忽略；脚本应移除这些 setter 调用，修改配置文件后重启服务器。全局规则详见 [声音警觉说明](HEARING.md)。

F3 调试也是文件全局配置：`debug.vision` 控制视觉，`debug.hearing` 控制听觉，均默认 `true`。显示读取各客户端自己的配置，修改后重启客户端。兼容 getter `getHearingDebug()` 与 `getHearingOption("Debug")` 读取脚本执行侧的全局 `debug.hearing` 值；`setHearingDebug` 或 `setHearingOption("Debug", value)` 会抛出参数异常并提示配置路径。旧 NPC 保存的 `Debug` 值会忽略，编辑页面不再提供此项。

| 方法 | 返回/行为 |
| --- | --- |
| getHearingSources() | HearingSource[]，当前声源快照，最多 64 条 |
| getHearingSuspicion() | NPC 当前综合疑心，默认最大值，开启 SumSources 后为合计 |
| getHearingSuspicion(sourceId) | 该来源的疑心，缺失为 0 |
| getHearingStage() | int，-1 / 0 / 1 |
| getLastHeardPosition() | double[3]，最后一次被接受/脚本写入的声音位置；未听到或全部清除时为空数组 |
| isHearingInvestigating() | boolean，调查正在执行；被视觉/尸体/战斗暂停时为 false |
| setHearingSuspicion(sourceId,value) | 原子写入来源疑心，保留该来源原坐标，新来源默认 NPC 位置 |
| setHearingSuspicion(sourceId,value,x,y,z) | 原子写入疑心及固定坐标，产生阶段边界事件；0 等价清除该来源 |
| clearHearingSuspicion(sourceId) | 清除一条；若为当前调查来源，立即结束该调查 |
| clearAllHearing() | 清除疑心、调查及最后听到位置 |
| emitNoise(x,y,z,category,volume) | 向当前世界广播脚本声音线索，位置有限、音量为正；不实际播放音频 |

HearingSource 字段：`sourceId, sound, category, suspicion, x, y, z, volume, lastHeardTick`。sourceId 是可靠实体 UUID、匿名位置桶 `anonymous:x:y:z`、脚本来源 `script:NPC_UUID` 或呼唤来源 `call:NPC_UUID`。脚本写入支持任意非空、最长 128 字符的标识；疑心为非负有限值，单来源封顶 1e12。设置疑心要求潜行与听觉开关已启用。配置会持久保存，当前听觉记录不跨重启保存。

category 有：`step, sprint, landing, swim, door, block, container, melee, projectile, explosion, hurt, death, other, decoy`。emitNoise 经过距离、隔音、来源类别开关和事件处理；默认脚本来源没有可靠实体身份。

### 听觉事件

| 回调 | 触发 |
| --- | --- |
| stealthNoiseHeard(event) | 疑心写入前，可 event.setCanceled(true) 取消本次接收；取消后跳过“听到动静”台词 |
| stealthHearingStageChanged(event) | 每个阶段边界先调用通用回调，再调用对应专用回调 |
| stealthHearingStage0Enter/Exit(event) | 独立疑心的第零阶段进入/退出 |
| stealthHearingStage1Enter/Exit(event) | 独立疑心的第一阶段进入/退出 |
| stealthHearingInvestigationStart/End(event) | 调查开始、结束 |
| stealthHearingTargetChanged(event) | 首次选源、切换来源或原来源消失后改选；同一来源位置更新不触发 |

升级只进入、回退只退出。例如一次从 -1 到 1：0Enter、1Enter；1 到 -1：1Exit、0Exit。事件字段 `stage` 表示本次跨过的具体边界。`previousStage/currentStage` 表示整次数值变化前后的阶段。

事件快照字段：`npc, source, sourceId, sound, category, x, y, z, volume, intensity, before, suspicion, reason, stage, previousStage, currentStage, entering, exiting`。source 是可靠的 CNPC IEntity 包装，匿名/脚本/共享线索为 null。intensity 是经过距离/隔音的有效强度。stealthNoiseHeard 中 before/suspicion 是该来源的写入前/预计写入后值；阶段边界中则是 NPC 综合疑心。字段只读，取消仅适用于 stealthNoiseHeard。

原因包括 `noise, decay, script, expired, companion, complete, timeout, unreachable, returned, cleared, settings, reset, disabled, unavailable`，按事件类型出现。阶段、调查、改选事件在世界 tick 末尾按快照分发，单 NPC 最多 128 条/次；回调新增事件延后处理。Java 侧为 `cn.cnpcstealth.api.event.HearingEvent`，可取消子类为 `HearingEvent.Heard`，也会投递到 CNPC API 事件总线。

```javascript
function stealthNoiseHeard(event) {
    if (event.category == "other") event.setCanceled(true);
}
function stealthHearingStage1Enter(event) {
    print("声音调查：" + event.sourceId + " @ " + event.x + ", " + event.z);
}
```

## 多条行为台词 API

| 方法 | 用法 |
| --- | --- |
| getDialogueActions() | 全部行为 ID 的 String[] |
| getDialogueLine(action,slot) | 读取文字 |
| getDialogueSound(action,slot) | 读取声音 ID |
| setDialogue(action,slot,text,sound) | 写入一组文字和声音，立即持久保存并同步 |
| clearDialogue(action) | 清空该行为全部 8 组 |

slot 为 **0–7**。text 最多 256 字符，sound 最多 128 字符；超长会抛出异常，null 按空字符串。行为 ID 忽略大小写，建议使用下表的小写。随机仅选择至少一项非空的组；文字和声音配对。所有行为共享同一份配置，从潜行页和听觉页编辑效果一致。修改台词保留当前 AI 状态。旧阶段单条 API 保持兼容，映射到对应行为第 0 组；新脚本建议使用本组接口。

| action | 行为 |
| --- | --- |
| zero_enter | 视觉：进入第零阶段 |
| zero_exit | 视觉：退出第零阶段 |
| one_enter | 视觉：进入第一阶段 |
| one_exit | 视觉：退出第一阶段 |
| two_enter | 视觉：进入第二阶段 |
| two_exit | 视觉：退出第二阶段 |
| corpse_found | 发现同伴尸体 |
| vigilance_end | 尸体警惕结束 |
| noise_heard | 听到动静 |
| hearing_zero_enter | 听觉：进入第零阶段 |
| hearing_zero_exit | 听觉：退出第零阶段 |
| hearing_one_enter | 听觉：进入第一阶段 |
| hearing_one_exit | 听觉：退出第一阶段 |
| hearing_start | 开始声音调查 |
| hearing_arrive | 到达声音调查位置 |
| hearing_end | 声音调查结束 |
| call_companions | 呼唤同伴 |
| called_by_companion | 被同伴呼唤 |
| search_arrive | 到达视觉检查位置 |
| search_end | 视觉检查结束 |
| hearing_source_changed | 切换调查声源 |

```javascript
function init(event) {
    var s = event.npc.ai.getStealth();
    s.setDialogue("corpse_found", 0, "有人倒下了！", "minecraft:block.note.bass");
    s.setDialogue("corpse_found", 1, "检查附近！", "");
    s.setDialogue("called_by_companion", 0, "我来了。", "");
}
```

现成示例：[hearing-test.js](../examples/hearing-test.js)。它在交互时向身后发出诱饵线索，潜行交互清除听觉记录，并配置随机台词用于检查声音反馈隔离。
