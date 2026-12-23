# ModernYSM

**把史蒂夫换成你喜欢的角色。** 支持自定义模型、动画和向服务器上传模型。

## 安装

[Actions](https://github.com/hongshaoluobotou/ModernYSM/actions)和[Releases](https://github.com/hongshaoluobotou/ModernYSM/releases)都有，[Actions](https://github.com/hongshaoluobotou/ModernYSM/actions)更新但缺少实际验证，可能崩客户端。若要下载[Actions](https://github.com/hongshaoluobotou/ModernYSM/actions)中构建好的版本，需要登录GitHub账号。

| Minecraft | 加载器 | 构建所用依赖 | GitHub Actions 构件 |
| --- | --- | --- | --- |
| 26.3 | Fabric | Loader 0.19.5、Fabric API 0.161.0+26.3 | `openysm-fabric-26.3` |
| 26.3 | NeoForge | NeoForge 26.3.0.99 | `openysm-neoforge-26.3` |
| 26.3 | Forge | Forge 26.3-66.1.2 | `openysm-forge-26.3` |
| 26.4 / 26.4.1 | Fabric | Loader 0.20.1、Fabric API 0.169.3+26.4.1 | `openysm-fabric-26.4` |
| 26.4 / 26.4.1 | Forge | Forge 26.4.1-68.0.0 | `openysm-forge-26.4` |
| 26.4 / 26.4.1 | NeoForge | NeoForge 26.4.1.0-beta | `openysm-neoforge-26.4` |

26.4 和 26.4.1 共用同一加载器的 JAR。请按游戏版本安装对应的加载器和 Fabric API。26.4 的 NeoForge 至少需要 26.4.0.34-beta。

## 使用

1. 在「选项 → 控制」中找到 YSM 的模型菜单、动画轮盘等按键，按需修改。
2. 自定义模型放入游戏目录的 `config/yes_steve_model/custom/`；该目录支持 `.ysm` 模型文件。
3. 客户端和服务器都安装配套版本时，可以使用服务器模型同步。服主可配置上传开关、大小限制和模型切换权限。

配置文件：
- `config/yes_steve_model-client.toml`：界面、显示与客户端行为。
- `config/yes_steve_model-server.toml`：服务器模型切换、上传等规则。

## 模组联动

> [!WARNING]
> 联动模组可能存在 bug，即使评级为 Excellent。遇到问题请提交 issue。

<details>
<summary>适配等级</summary>

- `None`（没适配/无对应MOD/效果未知）
- `Poor`（能跑不崩溃）
- `Well`（普普通通吧，大概率是以奇怪的方法适配了或者视觉上不完美的奇奇怪怪的啥的）
- `Good`（日志和肉眼几乎看不出BUG）
- `Excellent`（在Good基础上已被整合包多人游玩且验证过）

</details>

| 模组 | fabric-26.3 | forge-26.3 | neoforge-26.3 | fabric-26.4 | forge-26.4 | neoforge-26.4 | 获取链接 | 备注 |
|---|---|---|---|---|---|---|---|---|
| Touhou Little Maid | Excellent | None | Excellent | Good | None | Good | [配套 Releases](https://github.com/hongshaoluobotou/TouhouLittleMaid/releases) · [分支源码](https://github.com/hongshaoluobotou/TouhouLittleMaid) | 女仆模型、纹理、动画、预览与轮盘已接入。26.4 的 Fabric 和 NeoForge 均已通过 OpenGL、Vulkan 双客户端[联调验证](CONTRIBUTING.md#女仆联调)。TLM 无 Forge 版 |
| Iris | Well | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/iris) · [源码](https://github.com/IrisShaders/Iris) | 已有兼容回退；部分半透明模型改为镂空显示，可能丢失渐变透明 |
| Sodium | Well | None | None | Unknow | None | None | [Modrinth](https://modrinth.com/mod/sodium) · [源码](https://github.com/CaffeineMC/sodium) | 不作全组合兼容承诺；使用光影时同时核对 Iris 及前置 |
| Freecam | Excellent | None | Excellent | Excellent | None | Excellent | [Modrinth](https://modrinth.com/mod/freecam) · [源码](https://github.com/MinecraftFreecam/Freecam) | 已处理游离相机与身体判定，不代表所有版本已完整验证 |
| Tweakeroo | Well | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/tweakeroo) · [源码](https://github.com/maruohon/tweakeroo) | 已处理游离相机与身体判定，不代表所有版本已完整验证 |
| TweakerMore | Poor | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/tweakermore) · [源码](https://github.com/Fallen-Breath/tweakermore) | 纸娃娃存在光照 bug，显示全黑 |
| Better Combat | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/better-combat) · [源码](https://github.com/ZsoltMolnarrr/BetterCombat) | 旧版战斗联动未恢复 |
| Player Animator | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/playeranimator) · [源码](https://github.com/KosmX/fabricPlayerAnimation) | 旧版动画联动未恢复 |
| TaCZ (fork) | Excellent | Excellent | Excellent | Good | None | None | [见下表 TaCZ (fork)](#tacz-fork) | 26.3 支持三条移植线，26.4 已与 q14433686-arch 的 Fabric 分支联调 |
| Superb Warfare | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/superb-warfare) · [源码](https://github.com/Mercurows/SuperbWarfare) | 旧版武器联动未恢复 |
| SlashBlade | None | None | None | None | None | None | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/slashblade) · [源码／后继版本](https://github.com/flammpfeil/SlashBlade) | 旧版武器联动未恢复 |
| Iron's Spells 'n Spellbooks | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/irons-spells-n-spellbooks) · [源码](https://github.com/iron431/Irons-Spells-n-Spellbooks) | 旧版施法联动未恢复 |
| Curios | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/curios) · [源码](https://github.com/TheIllusiveC4/Curios) | 旧版装备联动未恢复 |
| Simple Hats | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/simple-hats) · [源码](https://github.com/fonnymunkey/SimpleHats) | 旧版帽子联动未恢复，不能沿用 TLM 的适配结论 |
| Cosmetic Armor Reworked | None | None | None | None | None | None | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/cosmetic-armor-reworked) | 旧版外观装备联动未恢复；源码入口见下载页 Source |
| Sophisticated Backpacks | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/sophisticated-backpacks) · [源码](https://github.com/P3pp3rF1y/SophisticatedBackpacks) | 旧版背包联动未恢复 |
| Carry On | Well | Well | Well | None | None | None | [Modrinth](https://modrinth.com/mod/carry-on) · [源码](https://github.com/Tschipp/CarryOn) | 适配 fabric-26.3 / forge-26.3 / neoforge-26.3 |
| ParCool | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/parcool) · [源码](https://github.com/alRex-U/ParCool) | 旧版动作联动未恢复 |
| First-person Model | Well | Well | Well | None | None | None | [Modrinth](https://modrinth.com/mod/first-person-model) · [源码](https://github.com/tr7zw/FirstPersonModel) | 适配 fabric-26.3 / neoforge-26.3 |
| Real Camera | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/real-camera) · [源码](https://github.com/xTracr/RealCamera) | 旧版相机联动未恢复 |
| SWEM | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/swem) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/swem) | 旧版载具联动未恢复 |
| Immersive Aircraft | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/immersive-aircraft) · [源码](https://github.com/Luke100000/ImmersiveAircraft) | 旧版载具联动未恢复 |
| Simple Planes | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/simple-planes) · [源码](https://github.com/przemykomo/simple-planes) | 旧版载具联动未恢复 |
| Create | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/create) · [源码](https://github.com/Creators-of-Create/Create) | 旧版专用联动未恢复 |
| Immersive Melodies | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/immersive-melodies) · [源码](https://github.com/Luke100000/ImmersiveMelodies) | 旧版乐器联动未恢复 |
| Oculus | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/oculus) · [源码](https://github.com/Asek3/Oculus) | 旧光影联动未恢复，当前路线为 Iris |
| OptiFine | None | None | None | None | None | None | [官方下载](https://optifine.net/downloads) · [官网](https://optifine.net/home) | 旧光影联动未恢复；不提供公开完整源码 |
| PatPat | None | None | None | None | None | None | [Modrinth](https://modrinth.com/mod/patpat) · [源码](https://github.com/LopyMine/PatPat) | YSM 自绘女仆摸头未接入，不能沿用 TLM 的适配结论 |

### TaCZ (fork)

| 移植线 | 已验证版本 | Fabric | NeoForge | Forge | 获取链接 |
|---|---|---|---|---|---|
| q14433686-arch | `1.2.0+fabric.26.3.R1` | ✓ | 无对应版 | 无对应版 | [源码／发布](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial) |
| q14433686-arch | `1.2.0+fabric.26.4.R1` | ✓ | 无对应版 | 无对应版 | [26.4 发布](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/releases/tag/26.4%E7%9A%84mod%E6%96%87%E4%BB%B6_1.2.0_R1) |
| Modrinth unofficial port | `0.8.6+fabric26.3` | ✓ | 无对应版 | 无对应版 | [Modrinth](https://modrinth.com/mod/tacz-refabricated-unofficial-port) |
| TACZ-updated | `1.1.8+mc26.3` | ✓ | ✓ | ✓ | [源码／发布](https://github.com/fmpapierz/TACZ-updated) |

### Carpet 系列

Fabric 专用，实机测过没问题👌

| 模组 | 已验证版本 | 获取链接 |
|---|---|---|
| Carpet | `26.3+v260915` | [源码／发布](https://github.com/gnembon/fabric-carpet) |
| TIS Addition | `1.84.0` | [源码／发布](https://github.com/TISUnion/Carpet-TIS-Addition) · [官网](https://carpet.tis.world) |
| AMS Addition | `26.3` | [源码／发布](https://github.com/Minecraft-AMS/Carpet-AMS-Addition) · [官网](https://minecraft-ams.github.io/carpetamsaddition/) |

## 开发

项目结构、构建命令和提交前检查见 [贡献指南](CONTRIBUTING.md)。

## 致谢与授权

感谢 Yes Steve Model、LegacyYSM、OpenYSM 及所有模型作者和贡献者。

项目代码采用 [MIT 许可证](LICENSE)。
