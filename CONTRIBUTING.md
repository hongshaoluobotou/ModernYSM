# 贡献指南

## 环境与构建

安装 JDK 25，使用仓库自带的 Gradle Wrapper。Windows 下把 `./gradlew` 换成 `gradlew.bat`。

| 命令 | 用途 |
| --- | --- |
| `./gradlew build` | 编译、测试并打包六个目标 |
| `./gradlew :fabric-26.3:test :fabric-26.4:test` | 在两套 Fabric 环境运行共享 JUnit 回归测试 |
| `./gradlew :fabric-26.4:runClient` | 启动 26.4 Fabric 开发客户端 |
| `./gradlew :neoforge-26.4:runClient` / `./gradlew :neoforge-26.4:runServer` | 启动 26.4 NeoForge 开发客户端或专用服务器 |
| `./gradlew :forge-26.4:runClient` / `./gradlew :forge-26.4:runServer` | 启动 26.4 Forge 开发客户端或专用服务器 |
| `./gradlew :fabric-26.3:runServer` | 启动 26.3 Fabric 开发服务端 |

首次构建需要下载 Minecraft 与加载器依赖。缓存完整后，可用 `./gradlew build --offline`。各模块的 JAR 位于各自的 `build/libs/`，同名产物不能互换。

## 目录结构

| 路径 | 内容 |
| --- | --- |
| `common/src/main/` | 共享 Java 源码与游戏资源 |
| `common/src/test/` | 由 `:fabric-26.3` 和 `:fabric-26.4` 运行的共享回归测试 |
| `fabric-26.3/`、`neoforge-26.3/`、`forge-26.3/` | Minecraft 26.3 加载器入口和平台桥接；目录名与 Gradle 项目名一致 |
| `fabric-26.4/` | Minecraft 26.4 Fabric 构建目标；复用 `fabric-26.3/` 源码，保留独立元数据 |
| `neoforge-26.4/` | Minecraft 26.4 NeoForge 构建目标，复用 `neoforge-26.3/` 的源码与元数据模板 |
| `forge-26.4/` | Minecraft 26.4 Forge 构建目标，复用 `forge-26.3/` 的源码与元数据模板 |
| `compat-stubs/` | 未启用联动的编译存根；是否选入由模块构建配置决定 |
| `compat-carryon/` | 仅由 26.3 三个目标选入的 Carry On 客户端联动；26.4 使用存根 |
| `compat-firstperson/` | 仅由 Fabric / NeoForge 26.3 选入的 First-person Model 联动；其他目标使用存根 |
| `compat-tlm/` | Fabric 和 NeoForge 两个版本共用的女仆模型与贴图界面，联动入口由各加载器提供 |
| `gradle/` | Wrapper、Forge / NeoForge 共用构建脚本、跨版本预处理脚本及其映射文件 |
| `libs/maven/` | 当前构建使用的本地 Maven 仓库和依赖来源说明 |
| `libs/legacy-1.20.1/` | 旧版联动参考，不加入当前构建类路径 |
| `docs/` | 项目文档素材，不是模组运行时资源 |

共享源码不直接依赖某一加载器。优先通过已有的平台桥接层调用加载器 API。处理 Minecraft 版本差异时，在原始源码使用 `//#if MC ...`；不要编辑 `<模块>/build/preprocessed/main/` 下的生成文件。资源和 Mixin JSON 不会经过预处理。

多个加载器共用且只依赖 Minecraft 或项目自身接口的类（例如网络消息编码与载荷）放在 `common/`。网络注册、事件挂接等加载器专用实现留在对应模块。只对部分目标启用的第三方联动不放进默认共享源码集。
可选联动由各目标的 `preprocessTarget.compat` 声明源码目录和替换的存根包。`tlm: null` 选入共享界面、加载器实现、依赖和可选模组声明。移除该键后使用存根。
联动专属资源（含 Mixin 配置）随该目录选入，加载器元数据按同一条件注册。共享联动测试放在 `compat-*/src/test/java`，由启用了对应实现的 Fabric 测试任务执行。

### 开发运行时开关

