# ModernYSM

**把史蒂夫换成你喜欢的角色。** 支持自定义模型、动画和向服务器上传模型。

## 安装

请选择与游戏版本和加载器匹配的 `openysm` JAR，放入 `mods/`。不同构建目标的 JAR 文件名相同，请按下载项的名称区分。所有构建目标均需要 Java 25 或更高版本，模组 ID 为 `yes_steve_model`。

| Minecraft | 加载器 | 构建所用依赖 | CI 下载项 |
| --- | --- | --- | --- |
| 26.3 | Fabric | Loader 0.19.5、Fabric API 0.161.0+26.3 | `openysm-fabric` |
| 26.3 | NeoForge | NeoForge 26.3.0.99 | `openysm-neoforge` |
| 26.3 | Forge | Forge 26.3-66.1.2 | `openysm-forge` |
| 26.4-rc-1 | Fabric | Loader 0.20.1、Fabric API 0.168.1+26.4 | `openysm-fabric-26.4` |

## 使用

1. 在「选项 → 控制」中找到 YSM 的模型菜单、动画轮盘等按键，按需修改。
2. 自定义模型放入游戏目录的 `config/yes_steve_model/custom/`；该目录支持 `.ysm` 模型文件。
3. 客户端和服务器都安装配套版本时，可以使用服务器模型同步。服主可配置上传开关、大小限制和模型切换权限。

配置文件：
- `config/yes_steve_model-client.toml`：界面、显示与客户端行为。
- `config/yes_steve_model-server.toml`：服务器模型切换、上传等规则。

## 26.3 模组联动

下表记录的是 26.3 的适配情况，不代表 26.4 已验证。26.4 暂未启用 Touhou Little Maid 联动。

> [!WARNING]
> 联动mod可能有很多bug，即便有✓。遇到bug请务必开个issue

