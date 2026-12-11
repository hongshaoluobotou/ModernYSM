# Minecraft 26.3 / 26.4 移植排障要点

以下整理自旧 AGENTS.md，仅保留可复用结论。加载器补丁会随版本变化；所列 26.3 方法签名须在修改前对目标 JAR 重新核对。当前依赖与源码选择以构建配置为准，旧排查过程见 Git 历史。

## 加载器差异

| 位置 | 要点 |
| --- | --- |
| NeoForge 双向网络 | `playBidirectional(type, codec, serverbound, clientbound)`；两个 handler 接反会让单机表面收包正常、同步却卡在 LOADING。检查线程、方向和 `isClientSide()`。 |
| Forge 网络 | handler 必须 `context.setPacketHandled(true)`，否则同一 payload 会继续交给 vanilla，产生空包和未知包日志。 |
| NeoForge / Forge 注册表 | mod 构造前内建注册表已冻结；通过 `RegistryImpl` 入队并在 `RegisterEvent` 落地。 |
| NeoForge mod 总线 | 重载、HUD、键位和网络注册先入队，再由预先挂好的 mod 总线监听统一落地。不要漏挂或重复挂接。 |
| Forge 事件 | EventBus 7 使用各事件类的静态 `BUS`；不能套用旧 `MinecraftForge.EVENT_BUS` 写法。 |
| NeoForge 元数据 | 图标键为 `iconFile`，Mixin 使用 `[[mixins]]`；Forge 图标仍为 `logoFile`。 |
| Forge Mixin | 使用清单的 `MixinConfigs`，`mods.toml` 的 `[[mixins]]` 不生效。开发目录和打包 JAR 都需要清单；维护 `gradle/forge.gradle` 与资源清单模板的一致性。 |
| Forge 开发资源 | 资源与 classes 输出到同一目录供 Slime Launcher 发现模组；FG7 需显式应用 `java` 插件。 |
| NeoForge 目录资源 | classpath 的目录 URL 可能为 null；资源根回落 `PlatformAPI.getModRoot()`，从内容根挑含 `assets/` 的目录。 |
| Night Config | Fabric 显式依赖并内嵌；NeoForge / Forge 已自带，不额外引入另一份实现。 |
| ImageStream | 客户端和服务端都需解码模型贴图，三个加载器都要内嵌；Forge 的 metadata 生成任务必须显式成为 JAR 任务依赖。 |

Gradle 9 对重复资源报错。调整 `processResources` / `sourcesJar` 时保留明确的重复条目处理策略。

## 输入：SDL 域

- `KeyEvent.key()` 是物理 scancode，`keycode()` 是布局键码；`KeyMapping` 的 `KEYBOARD` 域使用前者。
- `InputConstants.UNKNOWN` 是 scancode 0，不能沿用旧的 -1；后者会在 `KeyMapping.setAll` 中越界。
- 鼠标编号为左=1、中=2、右=3，使用 `MouseButtons` 常量。模型查询 `input_key_down` / `mouse_key_down` 也使用 SDL 域。
- 常见 scancode：A..Z=4..29，1..9=30..38，0=39，Enter=40，Esc=41，Tab=43，Space=44，Right/Left/Down/Up=79/80/81/82，LCtrl/LShift/LAlt=224/225/226，右侧为 228/229/230。
- `CharacterEvent` 不带修饰键，Alt 组合键不保证产生字符事件；依赖字符输入的快捷操作需要 `keyPressed(KeyEvent)` 兜底。
- 自定义键位分类用 `KeyMapping.Category.register(Identifier)`，直接构造不会进入排序列表。
- 验证鼠标操作经 `mouseHandler.onMove/onButton → handleAccumulatedMovement` 注入，避免手传参数掩盖编号错误。

## 渲染与 PiP