默认关闭。环境变量优先于对应的 Gradle 属性，可在 IDEA 的 Gradle 运行配置中填写。使用 `true`、`1`、`on` 开启，使用 `false`、`0`、`off` 关闭。加载器会独立扫描 `mods/`，请先移出手动安装的同名模组。

| 环境变量 | Gradle 属性 | 支持目标 |
| --- | --- | --- |
| `TLM` | `tlm_dev_runtime` | Fabric / NeoForge 26.3、26.4 |
| `CARRYON` | `carryon_dev_runtime` | 26.3 三个加载器 |
| `FIRSTPERSON` | `firstperson_dev_runtime` | Fabric / NeoForge 26.3 |
| `TACZ` | `tacz_dev_runtime` | 26.3 三个加载器和 Fabric 26.4，另可[指定分支](#tacz-联调) |

```sh
TLM=true ./gradlew :fabric-26.4:runClient
CARRYON=true ./gradlew :forge-26.3:runClient
FIRSTPERSON=true ./gradlew :neoforge-26.3:runClient
TLM=true CARRYON=true FIRSTPERSON=true TACZ=updated ./gradlew :fabric-26.3:runClient
```

### 女仆联调

| 26.4 加载器 | 客户端图形后端 | 专用服务器双客户端验证 |
| --- | --- | --- |
| Fabric | OpenGL、Vulkan | 换装、贴图切换、轮盘动作播放与停止均同步正常 |
| NeoForge | OpenGL、Vulkan | 换装、贴图切换、轮盘动作播放与停止均同步正常 |

Fabric 和 NeoForge 的 26.3、26.4 共用 `gradle/tlm.gradle`。默认仅编译联动代码，联调时加 `-Ptlm_dev_runtime=true`，服务端将任务换成 `runServer`。

```sh
./gradlew :fabric-26.3:runClient -Ptlm_dev_runtime=true
./gradlew :fabric-26.4:runClient -Ptlm_dev_runtime=true
./gradlew :neoforge-26.3:runClient -Ptlm_dev_runtime=true
./gradlew :neoforge-26.4:runClient -Ptlm_dev_runtime=true
```

依赖按以下优先级选择，路径相对于 OpenYSM 仓库根目录，也可使用绝对路径。

1. 指定单个 JAR，例如 `-Ptlm_fabric_jar_264=path/to/maid.jar`。属性名中的加载器可用 `fabric` 或 `neoforge`，版本可用 `263` 或 `264`。
2. 指定 `-Ptlm_local_dir=../TouhouLittleMaid`，从对应模块的 `build/libs` 读取与 `tlm_mod_version` 匹配的正式 JAR。先在女仆工程执行对应模块的 `assemble`。
3. 使用固定 Maven 构件。四个目标共用 `gradle.properties` 中的 `tlm_revision`。该提交发布到 Zaku 前，可从 OpenYSM 根目录一次性安装到项目专用的本地 Maven 仓库。

```sh
../TouhouLittleMaid/gradlew -p ../TouhouLittleMaid publishToMavenLocal \
  -Dmaven.repo.local="$PWD/.gradle/tlm-maven" \
  -PmavenRevision="$(git -C ../TouhouLittleMaid rev-parse HEAD)"
```

安装前确认女仆工程的 HEAD 与 `tlm_revision` 一致。发布前缺少本地构件时，26.3 使用 Zaku 已发布版本，26.4 仅用该 API 编译，开启联调会提示缺少匹配构件。四个构件全部发布后将 `tlm_published` 设为 `true`，统一从 Zaku 解析锁定版本。

### TaCZ 联调

[各移植版](README.md#tacz-fork)的依赖由 [Gradle 脚本](gradle/tacz.gradle) 按分支解析。前置和 `modrinth` 分支来自 Modrinth Maven，`refabricated` 通过 Ivy 从 GitHub Releases 获取。首次启用时联网下载，缓存完整后可用 `--offline`。模块下的 `libs/` 已忽略，放入其中的 JAR 不参与解析。

| `TACZ` | 移植线 | 目标 | 前置 |
| --- | --- | --- | --- |
| `refabricated` | q14433686-arch | Fabric 26.3 / 26.4 | Forge Config API Port，26.3 用 26.3.1，26.4 用 26.4.2 |
| `modrinth` | Modrinth unofficial port | Fabric 26.3 | Forge Config API Port 26.3.1 和 Player Animation Library 1.2.7 |
| `updated` | TACZ-updated | 26.3 三个加载器 | 无 |

```bash
TACZ=refabricated ./gradlew :fabric-26.4:runClient
TACZ=modrinth ./gradlew :fabric-26.3:runClient
TACZ=updated ./gradlew :neoforge-26.3:runClient
TACZ=false ./gradlew :fabric-26.3:runClient
./gradlew :fabric-26.3:runClient -Ptacz_dev_runtime=true
```

默认关闭。`true` 在 Fabric 选 `refabricated`，在 Forge / NeoForge 26.3 选 `updated`。环境变量 `TACZ` 优先于同样接受分支名的 Gradle 属性 `tacz_dev_runtime`。IDEA 中可在 Gradle 运行配置的环境变量栏填写 `TACZ=updated` 等。

`TACZ=updated` 首次启动时，Gradle 从 GitHub 下载 [TACZ-updated 的固定提交](https://github.com/fmpapierz/TACZ-updated/commit/3c153b4a0d0fcd2ddb51762461acb28aa25f2755)，用当前 JDK 25 和上游 Gradle Wrapper 执行对应加载器的 `shadowJar`。源码和产物位于模块的 `build/tacz/`。后续启动复用已有产物，执行 `clean` 后会重新构建。也可单独运行 `TACZ=updated ./gradlew :fabric-26.3:buildTaczUpdated` 预先构建。

## 提交前检查

- 运行 `git diff --check` 和 `./gradlew build`，不要提交构建产物、开发存档或临时探针。
- 注释优先解释设计约束、兼容原因和生命周期，不重复代码本身。历史排查过程放在维护记录中；公开接口用 Javadoc 说明调用约定。
- 渲染、输入或 Mixin 改动要启动对应客户端验证；涉及专用服务器类加载或联网同步的改动，也要验证对应服务端。
- 验证 Carry On 时，对 26.3 的 `runClient` 加 `-Pcarryon_dev_runtime=true`；也要检查未安装时的启动。该开关不改变发布包内容。
- Fabric / NeoForge 26.3 的 `runClient` 可加 `-Pfirstperson_dev_runtime=true` 验证 First-person Model。两个开关可同时启用；共存测试请分别检查本地第一人称、第三人称、纸娃娃和远程玩家，不能只看主菜单启动。
- 同时验证两个版本可用 `./gradlew :fabric-26.3:test :fabric-26.4:test -Ptacz_263_contract_jars=/path/to/tacz-26.3.jar -Ptacz_264_contract_jars=/path/to/TACZ-Refabricated-26.4.jar`。两个属性可单独使用。旧参数 `-Ptacz_contract_jars` 仅用于 26.3，优先使用 `-Ptacz_263_contract_jars`。未指定 JAR 的版本会跳过 TaCZ 契约检查。两个版本都检查共享接口，26.4 要求每个 JAR 的 `fabric.mod.json` 中 `depends.minecraft` 为 `26.4`，还检查第一人称渲染判定和第三人称提交字段。
- 与 TaCZ 26.3 或 Fabric 26.4 共存时，检查持动画物品、瞄准、切槽收枪以及过渡结束后的普通物品。收枪时即使真实主手已经切到普通物品，TaCZ 暂存的枪仍应继续使用 YSM 手臂。26.3 与 First-person Model 共存时，本地世界身体提取只跳过 TaCZ 自己的否决；NeoForge 的手部事件只让 First-person Model 自己不取消 TaCZ 的绘制，不撤销其他监听器的取消结果。
- 报告问题时，请附 Minecraft、加载器和模组版本；渲染问题请注明图形后端。操作规范见 [AGENTS.md](AGENTS.md)，移植排障结论见 [移植排障要点](docs/porting-notes.md)。
