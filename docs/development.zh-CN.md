# AnkiCraft 开发指南

[中文首页](../README.zh-CN.md) · [卡片](cards.zh-CN.md) · [事件](events.zh-CN.md) · [English](development.md)

## 构建与运行

安装 **JDK 21**，将 `JAVA_HOME` 指向 JDK 根目录，在包含 [settings.gradle](../settings.gradle) 的仓库根目录打开终端。项目自带 [Gradle 9.2.1 Wrapper](../gradle/wrapper/gradle-wrapper.properties)。Windows 下运行 `.\gradlew.bat --version`，macOS 或 Linux 下运行 `./gradlew --version`，确认实际使用的 JVM。

[build.gradle](../build.gradle) 中的开发环境为 Minecraft Java 1.21.1、NeoForge 21.1.269、ModDevGradle 2.0.152、Kotlin 2.5.0 和 KotlinForForge NeoForge 5.14.0。开发运行时 Gradle 会自动引入 KotlinForForge。安装到普通 NeoForge 实例时，另行安装匹配的 KotlinForForge 5.x。

| 任务 | Windows（PowerShell） | macOS / Linux |
| --- | --- | --- |
| 运行 JUnit 测试 | `.\dev.cmd test` | `./gradlew test` |
| 构建并测试 | `.\dev.cmd build` | `./gradlew build` |
| 启动客户端 | `.\dev.cmd runClient` | `./gradlew runClient` |
| 启动无界面服务端 | `.\dev.cmd runServer` | `./gradlew runServer` |

首次运行需要下载依赖和游戏资源，下载中断后可重跑同一任务。第一次启动服务端时，请先阅读 Minecraft EULA，再决定是否接受。

本地构建 0.7.0 时，预期产物为 `build/libs/AnkiCraft-0.7.0.jar`。请先核对 `build.gradle` 中的项目版本，它决定 JAR 文件名和[模组元数据](../src/main/resources/META-INF/neoforge.mods.toml)中的版本。

## OpenIDEA 与代理

用 OpenIDEA 打开仓库根目录。在 Windows 下按 **Alt+Shift+F10** 选择[运行配置](../.openidea/run.toml)。**AnkiCraft Client (1.21.1)**、**AnkiCraft Build** 和 **AnkiCraft Server** 分别调用上表中的客户端、构建和服务端命令。换电脑后请重新选择本机的 JDK 和语言服务器，机器相关路径保存在 `.openidea/settings.toml`。

下载依赖失败时，先确认是哪个进程发起的请求。

- **Windows 终端和运行配置**使用 [dev.cmd](../dev.cmd) 调用 [dev.ps1](../dev.ps1)。若 `.tools/jdk-21.0.13.1+2` 下存在 `bin/javac.exe`，脚本会优先使用该 JDK。脚本读取已启用的 Windows 系统代理，支持 `host:port` 和 `http://host:port`，通过 `JAVA_TOOL_OPTIONS` 为本次运行设置 HTTP 和 HTTPS 代理。可直接执行 `.\gradlew.bat test` 跳过脚本。
- **OpenIDEA 本身**的代理在「设置 → 外观与行为 → 系统设置 → HTTP 代理」中配置。
- **Kotlin 语言服务器**通过 Gradle Tooling API 使用独立的守护进程。需要代理时，在 `.openidea/settings.toml` 中为语言服务器设置环境变量 `ANKICRAFT_IDE_PROXY`，值需包含协议、主机和端口，例如 `http://127.0.0.1:7890`。[settings.gradle](../settings.gradle) 会将其用于 HTTP 和 HTTPS。代理端口变化时同步更新，直连时移除此变量。

[AnkiConnectSource](../src/main/kotlin/io/github/chuan81/ankicraft/review/AnkiConnectSource.kt) 访问本机 AnkiConnect 时显式跳过代理。

## 验证改动

[JUnit 5 测试](../src/test/kotlin/io/github/chuan81/ankicraft/review)覆盖事件缓冲、请求控制、复习分组和两种卡源。AnkiConnect 测试使用本机回环地址上的临时端口启动 HTTP 测试服务，无需打开 Anki。

只跑一个测试类时，可执行 `.\dev.cmd test --tests "*ActivityBufferTest"` 或 `./gradlew test --tests "*ActivityBufferTest"`。测试报告位于 `build/reports/tests/test/index.html`。

手动验证时，运行 `runClient`，用 `OFFLINE` 模式进入世界后按 **R**。首次取卡时，如果 `run/config/ankicraft/cards.tsv` 不存在，模组会创建示例文件。按**空格**翻面（输入时按 **Enter**），按 **1–4** 评分，检查同目录的 `progress.json`。按 **Esc** 跳过时应当不提交评分。开发客户端的配置文件为 `run/config/ankicraft-client.toml`。联调真实 AnkiConnect 时，评分会写入实际卡片，请使用测试牌组。

### 验证 0.7.0 的统计、每日目标和标签筛选

1. 将顶层 `dailyGoal` 从默认的 10 改为 2。依次打开两张卡，分别等待约 2 秒和 4 秒再提交「再来」和「良好」。保存成功后按 **U**，确认两档各 1 次，总用时约 6 秒，平均约 3 秒。跳过、保存失败和 **K** 回看均不应增加计数或用时。
2. 在按键绑定中修改 **U**，用新键打开面板。确认单人世界继续运行，受伤后面板关闭。退出世界再进入另一个世界，确认本次连接统计清零。
3. 切换卡源，检查 `run/config/ankicraft/daily-goal.json` 中按本机日期保存的进度。当天继续评分不应重复提示达标，次日应重新计数并可再次提示。设为 0 后评分，确认目标关闭且不写入每日进度。另检查上限 1000。
4. 在 AnkiConnect 测试牌组中分别准备只带 `N5` 和只带 `N5::verbs` 的卡片，在另一牌组也放入带 `N5` 的卡片。设置顶层 `deck` 为测试牌组、`tag = "N5"`，分别验证到期卡和新卡只匹配第一种。恢复默认值 `tag = ""` 后应只保留牌组限制。

