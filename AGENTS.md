# AGENTS.md

OpenYSM 是 Yes Steve Model 的开源替代，支持 Minecraft 26.3 / 26.4 × Fabric / NeoForge / Forge，共六个构建目标。

## 安全禁令

- **禁止 `pkill`、`killall` 和任何宽匹配杀进程命令。** 本机有其他 Java 服务、Docker 和 IDE；曾因 `pkill -f runClient` 误杀多个无关进程。
- 停止游戏实例只能先用 `jps -l` 确认，再执行精确的 `kill <pid>`；也可用 `timeout` 包裹启动命令。

## 项目结构与边界

- `common/src/main/`：共享源码与资源。`com.elfmcys.yesstevemodel` 是核心实现，`rip.ysm` 是 API、GUI、联动等扩展。
- `fabric-26.3/`、`neoforge-26.3/`、`forge-26.3/`：加载器入口、事件、网络注册及平台实现；对应的 26.4 模块复用这些源码。
- `compat-stubs/`：未启用联动的编译存根；`compat-*/`：按目标选入的联动实现。
- `gradle/preprocess.gradle`：跨版本源码生成；`gradle/neoforge.gradle`、`gradle/forge.gradle`：对应加载器的共用构建脚本。
- `libs/maven/`：当前本地 Maven 依赖；`libs/legacy-1.20.1/`：旧联动参考，不接入当前构建。
- 共享源码保持现有目录，不按游戏版本搬文件。加载器无关的实现也放在 `common/`；只有需要加载器 API 的实现留在加载器模块。
- `common` 和 `compat-stubs` 不得引入 `net.fabricmc`。跨加载器调用使用已有 `rip.ysm.api` 门面及同 FQN 的平台 `Impl`，不重新引入 Architectury 或第三方跨加载器构建框架。
- 可选联动由 `preprocessTarget.compat` 显式选择实现和替换的存根；源码、专属资源与 Mixin 注册条件必须一致。
- 存根的 `registerBindings` / `registerControllerFunctions` / `registerCreateFunctions` 必须保留真实现同名同型的中性绑定，防止模型包表达式解析失败后静默变成 0。
- 服务端可链接的类不得依赖 `net.minecraft.client.*`。客户端初始化放独立类并守卫端类型；S2C 处理经 `ClientPayloadSink` 委托。项目自己的 `@Environment` 注解不提供运行时隔离。

## 构建与跨版本修改

使用 JDK 25 和仓库自带的 Gradle Wrapper。精确依赖版本以 `gradle.properties`、Wrapper 配置和目标模块构建脚本为准，不在本文复制版本清单。

| 命令 | 用途 |
| --- | --- |
| `./gradlew build` | 编译、测试并打包六个目标 |
| `./gradlew :fabric-26.3:compileJava` | 快速检查指定目标；可替换为其他模块 |
| `./gradlew :fabric-26.3:test :fabric-26.4:test` | 两个游戏版本的共享 JUnit 回归测试 |
| `./gradlew :fabric-26.4:runClient` | 启动指定目标客户端 |
| `./gradlew :neoforge-26.4:runServer` | 启动指定目标专用服务器 |

- 根工程不提供 `runClient` / `runServer`，运行任务必须带模块前缀。产物在各模块 `build/libs/`。
- 缓存完整后可加 `--offline`。下载出现暂时性失败时先重试，不直接判定依赖版本不存在。
- 在原始 Java 源码中用 `//#if` / `//#else` / `//#endif` 处理版本差异，`MC` 为 `260300` 或 `260400`。**不要编辑 `build/preprocessed/main/` 生成文件。**
- 资源与 Mixin JSON 不经预处理；26.3 专用渲染管线 Mixin 位于 `yes_steve_model_263.mixins.json`，不得注册到 26.4。
- 不通过排除源码或注释事件注册来掩盖移植错误。检查构建排除规则，防止编译成功但运行时功能失联。

## 修改与验证要求

- README 面向玩家，开发入口见 [CONTRIBUTING.md](CONTRIBUTING.md)。
- 修改 Minecraft API、渲染或 Mixin 前，用 `javap` 核对**对应版本、对应加载器打过补丁的实际类**，不能只凭 1.20.1 记忆或照搬另一加载器。
- 渲染走 renderpearl 的 extract/submit 与官方管线抽象，兼顾 OpenGL / Vulkan；不恢复旧 native GPU/SIMD、裸 GL 状态读取或 CPU 投影行列式剔除。
- 输入统一使用原生 SDL 域，不增加 GLFW 换算垫片。键盘是 scancode，未绑定值为 0；鼠标左/中/右为 1/2/3，比较使用项目常量。
- 行为对照优先使用官方 YSM；本项目旧分支或自家发行包也可能带有历史错误。不要用猜测的缩放、包围盒或逐模型绕过替代根因修复。
- 运行与改动相关的编译和测试；提交前执行 `git diff --check` 和 `./gradlew build`。纯文档修改检查链接与差异即可。
- 渲染、输入、Mixin 或事件挂接改动须启动受影响的客户端验证；涉及服务端类加载或网络同步，还须启动对应专用服务器。
- 输入验证要经过完整事件管线；直接调用处理方法、单元测试或主菜单启动不能替代进世界交互验证。GUI 多预览须检查同帧不同模型，不能只看单个预览。
- 报告实际验证的加载器、游戏版本、图形后端和范围。无头截图不代表已完成真机或逐像素验收。
- 临时探针、测试存档与构建产物不提交；只清理本次创建的临时内容。

## 按需参考

- [移植排障要点](docs/porting-notes.md)：加载器差异、SDL、PiP、纹理、音频和无头启动。
- [原版鞘翅规则](docs/elytra-rendering.md)：当前配置和定位链语义。
- [顶点数组复用](docs/vertex-pool.md)：生命周期、预算与性能验证。

本文件只保留当前操作规范。排障结论写入专题文档，接口和生命周期约束写在相关代码旁；不要继续追加会话流水账、提交清单、已完成 TODO 或重复版本号。旧移植过程可查 Git 历史。
