# AnkiCraft

Minecraft Java 1.21.1 上的 Kotlin 复习模组开发工程。当前入口注册玩家登录事件，只记录调试日志。随机出题、Anki 连接和离线导入尚未实现。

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

后续可以把触发条件、概率和冷却时间放在事件处理层，把取卡和评分交给独立接口。连接本机 Anki 时由玩家客户端负责访问，并让 Anki 维护复习进度。离线模式可以先支持简单的正反面文本卡，单独保存进度。多人游戏中不向服务器传输私人卡片。
