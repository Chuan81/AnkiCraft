# AnkiCraft

Minecraft Java 1.21.1 的 NeoForge 复习模组。默认离线使用，安装匹配的 KotlinForForge 后即可开始。

## 第一次复习

1. 进入世界，按 **R** 读取一张卡。可在「选项 → 控制 → 按键绑定 → AnkiCraft」改键。
2. 空格翻面，滚轮或 PageUp / PageDown 查看长文本。看到答案后按 **1 / 2 / 3 / 4** 分别选择再来、困难、良好、简单。Esc 跳过，不提交评分。
3. 在「模组 → AnkiCraft → 配置」切换模式，也可以在游戏关闭时编辑实例目录下的 `config/ankicraft-client.toml`。开发客户端的实例目录是 `run/`。

升级、吃完食物和睡醒后默认各有 20% 概率触发，冷却 180 秒。单人世界自动弹卡并暂停。多人和局域网世界先显示按键提示。手动按 R 可跳过冷却。

## 两种卡源

**OFFLINE** 首次取卡自动生成 `config/ankicraft/cards.tsv`。用 UTF-8 文本替换它，每行一张卡，正面与背面之间是一个 Tab。下一次取卡会重读文件。

```tsv
apple	苹果
ありがとう	谢谢
```

从 Anki 导出时选择纯文本、Tab 分隔，关闭 HTML，正面和背面放前两列。支持引号包裹的跨行字段、重复卡和 # 注释。额外列忽略。不直接解析 .apkg、图片和音频。

进度保存在同目录的 `progress.json`，按卡片内容识别。调整行序保留进度，修改内容视为新卡。先取到期卡，再取新卡。四档首次间隔依次为 1 分钟、1 天、3 天、7 天。此简易算法与 Anki 分开保存进度。

**ANKI_CONNECT** 打开桌面 Anki 和 AnkiConnect，设置 `mode = "ANKI_CONNECT"`。默认直连本机 127.0.0.1 的 8765 端口，跳过代理。可用 `deck` 指定牌组，留空表示全部。需要允许本机无密钥的 AnkiConnect v6 请求。优先查找到期卡，再查新卡，显示纯文本。查询结果可能与 Anki 当日队列不同。

**在联动模式下，评分会写入真实 Anki 卡组。** 建议先用测试牌组。未确认写入时会提示，不自动重试。模组不向 Minecraft 服务器传送卡片或评分。

## 在 OpenIDEA 开发

用 OpenIDEA 打开包含 settings.gradle 的目录，按 Alt+Shift+F10 选择运行配置。

| 配置 | Windows 终端等效命令 | 用途 |
| --- | --- | --- |
| AnkiCraft Client (1.21.1) | `.\dev.cmd runClient` | 下载资源并启动开发客户端 |
| AnkiCraft Build | `.\dev.cmd build` | 生成 `build/libs/AnkiCraft-0.1.0-dev.jar` |
| AnkiCraft Server | `.\dev.cmd runServer` | 启动无界面开发服务端，首次运行需自行审阅 EULA |

使用 JDK 21、Gradle 9.2.1、NeoForge 21.1.269、ModDevGradle 2.0.152、Kotlin 2.5.0 和 KotlinForForge NeoForge 5.14.0。开发运行时自动引入 KFF。安装到普通 NeoForge 实例时，需要另外安装匹配的 KotlinForForge 5.x。

本机 JDK 和语言服务器放在 `.tools/`，机器相关路径保存在 `.openidea/settings.toml`。复制项目到其他电脑时，请安装 JDK 21，设置 JAVA_HOME 并在 IDE 中重新选择语言服务器。也可以直接使用 Gradle Wrapper。

`dev.cmd` 在自己的进程里读取 Windows 系统代理，支持 host:port 格式，Java 默认直连回环地址。OpenIDEA 自身使用全局 HTTP 代理，端口变化时请同步调整「设置 → 外观与行为 → 系统设置 → HTTP 代理」和 `.openidea/settings.toml` 中 Kotlin 语言服务器的 ANKICRAFT_IDE_PROXY。首次运行下载较多，断线后可重新运行同一任务。

## 开发入口

- [Kotlin 模组入口](src/main/kotlin/io/github/chuan81/ankicraft/AnkiCraft.kt)
- [模组元数据](src/main/resources/META-INF/neoforge.mods.toml)
- [运行配置](.openidea/run.toml)
