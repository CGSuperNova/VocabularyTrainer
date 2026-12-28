# 变更日志

本文件所有重要变更均会记录在此。

格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

> 形如 `<...>` 的内容为待确认信息占位符（当前仅仓库地址无法确认），发布时请按实际情况替换。

## [Unreleased]

<!-- 尚未发布的变更记录在此。当前暂无已确认的待发布条目。 -->

## [1.1.4] - 2026-12-28

新增打卡词数自由选择，并让完成奖励按实际打卡词数调整。

### Added

- **打卡词数选择**：开始学习前弹出词数选择 Dialog（`singleOption` 下拉列表），可在 **5–200** 之间以 **5** 为步长自由选择本次打卡词数（共 40 个可选值）；`/vocab learn [book] [words]` 也可直接指定词数，非法值会收到范围提示。
- **词数偏好持久化**：玩家选择会记录到 `vt_player` 表的新列 `word_count`（旧数据库启动时自动 `ALTER TABLE` 补列），主菜单显示当前打卡词数，下次选择弹窗默认选中上次的值；未选择过时回退到 `books.questions-per-session` 并自动取整到 5–200 网格。
- **奖励按词数缩放**：`rewards.yml` 的 `completion` 新增 `count-scaling`（默认 `true`）与 `base-count`（默认 `10`）；完成奖励的 `MONEY`/`EXP` 按「实际完成词数 ÷ `base-count`」缩放，并与正确率系数叠乘。`COMMAND` 奖励新增 `%count%` 占位符（本次实际完成词数）；阶梯奖励仍只按正确率缩放。
- **结果摘要实际化**：结果 Dialog 的奖励摘要改为显示缩放后的实际金额，与实际发放保持一致（同时去掉金币金额多余的 `.0` 尾数）。

### Changed

- **新增界面**：`ui/WordCountDialog` 词数选择界面；`UIManager` 新增 `promptStudy` 与带词数参数的 `startStudy(player, bookId, count)`，`finishStudy` 将本次实际完成词数传给奖励服务。
- 主菜单新增当前打卡词数显示；「开始学习」与 `/vocab learn` 均先进入词数选择界面。
- `books.questions-per-session` 语义调整为「未选择过词数时的默认值」，有效值按 5–200、步长 5 取整。
- 语言文件（`zh_CN` / `en_US`）新增词数选择相关文案与非法词数提示，占位符保持一致。

### 升级注意事项

- **数据库**：`vt_player` 表会自动补加 `word_count` 列（SQLite / MySQL / MariaDB 均执行 `ALTER TABLE`，列已存在时静默忽略），无需手动迁移。
- **奖励默认变化**：已有服务器的 `rewards.yml` 若未包含新键，`completion.count-scaling` 默认按 `true`、`base-count` 默认按 `books.questions-per-session`（默认 10）生效；如希望保持旧的固定奖励，请在 `rewards.yml` 中显式设置 `completion.count-scaling: false`。
- **语言文件**：已有 `language/*.yml` 不会被覆盖，新增文案会由内置默认值自动补齐；如需自定义可自行编辑对应语言文件后执行 `/vocab admin reload`。

## [1.1.3] - 2026-12-27

跨版本与跨服务端兼容性加固：正式支持 Paper 26.x 与 Folia，并对非 Paper 核心做优雅降级。

### Added

- **Folia 支持**：`plugin.yml` 新增 `folia-supported: true`；新增 `util/SchedulerBridge`，将全部调度调用统一到 Paper 与 Folia 通用的 `AsyncScheduler` / `GlobalRegionScheduler`，避免 Folia 上 `Bukkit.getScheduler()` 抛出 `UnsupportedOperationException`。
- **非 Paper 核心优雅降级**：启动时检测 Paper Dialog API 与区域调度器是否存在；在 Spigot / Bukkit / Sponge 等缺少 Dialog API 的服务端上输出明确提示并自动禁用，避免 `NoClassDefFoundError` 崩溃堆栈。

### Changed

- 全部 15 处 `Bukkit.getScheduler()` 调用替换为 `SchedulerBridge.runAsync` / `runSync` / `cancelAll`。

### 兼容性验证

- Paper 26.1.2 / 26.2 / 26.3 三个稳定版：Maven 逐版本编译通过，91 个 API 符号引用全部匹配。
- Paper 1.21.7–1.21.11：源码编译与符号校验通过。
- Folia 26.3：源码编译与符号校验通过（API 与 Paper 一致）。
- Spigot 1.21.7：验证主类可加载且环境检测返回 false（Dialog API 缺失），可优雅禁用。

### 升级注意事项

