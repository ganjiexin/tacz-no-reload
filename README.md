# TaCZ No Reload

<p align="center"><img src="src/main/resources/icon.png" width="160" alt="TaCZ No Reload icon"></p>

给 **TaCZ（Timeless and Classics Zero）** 枪械添加「无需换弹」功能的小型 NeoForge 1.21.1 模组。  
通过**原版 `/gamerule` 指令**启用，默认关闭，规则随世界存档保存。

## 功能

- **开火不耗弹**：所有 TaCZ 枪械（含默认枪包、Create Armorer、拼好枪皮肤包等自定义枪包）不消耗弹匣子弹、背包子弹或弹药盒，弹匣始终保持满的，不需要换弹。
- **禁用换弹动作**：按换弹键（默认 R）不会有反应，客户端不播放换弹动画和声音，服务端也不会开始换弹。
- **空枪自动补满**：已经被打空、打残的枪，拿在主手上会自动补满弹匣和膛内子弹。
- **保留枪械特性**：射速、后坐力、伤害、附件（包括扩容弹匣）照常生效；枪管过热等机制不变。
- **保留拉栓动作**：Kar98、M870、SPAS-12 等手动拉栓枪仍然需要拉栓，但拉栓和开火都不耗弹。
- **支持转管机枪**：原本直接从背包扣子弹的 minigun 不需要背包里有子弹也能直接开火。
- **不影响其他武器**：只拦截 TaCZ 枪械的弹药 / 换弹逻辑，不改动 Create 火炮、CBC 或原版武器。

## 适用环境

| 项目 | 版本 |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.264 |
| TaCZ (tacz-neoforge) | 1.1.8-hotfix-r7 |

其他 1.21.1 小版本理论上可以使用，但未测试。这是个人使用的小模组，建议先备份存档。

## 安装

1. 从 [Releases](../../releases/latest)（或仓库内 `dist/` 目录）下载 `tacz-no-reload-1.2.1.jar`。
2. 放进 Minecraft 实例的 `mods/` 文件夹。
3. 启动游戏。模组列表里会出现 **TaCZ No Reload 1.2.1**。

联机时服务端和客户端都建议安装（客户端用于同步屏蔽换弹预测动画）。服务端安装后由管理员执行一次规则指令，对全服玩家生效。

## 使用

进入存档后，在聊天框输入原版游戏规则指令：

```mcfunction
/gamerule taczNoReload true
```

| 指令 | 作用 |
| --- | --- |
| `/gamerule taczNoReload true` | 激活无换弹（对整个存档 / 服务器生效） |
| `/gamerule taczNoReload false` | 关闭无换弹，恢复正常弹药消耗与换弹 |
| `/gamerule taczNoReload` | 只查询当前是 `true` 还是 `false` |

- 默认值是 `false`（未激活）。
- `/gamerule` 的 Tab 补全列表里可以看到 `taczNoReload`。
- 规则保存在世界存档里：设成 `true` 后，退出重进、死亡重生都保持激活，直到再执行 `false`。
- `/gamerule` 是原版需要作弊 / OP 权限的指令：单人世界里如果没开作弊，可以暂停菜单 →「对局域网开放」→ 允许作弊，然后再输入指令。

## 工作原理

本模组不改 TaCZ 的 jar，也不靠改枪包数据，而是一个很小的 Mixin + 游戏规则模组：

- 注册一个与内置规则完全相同的布尔型游戏规则 `taczNoReload`（默认 `false`，分类 PLAYER）。原版没有公开的模组规则注册 API，所以模组在构造时用反射调用 `GameRules.register` 与 `BooleanValue.create`，存档 NBT、`/gamerule` 指令、Tab 补全均由原版自动处理。
- 客户端不会同步模组游戏规则的值，因此服务端在玩家 tick 中把规则状态镜像成一个隐藏的无限时长状态效果 `tacznoreload:no_reload`。客户端 Mixin 读取这个原版同步的效果；服务端直接读游戏规则（也覆盖非玩家射手）。

