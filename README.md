# CNPC Stealth Mode — Forge 1.20.1

为 CustomNPCs 增加视觉警觉、声音警觉、尸体警觉、调查行为、同伴呼唤、阶段台词和警觉图标。

## 依赖

- Minecraft 1.20.1
- Forge 47.4.20 或更高的 1.20.1 版本
- CustomNPCs GBPort Unofficial 1.20.1
- Java 17

将对应版本的 CustomNPCs JAR 放入 `libs/`，该目录不会提交到仓库。

## 构建与运行

```powershell
.\tools\gradle.ps1 build
.\tools\gradle.ps1 runClient
```

也可以直接使用 `gradlew.bat`。Gradle 启动 JDK 可通过 `CNPC_GRADLE_JAVA_HOME` 或 `JAVA_HOME` 指定，Minecraft 使用 Java 17 toolchain。

发布文件位于 `build/libs/cnpc-stealth-1.20.1-1.0.0.jar`。

## 使用

在 NPC 魔杖的 AI 页面打开“潜行警觉”。编辑页包含 AI 行为、尸体警觉、声音警觉、台词设置和图标设置五个标签。视觉与听觉状态在服务端计算，图标和 F3 调试在客户端显示。全局视线、声音传播和调试选项位于 `config/cnpcstealth.toml`。

脚本入口：

```javascript
var stealth = event.npc.ai.getStealth();
stealth.setEnabled(true);
event.npc.setFakeAlive(true);
```

完整的脚本接口可从 `src/main/java/cn/cnpcstealth/api/` 和事件类中查看。