- GUI 实体必须经 `EntityRenderDispatcher.extractEntity` 提取，才能填充 state→entity 映射。直接 `renderer.createRenderState` 会绕开 YSM 接管。
- `WrapWithCondition` 语义是 true 保留 vanilla；项目部分辅助渲染方法沿用此约定。转成 `handled` 时注意极性，防止全部实体被跳过。
- 提交与实际绘制分离；预览实体的姿态不能在提交后立即还原。保持到 PiP 消费完成，旋转桥按渲染 state 存储并在消费后删除，避免同一玩家的世界/背包/HUD 互相污染。
- 动画推进依赖 `WorldRendererMixin` 的预计算链。替换事件挂点前核对时序，公开事件可能晚于实体提取；第一人称手部阶段也可能位于世界渲染返回之后。
- `TextureManager.register` 不触发自管理纹理上传；注册前在渲染线程创建纹理及 view 并上传，usage 需含 `USAGE_COPY_DST`。
- GUI 每帧只能 blur 一次；文字 alpha=0 会被丢弃。环形等图形走自定义 `GuiElementRenderState`，不用成千上万次 `fill` 采样；QUADS 每面四顶点，绕序与 vanilla fill 一致。
- 26.3 无 Iris 时使用 YSM 自定义管线；有 Iris 时回落 vanilla，半透明特例回落双面 cutout 以避免天空剪影。26.4 使用原版 RenderType。入口为 `YsmRenderTypes`。
- 鞘翅已恢复为可配置渲染，详见 [当前鞘翅规则](elytra-rendering.md)；旧记录中的“停用鞘翅层”已过时。

### 多预览与坐标

- 26.3 vanilla 按状态类共享一个 PiP renderer/纹理，多次提交会全部采样到最后的模型。YSM 使用 `YsmPreviewRenderState`，Fabric / Forge 由 `GuiRendererPreviewMixin` 和 `YsmPreviewRendererPool` 按 key 分配，NeoForge 经 `RegisterPictureInPictureRenderersEvent` 注册工厂并使用其池。
- `yes_steve_model_pip.mixins.json` 仅供 Fabric / Forge，不能直接加入 NeoForge 的共用配置。26.3 vanilla 的 `preparePictureInPictureState(T,int)` 返回 void，NeoForge 补丁版本为 `(T,int,boolean)` 返回 boolean。
- key 必须区分预览用途。模型格子用各自预览实体；主预览、HUD 与设置界面即使使用同一个 LocalPlayer，也需各自的 key。
- PiP region 就是硬裁剪边界。纸娃娃使用 `PipPreviewBounds` 按实测几何收紧区域，无测量时回退整屏；不能直接把配置框当作动画几何边界。
- PiP translation 是模型单位，+y 向屏幕下方，锚点是区域中心。脚底位置换算：`translation.x = (anchorX - centerX) / scale`，`translation.y = (anchorY - centerY) / scale`，其中 `centerY = y0 + (y1-y0)/2`。
- 相机 override 只传 `Rx(pitch)`，renderer 内部另做 conjugate 与 `rotateY(PI)`。不要重复传合成的 180° 旋转。
- 新建预览实体与载具须 `setId()`，否则提取 state 时会抛未分配实体 ID。
- 多模型测试须进模型包目录、等待同步与解析结束；根目录只有包图标，提前截图的空格子不能直接判为渲染失败。跨加载器对照先统一客户端配置。

## 音频路径

- Fabric：`YSMSoundInstanceFabricMixin` 接入 `FabricSoundInstance`。
- NeoForge：由补丁后的 `SoundInstance.getStream` 直接调用，无需额外重定向。
- Forge：`SoundEngineMixin` 包裹 `SoundBufferLibrary.getStream`，委托 `YSMSoundStreams`。

检查目标加载器补丁后的 `SoundEngine`，不要给 NeoForge 照抄 Forge 的注入点。

## 无头验证

已有 Xvfb 显示服务时，客户端运行环境可按以下设置（显示号按实际调整）：

```bash
DISPLAY=:99 SDL_VIDEODRIVER=x11 WAYLAND_DISPLAY= LIBGL_ALWAYS_SOFTWARE=1 \
JAVA_TOOL_OPTIONS=-Dorg.lwjgl.opengl.contextAPI=native \
timeout 180s ./gradlew :fabric-26.3:runClient
```

- `contextAPI=native` 使 LWJGL 使用 GLX，避免 SDL 在 libEGL 中找不到 `glXGetProcAddressARB`。此配方用于 OpenGL 冒烟，不验证 Vulkan。
- 诊断初始化放首个客户端 tick；入口期 `Minecraft.options` 可能为空。无窗口管理器时设 `pauseOnLostFocus=false`。
- 自动建世界使用 `createWorldOpenFlows().createFreshLevel(...)`。临时诊断可关闭懒加载，但仍需等待模型解析完成。
- 重生保持模型的测试先通过真实 C2S 切换链让客户端和服务端状态一致；只改客户端会被权威同步覆盖。
- NeoForge 的 `runClient --args=...` 不能照搬 Fabric 的传参方式，需要检查运行配置的 `programArguments`。
- 停止进程遵守根目录 AGENTS.md 的精确 PID 禁令；不要清理其他会话的显示服务、存档或临时目录。