| 模组 | 适配情况／限制 | 链接 |
|---|---|---|
| Touhou Little Maid | Fabric / NeoForge 已接入女仆模型、纹理、动画、预览与轮盘；TLM 无 Forge 版。 | [配套 Releases](https://github.com/hongshaoluobotou/TouhouLittleMaid/releases) · [分支源码](https://github.com/hongshaoluobotou/TouhouLittleMaid) |
| Iris | 已有兼容回退；部分半透明模型改为镂空显示，可能丢失渐变透明 | [Modrinth](https://modrinth.com/mod/iris) · [源码](https://github.com/IrisShaders/Iris) |
| Sodium | 不作全组合兼容承诺；使用光影时同时核对 Iris 及前置 | [Modrinth](https://modrinth.com/mod/sodium) · [源码](https://github.com/CaffeineMC/sodium) |
| Freecam | 已处理游离相机与身体判定，不代表所有版本已完整验证 | [Modrinth](https://modrinth.com/mod/freecam) · [源码](https://github.com/MinecraftFreecam/Freecam) |
| Tweakeroo | 已处理游离相机与身体判定，不代表所有版本已完整验证 | [Modrinth](https://modrinth.com/mod/tweakeroo) · [源码](https://github.com/maruohon/tweakeroo) |
| Better Combat | 旧版战斗联动未恢复 | [Modrinth](https://modrinth.com/mod/better-combat) · [源码](https://github.com/ZsoltMolnarrr/BetterCombat) |
| Player Animator | 旧版动画联动未恢复 | [Modrinth](https://modrinth.com/mod/playeranimator) · [源码](https://github.com/KosmX/fabricPlayerAnimation) |
| TaCZ (fork) | [3个fork](#tacz-fork)均已适配，含第一人称和第三人称的动作和模型 | [见下表 TaCZ (fork)](#tacz-fork)|
| Superb Warfare | 旧版武器联动未恢复 | [Modrinth](https://modrinth.com/mod/superb-warfare) · [源码](https://github.com/Mercurows/SuperbWarfare) |
| SlashBlade | 旧版武器联动未恢复 | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/slashblade) · [源码／后继版本](https://github.com/flammpfeil/SlashBlade) |
| Iron's Spells 'n Spellbooks | 旧版施法联动未恢复 | [Modrinth](https://modrinth.com/mod/irons-spells-n-spellbooks) · [源码](https://github.com/iron431/Irons-Spells-n-Spellbooks) |
| Curios | 旧版装备联动未恢复 | [Modrinth](https://modrinth.com/mod/curios) · [源码](https://github.com/TheIllusiveC4/Curios) |
| Simple Hats | 旧版帽子联动未恢复，不能沿用 TLM 的适配结论 | [Modrinth](https://modrinth.com/mod/simple-hats) · [源码](https://github.com/fonnymunkey/SimpleHats) |
| Cosmetic Armor Reworked | 旧版外观装备联动未恢复；源码入口见下载页 Source | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/cosmetic-armor-reworked) |
| Sophisticated Backpacks | 旧版背包联动未恢复 | [Modrinth](https://modrinth.com/mod/sophisticated-backpacks) · [源码](https://github.com/P3pp3rF1y/SophisticatedBackpacks) |
| Carry On | 旧版搬运动作联动未恢复 | [Modrinth](https://modrinth.com/mod/carry-on) · [源码](https://github.com/Tschipp/CarryOn) |
| ParCool | 旧版动作联动未恢复 | [Modrinth](https://modrinth.com/mod/parcool) · [源码](https://github.com/alRex-U/ParCool) |
| First-person Model | 旧版第一人称联动未恢复 | [Modrinth](https://modrinth.com/mod/first-person-model) · [源码](https://github.com/tr7zw/FirstPersonModel) |
| Real Camera | 旧版相机联动未恢复 | [Modrinth](https://modrinth.com/mod/real-camera) · [源码](https://github.com/xTracr/RealCamera) |
| SWEM | 旧版载具联动未恢复 | [Modrinth](https://modrinth.com/mod/swem) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/swem) |
| Immersive Aircraft | 旧版载具联动未恢复 | [Modrinth](https://modrinth.com/mod/immersive-aircraft) · [源码](https://github.com/Luke100000/ImmersiveAircraft) |
| Simple Planes | 旧版载具联动未恢复 | [Modrinth](https://modrinth.com/mod/simple-planes) · [源码](https://github.com/przemykomo/simple-planes) |
| Create | 旧版专用联动未恢复 | [Modrinth](https://modrinth.com/mod/create) · [源码](https://github.com/Creators-of-Create/Create) |
| Immersive Melodies | 旧版乐器联动未恢复 | [Modrinth](https://modrinth.com/mod/immersive-melodies) · [源码](https://github.com/Luke100000/ImmersiveMelodies) |
| Oculus | 旧光影联动未恢复，当前路线为 Iris | [Modrinth](https://modrinth.com/mod/oculus) · [源码](https://github.com/Asek3/Oculus) |
| OptiFine | 旧光影联动未恢复；不提供公开完整源码 | [官方下载](https://optifine.net/downloads) · [官网](https://optifine.net/home) |
| PatPat | YSM 自绘女仆摸头未接入，不能沿用 TLM 的适配结论 | [Modrinth](https://modrinth.com/mod/patpat) · [源码](https://github.com/LopyMine/PatPat) |

### TaCZ (fork)

| 移植线 | 已验证版本 | Fabric | NeoForge | Forge | 获取链接 |
|---|---|---|---|---|---|
| q14433686-arch | `1.2.0+fabric.26.3.R1` | ✓ | 无对应版 | 无对应版 | [源码／发布](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial) |
| Modrinth unofficial port | `0.8.6+fabric26.3` | ✓ | 无对应版 | 无对应版 | [Modrinth](https://modrinth.com/mod/tacz-refabricated-unofficial-port) |
| TACZ-updated | `1.1.8+mc26.3` | ✓ | ✓ | ✓ | [源码／发布](https://github.com/fmpapierz/TACZ-updated) |

<details>
<summary><strong>Fabric：Carpet 系列适配</strong>（专门实机适配的）</summary>

- **Carpet** `26.3+v260915`：[源码／发布](https://github.com/gnembon/fabric-carpet)
- **CarpetGUI** `2.0.0`：[源码／发布](https://github.com/hotpad100c/carpetgui)
- **TIS Addition** `1.84.0`：[源码／发布](https://github.com/TISUnion/Carpet-TIS-Addition) · [官网](https://carpet.tis.world)
- **AMS Addition** `26.3`：[源码／发布](https://github.com/Minecraft-AMS/Carpet-AMS-Addition) · [官网](https://minecraft-ams.github.io/carpetamsaddition/)
- **GUGU Addition** `1.1.3`：[Modrinth](https://modrinth.com/mod/carpet-gugu-addition) · [源码](https://github.com/DaCong114514qwq/Carpet-GUGU-Addition)
- **Gugle Carpet Addition** `2.12.8+build.97`（包装版）：[项目](https://github.com/Gu-ZT/gugle-carpet-addition) · [包装器源码](https://github.com/Cjsah/ModWrapper)
- **Ayaka Addition** `0.24.0`：[源码／发布](https://github.com/AyakaCraft/Carpet-Ayaka-Addition)
- **Extra Extras** `26.3-1.4.2`：[源码／发布](https://github.com/Thedustbustr/Carpet-Extra-Extras)
- **Ice Addition** `3.6.3`：[源码／发布](https://github.com/Ice2974/Carpet-Ice-Addition)
- **IGNY Addition** `1.21.1`：[源码／发布](https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition)
- **Org Addition** `1.46.0`：[源码／发布](https://github.com/fcsailboat/Carpet-Org-Addition)
- **PRY Addition** `1.3.1`：[源码／发布](https://github.com/brokeyuan/Carpet-PRY-Addition)
- **ROF Addition** `1.6.4.1`：[源码／发布](https://github.com/Melationin/ROF-Carpet-Addition)
- **REMS Addition** `1.3.33`：[源码／发布](https://github.com/Hure-herd/REMS-Carpet-Addition)
- **Crystal Carpet Addition** `1.15.0+mc26.3`：[Modrinth](https://modrinth.com/mod/crystalcarpetaddition) · [源码](https://github.com/Crystal0404/CrystalCarpetAddition)
- **Aji Addition** `2.3.0`：[Modrinth](https://modrinth.com/mod/carpet-aji-addition) · [源码](https://github.com/aji110905/Carpet-Aji-Addition)
- **FGA Addition** `1.7.1`：[源码／发布](https://github.com/halfkite/Carpet-FGA-Addition)

</details>

## 开发

项目结构、构建命令和提交前检查见 [贡献指南](CONTRIBUTING.md)。

## 致谢与授权

感谢 Yes Steve Model、LegacyYSM、OpenYSM 及所有模型作者和贡献者。

项目代码采用 [MIT 许可证](LICENSE)。
