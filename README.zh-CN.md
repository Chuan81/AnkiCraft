# AnkiCraft

[English](README.md) · 简体中文

在 **Minecraft Java 版 1.21.1** 里复习闪卡。按 **R** 主动复习一张，也可以让睡醒等游戏事件触发复习。默认使用离线示例卡片，也可连接本机的 Anki。

[下载 v0.3.0](https://github.com/Chuan81/AnkiCraft/releases/tag/v0.3.0) · [卡片来源](docs/cards.zh-CN.md) · [28 个事件](docs/events.zh-CN.md) · [开发指南](docs/development.zh-CN.md)

## 安装 v0.3.0

1. 准备 Minecraft 1.21.1 实例，使用 Java 21 和 **NeoForge 21.1 系列的 21.1.269 或更高版本**。
2. 将 `AnkiCraft-0.3.0.jar` 和 [Kotlin for Forge](https://www.curseforge.com/minecraft/mc-mods/kotlin-for-forge/files/10656689)（NeoForge 版，5.x 系列的 5.14.0 或更高版本）放入该实例的 `mods/` 文件夹。
3. 启动 NeoForge，在「模组」列表中确认已加载 **AnkiCraft**。只需在客户端安装，服务器无需安装。

## 第一次复习

进入世界，找个安全的地方站稳，按 **R**。首次离线取卡时，模组会生成三张示例卡片。可在「选项 → 控制 → 按键绑定 → AnkiCraft」修改 **R** 键。

| 操作 | 功能 |
| --- | --- |
| **R** | 主动取一张卡，跳过自动触发的概率和冷却限制 |
| **K** | 在本地回顾本次会话中评分为「再来」或「困难」的卡片 |
| **空格** | 在正面和背面之间切换 |
| **滚轮**、**Page Up** 或 **Page Down** | 滚动查看长文本 |
| **1** / **2** / **3** / **4** | 查看答案后评分，依次为**再来 / 困难 / 良好 / 简单** |
| **Esc** | 关闭卡片，不提交评分 |

每次只显示一张卡，默认每组 **3 张**，可设为 1 至 20 张。手动和自动复习都计入本组，同一张卡只在首次成功保存评分时计数。离开世界会重置本组计数，已保存的学习进度会保留。

### 错卡回顾

在世界中按 **K** 查看最近的错卡，最多保留 32 张，最新的排在前面。按 **← / →** 切换，**空格**翻面，**Esc** 关闭。可在「控制 → 按键绑定 → AnkiCraft」改键。回顾只使用内存里的卡片副本，不连接 Anki、不提交评分、不计入组进度，也不发奖励。

只有成功保存的评分才生效。正常复习时把同一张卡评为「良好」或「简单」会将它移出列表。退出世界或更改模式、牌组、端口时清空列表。

## 选择卡源

在「模组 → AnkiCraft → 配置 → 复习与事件设置」中切换复习模式。也可以关闭游戏后编辑 `config/ankicraft-client.toml`。以下路径均相对于当前游戏实例目录。

### 离线卡片（默认）

用 UTF-8 纯文本替换 `config/ankicraft/cards.tsv` 中的示例。每行一张卡，正反面之间用一个 **Tab 制表符**分隔。

```tsv
apple	苹果
ありがとう	谢谢
```

下次取卡时会重新读取文件。离线进度单独保存在 `config/ankicraft/progress.json`，与 Anki 相互独立。从 Anki 导出时请选择纯文本、Tab 分隔并关闭 HTML。模组仅显示文本，不能直接打开 `.apkg` 文件。

### 连接 Anki

**评分会写入你的 Anki 收藏库。** 建议先用测试牌组试用。

1. 打开桌面版 Anki，确保已安装 AnkiConnect 插件，并允许来自本机的免密钥 API v6 请求。
2. 将复习模式切换为「连接 Anki」。模组只连接本机 `127.0.0.1`，默认端口为 `8765`。端口需与插件设置一致。
3. 填写牌组名称，留空则使用所有牌组。复习期间请保持 Anki 运行。

模组先查找到期卡，再查找新卡，顺序可能与 Anki 当日队列不同。如果提示未能确认评分，请先检查 Anki 记录再决定是否重试。详见[卡片文件与 AnkiConnect](docs/cards.zh-CN.md)。

## 自动复习与多人游戏

「复习与事件设置」中共有 28 个事件，默认开启 10 个。每个事件都可以关闭或指定风险档位。同档事件共用一个可调概率，低、中、高风险默认分别为 **30%、15%、5%**。默认冷却时间为 **180 秒**。如果只想手动复习，把三档概率都调到 **0%** 即可。详见[事件与设置](docs/events.zh-CN.md)。

自动弹卡要求游戏窗口处于前台、没有其他界面占用且玩家已落地。受伤时，复习界面会自动关闭。

- **私人单人世界**在复习时默认暂停。每完成一组，会随机获得一件带名字的原版物品。暂停和奖励可分别关闭。
- **多人服务器和已开放局域网的世界**在复习时继续运行，不发放奖励，仍可能自动弹卡。AnkiCraft 不会把卡片内容或评分发送给 Minecraft 服务器。

## 开发者快速开始

将 `JAVA_HOME` 指向 JDK 21 安装目录，在仓库根目录运行 Gradle Wrapper。开发客户端会自动引入 Kotlin for Forge。

| 任务 | Windows PowerShell | macOS / Linux |
| --- | --- | --- |
| 启动开发客户端 | `.\gradlew.bat runClient` | `./gradlew runClient` |
| 测试并构建 | `.\gradlew.bat build` | `./gradlew build` |

开发客户端的实例目录为 `run/`，构建产物位于 `build/libs/`。项目配置与其他任务见[开发指南](docs/development.zh-CN.md)。

## 许可证

AnkiCraft 采用 [MIT 许可证](LICENSE)。Gradle Wrapper 和单独安装的运行依赖请参见[第三方声明](THIRD_PARTY.md)。

本项目为独立开发的非官方 Minecraft 模组，与 Mojang 和 Microsoft 无关联，也未获其认可。