- 本插件仅支持 Paper 及其兼容分支（Folia、Purpur 等）；Spigot / Bukkit / Sponge 无法运行（Dialog API 为 Paper 专有）。
- Folia 上首次运行需要 `folia-supported: true`，已在本次加入；无需其他配置或数据迁移。

## [1.1.2] - 2026-12-27

兼容性修复：将最低支持版本调整为 Paper 1.21.7，使插件在 Paper 1.21.7–1.21.11 全系列核心上均可正常加载与运行。

### Changed

- `plugin.yml` 的 `api-version` 由 `1.21.11` 降为 `1.21.7`（Dialog 开发者 API 的最低引入版本）；`pom.xml` 的 `paper-api` 编译依赖同步对齐到 `1.21.7-R0.1-SNAPSHOT`，以最低支持版本为基线编译，避免误用高版本 API。

### Fixed

- 修复插件在 Paper 1.21.7–1.21.10 核心上因 `api-version: '1.21.11'` 被拒绝加载（`InvalidPluginException: Unsupported API version`）的问题。

### 兼容性验证

- 逐版本（1.21.7 / 1.21.8 / 1.21.9 / 1.21.10 / 1.21.11）编译全部 29 个源码文件，均通过。
- 对比 5 个版本的 Dialog API 公开签名，完全一致。
- 字节码级符号校验：1.21.11 编译产物引用的 86 个 Paper/Bukkit/Adventure API 方法在 1.21.7 中均存在且签名匹配。

### 升级注意事项

- 最低 Paper 版本正式降为 `1.21.7`（Dialog API 起点）；低于 1.21.7 的 Paper 或 Spigot/CraftBukkit 不支持。客户端需为 1.21.6+ 才能显示 Dialog。
- 现有配置与数据库无需迁移，功能与 v1.1.1 完全一致。

## [1.1.1] - 2026-12-26

体积优化版本：裁剪 SQLite 原生库并以 MariaDB Connector/J 替代 MySQL Connector/J，在保持功能与使用体验不变的前提下将 JAR 从约 19 MB 降至约 4.4 MB。

### Changed

- **裁剪 SQLite 原生库**：在 `maven-shade-plugin` 中过滤 `org.xerial:sqlite-jdbc`，仅保留主流平台原生库（Linux x86_64 / aarch64、Linux-Musl x86_64、Windows x86_64、Mac aarch64），其余架构与系统（Android、FreeBSD、AIX、ppc64、riscv64 等）不再打包。
- **替换数据库驱动**：以 `org.mariadb.jdbc:mariadb-java-client:3.5.11` 替代 `com.mysql:mysql-connector-j:9.2.0`；`DatabaseManager` 改用 `org.mariadb.jdbc.Driver` 与 `jdbc:mariadb://` URL。MariaDB Connector/J 同时兼容 MariaDB 与 MySQL 线协议，且无 Protobuf 等传递依赖。

### Removed

- 不再打包 MySQL Connector/J 及其 Protobuf 依赖，以及非主流平台的 SQLite 原生库。

### Fixed

- 数据库类型 `mysql` 与 `mariadb` 现统一由内置 MariaDB Connector/J 驱动处理，连接参数（`useSsl`、`autoReconnect`）与驱动匹配。

### 升级注意事项

- **部署架构**：若服务器运行在被裁剪掉的架构/系统上（如 Linux ARMv7、FreeBSD、Alpine aarch64 等），SQLite 将无法加载原生库；请在 `pom.xml` 的 `org.xerial:sqlite-jdbc` shade 过滤规则中取消对应平台的排除项后自行重新构建。
- **MySQL/MariaDB 连接**：配置键 `database.mysql.*` 与 `database.type` 的 `mysql`/`mariadb` 取值保持不变，无需修改配置；底层驱动已切换为 MariaDB Connector/J，其 SSL 参数名为 `useSsl`（由插件自动映射 `database.mysql.use-ssl`）。

## [1.1.0] - 2026-12-23

在 v1.0.0 基础上新增统计、更新检测、热加载、多语言深化与当日单词不重复等能力。

### Added