### 验证学习模式和错题回看

1. 使用临时离线牌组，设置 `studyMode = "TYPING"`，打开卡片后输入数字和空格，确认不会误翻面或评分。按 **Enter** 查看比对结果，手动评为「再来」。
2. 切换到 `GUIDED`，打开另一张长答案卡，按 **H** 检查最多三次提示，翻面后评为「困难」。单字答案应无提示。
3. 保存后按 **K**，用方向键浏览这两张卡，翻面后尝试按评分键。确认界面仍然打开、进度文件未变化、没有奖励。退出世界后重新进入，确认列表已清空。

### 验证离线牌组功能

1. 使用[示例配置](../examples/ankicraft-client.toml)，确认 `offlineDeck = ""` 和 `reverseCards = false` 沿用原文件和正向复习进度。
2. 设置 `offlineDeck = "法语-CAFÉ"` 后按 **R**，检查 `run/config/ankicraft/decks/法语-café/` 下的 `cards.tsv`，评分后检查同目录的 `progress.json`。将末尾的重音字母改为分解形式（`e` 加 U+0301），经 NFC 规范化并统一为小写后应选中同一牌组。用 Unicode 字母、数字、组合标记、`_` 和 `-` 测试 1 个和 32 个字符的边界。长度为 33 个字符或含路径分隔符时应拒绝加载，原牌组不应被写入。
3. 在新牌组中开启 `reverseCards`，写入一行双列翻译卡，再单独写一行 `{{c1::巴黎::城市}}位于{{c2::法国}}。`。翻译卡应有两个独立排期的方向，填空卡应有两张，**均不生成反向卡**。关闭开关，确认两组填空到期后仍能复习。重新开启，检查反向进度是否保留。

## 从事件到复习界面

1. [AnkiCraft.kt](../src/main/kotlin/io/github/chuan81/ankicraft/AnkiCraft.kt) 仅在客户端注册 [ReviewClient](../src/main/kotlin/io/github/chuan81/ankicraft/client/ReviewClient.kt)，由后者设置配置、按键和事件回调。
2. [ReviewEvents](../src/main/kotlin/io/github/chuan81/ankicraft/client/ReviewEvents.kt) 跟踪本地玩家，调用移动、交互和遭遇检测器，并接收 NeoForge 事件和 [Mixin 信号](../src/main/kotlin/io/github/chuan81/ankicraft/client/mixin/Activities.kt)。[ActivityBuffer](../src/main/kotlin/io/github/chuan81/ankicraft/review/ActivityBuffer.kt) 合并 100 刻内的同名事件，最多等待 80 刻让玩家回到安全状态。
3. [ReviewConfig](../src/main/kotlin/io/github/chuan81/ankicraft/client/ReviewConfig.kt) 根据事件 ID 查找风险档位和概率。[ReviewGate](../src/main/kotlin/io/github/chuan81/ankicraft/review/ReviewGate.kt) 检查概率、冷却和是否已有取卡请求。手动按 **R** 跳过概率和冷却。离开世界后，未完成的取卡请求失效。
4. 单个后台线程串行调用 [ReviewSource](../src/main/kotlin/io/github/chuan81/ankicraft/review/ReviewSource.kt) 取卡和评分。客户端再次确认玩家、卡源设置和当前状态后才显示 [ReviewScreen](../src/main/kotlin/io/github/chuan81/ankicraft/client/ReviewScreen.kt)。评分由取出该卡的同一卡源保存。保存成功后才计入 [ReviewGroup](../src/main/kotlin/io/github/chuan81/ankicraft/review/ReviewGroup.kt)，组内每个卡片 ID 只计一次。

## 添加事件

假设要新增「关闭酿造台」事件，以下示例统一使用 `close_brewing` 作为事件 ID。

1. 在 [ActionEvents.kt](../src/main/kotlin/io/github/chuan81/ankicraft/client/ActionEvents.kt) 中导入 `net.minecraft.client.gui.screens.inventory.BrewingStandScreen`，在 `tick` 的界面映射中、`else` 之前添加 `is BrewingStandScreen -> "close_brewing"`。已有逻辑只在直接返回游戏时发出信号。其他状态变化可参考 `TravelEvents` 和 `EncounterEvents`，也可在本地玩家的事件回调中调用 `ReviewEvents.signal(id)`。将跟随玩家重建的状态放在 `Tracking` 中，信号统一经过缓冲、安全检查和冷却判断。
2. 在 `ReviewConfig.risks` 的 `builder.push("interaction")` 和对应的 `builder.pop()` 之间添加 `register("close_brewing", Risk.OFF)`。新事件 ID 同时用作 TOML 键名。未注册的 ID 触发概率为零。
3. 在 [en_us.json](../src/main/resources/assets/ankicraft/lang/en_us.json) 和 [zh_cn.json](../src/main/resources/assets/ankicraft/lang/zh_cn.json) 中补充 `ankicraft.configuration.close_brewing` 和 `ankicraft.configuration.close_brewing.tooltip`。同步更新[中文事件文档](events.zh-CN.md)和[英文事件文档](events.md)。
4. 运行测试。在开发客户端中保留一张可复习的离线卡，只开启新事件，将对应档位概率设为 100%，冷却设为零。站在安全地面上打开酿造台，此时不应弹卡。关闭后应只弹一次。按 **Esc** 跳过，至少等待 100 个客户端刻后再试。检查切换界面、加载世界和禁用该事件时均不会误触发。
