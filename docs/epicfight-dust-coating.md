# 编辑史诗战斗的粉末涂抹动作

在 Forge 47.2.20 和 Epic Fight 20.9.7 下，客户端使用 Epic Fight 的 JSON 骨骼动画。文件位于 [biped 目录](../src/main/resources/assets/lhmiracleroad/animmodels/animations/biped/)。

| 视角 | 主手持武器 | 副手持武器 |
| --- | --- | --- |
| 第三人称 | [dust_coating.json](../src/main/resources/assets/lhmiracleroad/animmodels/animations/biped/dust_coating.json) | [dust_coating_left.json](../src/main/resources/assets/lhmiracleroad/animmodels/animations/biped/dust_coating_left.json) |
| 第一人称 | [dust_coating_first_person.json](../src/main/resources/assets/lhmiracleroad/animmodels/animations/biped/dust_coating_first_person.json) | [dust_coating_left_first_person.json](../src/main/resources/assets/lhmiracleroad/animmodels/animations/biped/dust_coating_left_first_person.json) |

四份文件各自独立。`_left` 指 Epic Fight 把武器挂在 `Tool_L`，粉末挂在 `Tool_R`。第一人称需要开启史诗战斗的第一人称模型。没有安装史诗战斗时，模组沿用普通涂抹动作。

## 调整动作

- 第三人称在 0 至 0.25 秒抬手，随后由慢到快擦过刀身。约 1.1 秒时持刀手开始加速抽离，1.25 至 1.60 秒顺势向下振刀，随后直接收势。调整时保留手腕先下沉、刀尖稍后跟上的节奏。
- 第一人称保留独立动作。1.75 至 2.35 秒以握柄为轴转一圈，2.35 至 2.60 秒恢复持握姿势。调整第一人称转刀时保留持武器一侧的 `Tool` 中间关键帧，否则插值会跳过整圈旋转。
- 客户端将每份动画映射到 52 个游戏刻。服务器在第 29 刻结算附魔和粉末消耗，第 35 刻结束涂抹。最后 17 刻只播放动作，攻击或释放技能可以打断。
- 用 Epic Fight 的人形骨架导出矩阵格式的动作。保留首条 `Root` 轨道用于坐标转换，根骨骼和腿部仍由战斗姿势控制。调整上身可编辑 `Torso`、`Chest` 和 `Head`。
- `Shoulder`、`Arm`、`Hand` 控制两臂，`Tool` 控制握持角度。后缀 `_R` 和 `_L` 分别表示右侧和左侧。粒子跟随粉末所在的 `Tool` 骨骼。
- 手动编辑时，`time` 是按秒递增的时间数组，每个时间都要有一行对应的 `transform`。每行是含 16 个数字的 4×4 局部变换矩阵。每条轨道至少保留两个关键帧。

## 在游戏中预览

1. 在开发环境中修改源文件后，运行 Gradle 的 `processResources`，或用 IDE 将资源同步到正在使用的输出目录。使用资源包时，直接替换包内 `assets/lhmiracleroad/animmodels/animations/biped/` 下的同名文件。
2. 回到客户端，按 **F3 + T**，等待资源重载完成。下次涂抹会读取新文件。
3. 进入战斗模式，分别试用主手和副手粉末。重复测试可换一把尚未涂抹的武器。若某个动作没有播放，在客户端日志中搜索 `Cannot play` 和文件名，修正后再次重载。