所有拦截都会先判断 `TaCZNoReloadMod.isActive(实体)`，未激活时原版逻辑完全不变：

| 目标 | 激活后的作用 |
| --- | --- |
| `ModernKineticGunScriptAPI.reduceAmmoOnce` | 开火时不扣弹匣 / 背包子弹，闭膛、开膛枪始终允许开火；手动拉栓枪仍然清空膛内标志，保留拉栓 |
| `ModernKineticGunScriptAPI.consumeAmmoFromPlayer` | Lua 射击脚本（如 Create Armorer 的转轮步枪）无法从背包抽走子弹 |
| `ModernKineticGunScriptAPI.removeAmmoFromMagazine` | 阻止 SPAS-12 连发分支、拉栓脚本等直接扣弹匣 |
| `AbstractGunItem.hasInventoryAmmo` | 让用背包供弹的转管机枪始终通过弹药检查 |
| `LivingEntityReload.reload` / `LocalPlayerReload.reload` | 服务端和客户端的换弹入口直接取消 |
| `PlayerTickEvent.Post` | 同步隐藏效果；激活时把主手 TaCZ 枪的弹匣补到当前附件允许的上限，并给闭膛枪补上膛内子弹 |

## 从源码构建

仓库里的 `dist/tacz-no-reload-1.2.1.jar` 是构建好的成品。想自己重新编译，可以用 JDK 21 和一份已安装好的 1.21.1 NeoForge + TaCZ 环境，Windows PowerShell：

```powershell
.\build.ps1 `
  -JdkHome 'C:\Program Files\Eclipse Adoptium\jdk-21.0.8+9' `
  -LibrariesDir "$env:APPDATA\.minecraft\libraries" `
  -TaczJar 'C:\path\to\mods\tacz-neoforge-1.21.1-1.1.8-hotfix-r7.jar'
```

- `build.ps1` 直接调用 `javac` / `jar`，不需要 Gradle；它会从 `LibrariesDir` 读取 NeoForge 21.1.264 和 Mixin 等依赖，把成品输出到 `dist/`。
- 如果 `JAVA_HOME` 已指向 JDK 21，可以省略 `-JdkHome`；库目录默认是 `%APPDATA%\.minecraft\libraries`。
- 脚本里写死了本模组编译时使用的 NeoForge / 依赖版本（见脚本顶部的 `$NeoForgeVersion` 和路径）。升级这些依赖时请同步修改。

## 更新日志

### 1.2.1

- 补上模组图标 `icon.png`，并在 `neoforge.mods.toml` 中通过 `logoFile = "icon.png"` 指定；游戏模组列表不再显示紫黑格子的「缺失纹理」占位图。
- 作者信息统一为 `ganjiexin`。

### 1.2.0

- 用原版 `/gamerule taczNoReload true|false` 开关无换弹功能，规则随世界存档保存。
- 激活后：弹匣不耗弹、换弹入口取消、空枪自动补满；保留手动拉栓枪的拉栓动作，minigun 无需背包子弹。
- 覆盖 Mixin 补丁：`ModernKineticGunScriptAPI`、`AbstractGunItem`、`LivingEntityReload`、`LocalPlayerReload` 及玩家 tick 同步。

## 许可

[MIT](LICENSE)

本项目与 TaCZ 官方无关。

---

### English summary

A tiny NeoForge 1.21.1 addon for TaCZ that removes reloading. Activate it with the vanilla command `/gamerule taczNoReload true` (false by default; saved with the world). While active, TaCZ guns never consume magazine, inventory or ammo-box rounds and the reload key is ignored. Manual-action guns keep their bolt action, and other modded weapons are unaffected.

Tested compile target: Minecraft 1.21.1, NeoForge 21.1.264, TaCZ 1.1.8-hotfix-r7. Build with JDK 21 via `build.ps1` (see above). MIT licensed.
