[English](README.md) | [简体中文](README.zh-CN.md)

# 虚无圣殿（Temple of Nihility）

**Temple of Nihility `0.5.0-beta.8`** 是一款面向 **Minecraft 26.1.2 / NeoForge 26.1.2.124** 的独立风格内容模组。它剥离传统西幻魔力与玄学套路，以「**失序 / 归寂 / 虚空 / 虚无**」为存在递减轴，呈现无色空间扭曲、断界浮空圣殿、五阶雕琢兜帽归尘与圣者首领战、38 件动态像素装备与 Curios 饰品、无刷屏虚无能量 HUD、归零祭坛仪式与虚空宝库多方块仓储网络。

## 版本与分支

| 分支 | Minecraft | Loader | Loader 版本 | Mod 版本 | 发布产物 |
|---|---|---|---|---|---|
| `main` / `release/neoforge-26.1.2`（公开测试版 / Pre-release） | `26.1.2` | NeoForge | `26.1.2.124+` | `0.5.0-beta.8` | `temple-of-nihility-neoforge-26.1.2-0.5.0-beta.8.jar` |

> 请从 [GitHub Releases](https://github.com/xxsxjt/xxsx-mc-temple-of-nihility/releases) 下载对应 Minecraft 版本的 JAR（`Latest` 指向 **NeoForge 26.1.2 `0.5.0-beta.8`** 公开测试版）。

## 核心内容

| 模块 | 内容说明 |
|---|---|
| **独立无色空间美学** | 告别紫色魔力与霓虹特效：全粒子采用无色银白折射、冷灰与吸光暗核；五阶归尘与圣者首领均具备雕琢石质兜帽、无面黑隙面甲与空间剪切断刃 |
| **四系装备与动态美术** | 7 件虚无兵器/工具、4 件虚无护甲、27 件四系 Curios 饰品（共 38 件），配备 32×32 八帧动态像素贴图、第一/第三人称连招动画与校准握持 |
| **无刷屏虚无能量 HUD** | 锚定快捷栏右侧（自动避让攻击指示器），实时显示虚无能量、负能欠债、4 件套反击/过载倒计时、连击豆与归寂护膜，支持高频微提示聚合与音效节流 |
| **三阶武器与 2/4 件护甲** | 归尘剑/斧 → 裂隙战刃/战斧 → 终局四系圣殿兵器（归墟匕首、归零之刃、断界巨刃、虚无战斧）；护甲提供回能、负面衰减、自动修复与 25% 相位闪避反击 |
| **六大圣殿原型与圣者首领** | 自然生成 6 种程序化圣殿原型（含断界悬空尖塔、冻结浮石、地下密室与主题变体），迎战五阶归尘与「虚无圣者」首领战（Boss 血条、抹除线、缺失区域与虚无终式） |
| **归零祭坛与仪式** | 0–III 级多方块祭坛仪式，支持归尘 → 残片 → 结晶 → 符文 → 封印 → 核心 → 奇点逐级进阶，原生支持 JEI 仪式查询 |
| **虚空宝库与传输核心** | 多方块联网仓储（单块 243 格，支持升级、搜索、排序、3×3 合成、所有权保护与区块常加载）；支持便携虚空终端（默认 `O` 键）与物品/流体/能量传输核心 |
| **游戏内指南** | 书 + 空寂石/残片/归尘 任意合成《虚无圣典》，内置中英双语完整玩法、祭坛结构与联动说明 |

## 依赖与联动

- **Java**: `25`
- **Minecraft**: `26.1.2`
- **NeoForge**: `26.1.2.124+`
- **必需**: Curios API `15.0.0+26.1.2`
- **可选**: JEI `29.53.0.112+`、Waystones `26.1.2.16+`

## 本地构建

需要 **JDK 25**（Gradle 9.2.1 + ModDevGradle 2.0.148）：

```bash
./gradlew check build --no-daemon
```

构建产物输出于 `build/libs/temple-of-nihility-neoforge-26.1.2-0.5.0-beta.8.jar`。

## 开源协议（License）

Temple of Nihility 采用 **GNU Affero General Public License v3.0 only (`AGPL-3.0-only`)** 开源协议发布。完整协议文本见根目录 [LICENSE](LICENSE)。

## 治理与合规入口

- [NOTICE.md](./NOTICE.md) — 原创声明、公开规范来源与非官方关联说明
- [CONTRIBUTING.md](./CONTRIBUTING.md) — 贡献规范与双语文档同步约定
- [SECURITY.md](./SECURITY.md) — 安全政策与漏洞反馈方式
- [CHANGELOG.md](./CHANGELOG.md) — 版本变更记录
- [LICENSE](./LICENSE) — GNU AGPLv3
