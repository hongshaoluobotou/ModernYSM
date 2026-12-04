# libs/maven —— 仓库内固化的远程依赖

这里存放从远程仓库取来、但需要**固定版本**才能稳定构建的依赖，作为本项目自建的
本地 Maven 仓库（根 `build.gradle` 里的 `YSMBundled` 仓库指向本目录）。

## ImageStream

| 项 | 值 |
| --- | --- |
| 坐标 | `com.github.TartaricAlkaline:ImageStream:1.0.0` |
| 来源 | JitPack 快照 `com.github.TartaricAlkaline:ImageStream:-SNAPSHOT`，解析出的构建为 `-b543665ea5-1`（上游 commit `b543665ea5`，构建号 1） |
| 上游 | https://github.com/TartaricAlkaline/ImageStream |
| 用途 | 纯 Java 的 AVIF / WEBP / JPEG 解码（Minecraft 不自带）。服务端与客户端都要用：`YSMFolderDeserializer` 解析 `.ysm` 包内贴图，`OuterFileTexture` 解析作者头像等 |

### 为什么要固化

`-SNAPSHOT` 在 Gradle 里是 changing module：默认 `cacheChangingModulesFor(24, 'hours')`，
缓存超过 24 小时之后**每次构建（包括 configure 阶段）都要向 jitpack.io 发一次 HEAD 校验**。
国内网络访问 jitpack 时快时慢，一旦撞上慢窗口就是

```
Could not HEAD 'https://jitpack.io/.../ImageStream--b543665ea5-1.pom' > Read timed out
```

构建在配置阶段失败，必须加 `--offline` 才能过。CI 每次都是干净缓存，更容易踩到。

固化后：解析只读本目录，本地与 GitHub Actions 都不再访问 jitpack。

### 版本号为什么是 1.0.0

上游从未发布过语义化版本（JitPack 只给 commit 构建号），因此自定 `1.0.0`。
不把 commit 写进坐标，是因为三套工具链对非 semver 版本号各有说法：
Loom 给 `include` 的 jar 生成 `fabric.mod.json` 时会报 `is not valid semver`，
NeoForge / Forge 的 JarJar 还要把版本区间写进 `metadata.json`。

### 更新方式

1. 从上游取新的构建产物（JitPack 的 `-SNAPSHOT` 或某个 commit 版本均可）。
2. 放进本目录 `<新版本>/ImageStream-<新版本>.jar`（+ `-sources.jar`、`.pom`）。
3. 同步修改 `fabric-26.3/`、`fabric-26.4/`、`neoforge-26.3/`、`forge-26.3/` 四个模块 `build.gradle` 里的依赖坐标。

### 校验

```
sha256sum ImageStream-1.0.0.jar
80dfa0ba27047772284fff39b46afc8321bebecd6d9a7257098bfa0d4dc7e6e9
```