- **bStats 统计**：接入 `bstats-bukkit:3.2.1`（插件 ID `36219`），并在 shade 时将 `org.bstats` 重定位至 `org.buzizi.com.vocabularyTrainer.lib.bstats`；附带当前语言与已加载词书数量自定义图表。
- **更新检测**：启动时异步检测新版本，优先 GitHub Releases，无法连接时回退 Modrinth；发现新版本时提醒控制台及在线管理员（需 `vocab.admin` 权限），管理员后续上线也会收到提醒；`config.yml` 新增 `check-update`（布尔）开关。
- **PlugMan 热加载兼容**：`onDisable` 完整取消任务、注销监听、关闭数据库、关闭 bStats、清理会话与缓存，所有可变状态均为实例级，可安全热重载。
- **多语言深化**：新增 `language/zh_CN.yml`（默认中文）与 `language/en_US.yml`（英文），将界面、命令、奖励与日志文本全部抽取到语言文件；`config.yml` 的 `language` 字段现可真正切换语言，并新增 `/vocab admin language <zh_CN|en_US>` 命令；`auto-detect-language` 开关启用时按服务器出口 IP 所在地区向管理员建议合适的语言（仅提醒，不自动更改）。
- **当日单词不重复**：新增 `vt_seen_word` 表（按 `uuid`、`book_id`、`seen_date`、`word_hash` 联合主键），同一玩家在同一本词书、同一天内已出现的单词不会在之后的会话中重复出现；跨天自动重置，并定期清理 7 天前的记录。
- **GitHub Actions 自动构建与发布**：新增 `.github/workflows/build-and-release.yml`，每次推送到分支时自动用 JDK 21 + Maven 打包 JAR，并读取 `plugin.yml` 版本发布对应的 GitHub Release（同版本重复推送更新已有 Release 的资产，不重复建 tag；也支持手动触发）。

### Changed

- 所有界面、命令与提示文案改由语言文件驱动，占位符统一为 `{name}` 形式；`config.yml` 移除原 `messages` 段，改由 `language/` 目录承载文案。
- `QuestionGenerator#generate` 新增支持排除已见单词的重载；`VocabRepository#loadFromDirectory` 的日志回调改为「语言键 + 占位符」形式。
- `UIManager#startStudy` 改为异步查询已见单词与出题，再切回主线程展示 Dialog。

### Removed

- **破坏性变更**：`config.yml` 中的 `messages.*` 段已移除，迁移至 `language/<语言>.yml`。升级后旧 `messages` 段不再生效，自定义文案请改在语言文件中设置。

### Fixed

- 修复旧版 `config.yml` 中 `language` 字段仅为预留、未实际切换文案的问题。
- 异步回调与 Dialog 按钮回调增加 `isEnabled()` 校验，避免热重载或插件禁用后旧回调继续操作已释放的组件。

### Security

<!-- 暂无已确认的安全相关变更。 -->

### 升级注意事项

- **语言文件**：首次启动会生成 `language/zh_CN.yml` 与 `language/en_US.yml`（不覆盖已有文件）。原 `config.yml` 中的 `messages` 段已废弃，如需自定义文案请编辑语言文件后执行 `/vocab admin reload`。
- **默认语言**：`config.yml` 的 `language` 默认 `zh_CN`；如需英文可改为 `en_US` 或执行 `/vocab admin language en_US`。`auto-detect-language` 仅向管理员给出建议，不会自动更改。
- **数据库新表**：新增 `vt_seen_word` 表，随启动自动创建，无需手动迁移；沿用 `database.table-prefix` 前缀（默认 `vt_`）。
- **bStats**：如不希望上报统计数据，可在 bStats 的 `config.yml` 中关闭（`enabled: false`）。bStats 已重定位，不会与其他插件冲突。
- **更新检测**：默认开启，仅向控制台与 `vocab.admin` 提醒，不自动下载或安装更新；如无外网可设 `check-update: false` 关闭。

## [1.0.0] - 2026-12-20

首个正式版本。基于 Paper 1.21.11 原生 Dialog API 的完整词汇训练闭环，包含打卡、连续天数与 Vault 经济奖励。

### Added

- 基于 Paper 原生 Dialog API 的全部界面：主菜单、词书列表、答题、结果与统计，无 Inventory GUI。
- 四选一答题：每题以四个独立按钮呈现四个中文释义，点击即作答；答题界面实时显示当前进度（第几题/共几题）、已答题数、正确率与上一题对错；显示单词、音标与例句（若词库提供）。
- 词库加载：逐行流式解析 JSONL，兼容 KyleBing/english-vocabulary 的 `full` 与 `simple` 两种 schema，异步加载。
- 出题逻辑：干扰项从同词性、释义长度相近的候选池中随机抽取，并做长度截断以避免视觉泄露。
- 打卡与连续天数状态机：触发式跨天判定，支持漏签中断与宽限天数配置。
- 奖励系统：支持 `MONEY`（Vault）、`COMMAND`、`EXP`、`PERMISSION` 四类奖励；完成奖励可按正确率缩放；每日首次完成发放；连续天数 3 / 7 / 14 / 30 阶梯奖励。
- **按词书分别配置奖励**：在 `rewards.yml` 的 `books.<词书id>` 下可为不同词书设置各自的完成奖励与阶梯奖励；未配置的词书沿用全局奖励。
- 数据持久化：HikariCP 连接池，SQLite（默认）/ MySQL / MariaDB（可选），`vt_player` 表记录打卡、连续天数与答题统计。
- 命令 `/vocab`（别名 `/vt`、`/vocabulary`）及子命令 `learn`、`status`、`admin book list`、`admin reload`，支持 Tab 补全。
- 权限节点：`vocab.use`、`vocab.status`、`vocab.admin`、`vocab.reward.daily`。
- `config.yml` 与 `rewards.yml` 配置文件，首次启动自动生成。
- Vault 软依赖：缺失金币后端时跳过 `MONEY` 奖励并告警，其余奖励正常工作。
- 会话有效性校验：答题回调中校验会话是否仍活跃，并校验回调对应的题号，忽略玩家退出或旧界面的过期点击；防止上一题的回调串到当前题。

