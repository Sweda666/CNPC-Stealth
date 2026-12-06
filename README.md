# CNPC Stealth Mode — Forge 1.12.2

为 CustomNPCs 增加视觉警觉、声音警觉、尸体警觉、调查行为、同伴呼唤、阶段台词和警觉图标。

## 依赖

- Minecraft 1.12.2
- Forge 14.23.5.2860
- CustomNPCs 1.12.2 (05Jul20)
- Java 8

运行 `dev.cmd setup` 会准备 Gradle、Java 8 和 CustomNPCs 依赖；也可以将 CustomNPCs JAR 放入 `libs/` 后直接使用 Gradle。

## 构建与运行

```powershell
.\dev.cmd build
.\dev.cmd client
```

发布文件位于 `build/libs/cnpc-stealth-1.0.1.jar`。开发文件夹、依赖、运行世界和构建结果均已加入 `.gitignore`。

1.0.1 缓存运行配置，索引听觉监听者并按空间筛选声源，分开发送静态配置与动态状态。客户端与服务端均使用 1.0.1；存档与脚本接口沿用原格式。视觉仍逐 tick 积累，尸体检查先排除冷却中的证据。

## 使用

在 NPC 魔杖的 AI 页面打开“潜行警觉”。编辑页包含 AI 行为、尸体警觉、声音警觉、台词设置和图标设置五个标签。视觉与听觉状态在服务端计算，图标和 F3 调试在客户端显示。全局视线、声音传播和调试选项位于 `config/cnpcstealth.cfg`。

脚本入口：

```javascript
var stealth = event.npc.ai.getStealth();
stealth.setEnabled(true);
event.npc.setFakeAlive(true);
```

完整的脚本接口可从 `src/main/java/cn/cnpcstealth/api/` 和事件类中查看。
