# ExcellentCrates — LMili 适配版

上游：nulli0n/ExcellentCrates-spigot（commit d9ba239，2025-12-14），GPL-3.0，
LICENSE 与署名保留原样。本目录是 LMili 适配副本，未推送。

## 改了什么

- 新增调度适配层 `su.nightexpress.excellentcrates.lmili.scheduler`
  （源自 LMili-Plugin-Template universal 抽象，另加 `runAsyncRepeating`）：
  运行时探测 LMili → Folia → Paper → Bukkit；LMili 上全部走统一调度
  `Mili.scheduler()`，禁止自建线程；Folia 走区域调度器，Bukkit/Paper 走
  BukkitScheduler。`CratesPlugin.lmiliScheduler()` 是唯一入口。
- 本插件自身的调度调用全部改走适配层，不再用 nightcore 的
  `runTask/runTaskAsync/addTask/addAsyncTask`：
  - `reportProblems`（Crate/KeyManager）：global（只打日志，不碰世界）。
  - DataManager 全部数据库读写与定时保存：async / async 周期。
  - CrateManager 粒子效果（1 tick）与定时保存、KeyManager 定时保存、
    HologramManager 全息刷新：async 周期（与上游 addAsyncTask 一致，
    delay 0；配置里的秒数换算为 tick，间隔 ≤0 时不启动，与 nightcore 一致）。
  - OpeningManager `tickOpenings`（1 tick）：global 周期（与上游 addTask
    同步定时器一致）。周期任务的句柄都在各 manager 的 onShutdown 取消。
- `src/main/resources/lmili.json`：id `nightexpress.excellentcrates`、
  type `plugin`、trust `LOCAL`、mainClass
  `su.nightexpress.excellentcrates.CratesPlugin`（通用插件声明主类供 LMili 检查）。
- `plugin.yml` 加 `folia-supported: true` 与 `mili-supported: true`。
- `pom.xml` 加 provided 依赖 paper-api 1.21.10（Folia 调度类型）与
  lmili-api 26.2-R0.3，运行时由服务端提供。
- **nightcore 依赖 2.10.0 → 2.17.2**（provided）：上游锁定的 2.10.0
  已从其 Maven 仓库下架，原样构建必死。已做 API 迁移（25 文件）：
  `bridge.item.AdaptedItem` → `integration.item.AdaptedItem`、
  `itemStack()` → `createItem()`、ItemAdapter 概念改为 ItemProvider
  （`ItemBridge.get().getProvider/adapt`、`AdaptedItem.of(provider, data)`）、
  `AdaptedItemStack.read` → `config.getOptional(path, AdaptedItem.class)`。
  配套使用本目录同级的 LMili 适配版 nightcore（`../nightcore`，
  新增 LMiliScheduler 走统一调度），菜单/对话框/命令等 nightcore
  内部调度随之走统一调度。

## 已知限制

- 硬依赖 nightcore（plugin.yml `depend: [nightcore]`），LMili 上需装
  适配版 nightcore；上游原版 nightcore 在 LMili 上只会走 Folia 调度。
- 纯净物品经 `ItemHelper.adapt()` 现在存为 `vanilla_definition`
  provider（2.17 设计路径），`matches()` 语义变严；旧配置
  `Provider/Data` 格式靠 nightcore 新 codec 的 legacy 分支迁移。
  两者均未实机验证，建议实机测编辑器选物品保存后重启读取。
- `playCrateEffects` / `tickHolograms` 按上游语义在 async 里读箱子位置、
  玩家与发粒子包；区域模型下这不严格安全，未改行为，只在此标注。
  `tickOpenings` 同时碰多个区域的玩家/物品栏，放在 global，未做
  per-entity 拆分。

## 构建

JDK 25 + Maven：`mvn -DskipTests package`。
验证记录（2026-12-26）：javac 整树编译通过。186 个源文件对
paper-api 1.21.11 + lmili-api 26.2-R0.2 + nightcore 2.17.2
（main/bridge/utils/paper/spigot）+ ProtocolLib/packetevents/
PlaceholderAPI `--release 21` 编译 EXIT=0（迁移前 115 错误）。
143 条 removal/deprecation 警告为既有旧 API 用法（ConfigValue 等），
非本次引入。注意 classpath 中 lmili-api 含 adventure 5.x 的 Bukkit
类，编译需配 adventure-api 5.2.0。整仓 Maven 构建与 LMili 实机
运行未验证。