### Changed

- 优化：奖励发放（Vault 存款、命令执行）切回主线程执行，数据库读写在异步线程完成，避免阻塞主线程。
- 优化：答题选项由 `singleOption` 单选输入改为四个独立按钮（`multiAction`），作答更直接；按钮宽度显式限制在合法范围（1–1024）。
- 优化：答题界面增加实时状态栏（进度、已答题数、正确率、上一题对错）。
- 优化：奖励按当前会话的词书 id 选取对应配置，结果 Dialog 的奖励摘要同步反映词书级奖励。
- 文档：新增 `README.md` 与 `CHANGELOG.md`。

### Deprecated

- `config.yml` 中的 `prefix`、`already-checked-in`、`correct`、`wrong`、`no-active-session` 消息键已定义但当前代码未调用，暂不建议使用。

### Removed

- **破坏性变更**：不提供 `ITEM` 奖励类型。物品奖励请改用 `COMMAND` 类型配置 `give` 命令，以避免插件自行维护物品序列化。
- 不使用 Inventory GUI、资源包或协议库实现界面，全部改为 Paper 原生 Dialog。

### Fixed

- 修复奖励权限授予时调用不存在的 `PermissionAttachment#setRemovalTimestamp` 导致的编译失败，改为无时限权限附件。
- 修复干扰项反复复用的问题：从长度相近的候选池中随机抽取，并加入兜底扩展逻辑。
- 修正 Dialog API 调用以匹配 Paper 1.21.11 实际签名（如使用 `OptionEntry.create(...)`、`DialogResponseView#getText(...)`）。
- 修正词库目录相对路径解析：相对路径统一基于服务器根目录。
- 修复过期答题回调可能串题的问题：回调携带题号，题号不匹配时直接忽略。

### Security

<!-- 暂无已确认的安全相关变更。 -->

## 升级注意事项

- **奖励配置迁移**：旧配置中若存在 `ITEM` 类型奖励，需改写为 `COMMAND` 类型（例如 `give %player% diamond 1`），否则该奖励项会被忽略。
- **答题交互变更**：选项由单选输入改为四个按钮后，玩家直接点击作答，无需再点「提交答案」；答题界面新增实时状态栏。
- **按词书配置奖励**：新增可选的 `books.<词书id>` 配置段。词书级 `completion.rewards` 非空时替代全局完成奖励；词书级 `streak-milestones` 非空时该词书完全使用自己的阶梯配置（未列出的天数不发放阶梯奖励）。不配置的词书行为与旧版一致。
- **界面机制变更**：界面由 Inventory GUI 改为 Dialog 后，依赖旧版 GUI 交互习惯的玩家需适应新界面；服务端无需资源包。
- **Vault 打包方式**：VaultAPI 为 `provided` 作用域，切勿将 VaultAPI 打进 JAR；金币奖励需要服务端安装 Vault 与经济后端。
- **词库位置**：词库文件需放置在 `books.directory` 指定目录（默认服务器根目录下 `vocabulary-books/`），相对路径不再基于插件数据目录。
- **配置重载**：修改配置后需执行 `/vocab admin reload` 或重启服务器；`rewards.yml` 与 `config.yml` 首次启动生成，升级时不会覆盖已有文件。
- **数据库**：表名为 `vt_player`（默认前缀 `vt_`）；切换数据库类型时请自行迁移数据。

<!-- 版本链接占位：仓库地址确认后补充
[1.1.4]: <repository-url>/releases/tag/v1.1.4
[1.1.3]: <repository-url>/releases/tag/v1.1.3
[1.1.2]: <repository-url>/releases/tag/v1.1.2
[1.1.1]: <repository-url>/releases/tag/v1.1.1
[1.1.0]: <repository-url>/releases/tag/v1.1.0
[1.0.0]: <repository-url>/releases/tag/v1.0.0
[Unreleased]: <repository-url>/compare/v1.1.4...HEAD
-->
