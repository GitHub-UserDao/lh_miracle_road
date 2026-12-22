# LH Miracle Road

模组 ID 为 `lhmiracleroad`。提供职业、加点、灵魂、饰品、装备限制、战利品袋和神秘符石。运行时需要 LH Weapon Strengthen 1.x 和 Curios 5.12.1 或更高的 5.x 版本。

保留同级目录 `../lh_weapon_strengthen`。在 IDE 中打开本项目的 Gradle 工程会同时加载前置源码，构建会分别输出两个 JAR，无需把前置放进 run/mods。

## 本地开发

Minecraft 1.20.1，Forge 47.2.20，JDK 17。两个 Git 仓库在同一目录下，分支均为 `1.20.1`。升级时在两边分别创建对应版本的分支，切回旧版也要分别切换。

在本仓库根目录用 PowerShell 执行。开发运行与配置保存在当前项目的 `run` 中。

```powershell
.\gradlew.bat runClient
.\gradlew.bat runGameTestServer
.\gradlew.bat build
```

GameTest 使用默认配置。发布包在各自的 `build/libs`。先用新存档和新配置测试，旧版的物品、方块、属性等有部分已经换了命名空间，尚未提供旧存档迁移。请勿与原来的单体版同时安装。

## 配置与联动

管理员执行 `/lh_miracle_road config` 或 `/lh_weapon_strengthen config`，先选模组再进入对应编辑器。职业、装备限制和饰品等保存在 `config/lhmiracleroad/` 和同名前缀的 TOML。强化和武器识别在前置侧编辑。

`integration/RoadIntegration.java` 注册灵魂结算、神秘符石和职业词条。在两者同时安装时，强化台按原费用扣除灵魂。神秘符石仅在本模组注册，使用下界合金或远古重锤，消耗 5000 灵魂，取出时随机生成职业词条。新增子模组的接入方式见前置 README。
