# 变更日志

本文件所有重要变更均会记录在此。

格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

> 形如 `<...>` 的内容为待确认信息占位符（当前仅仓库地址无法确认），发布时请按实际情况替换。

## [Unreleased]

<!-- 尚未发布的变更记录在此。当前暂无已确认的待发布条目。 -->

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
[1.0.0]: <repository-url>/releases/tag/1.0.0
[Unreleased]: <repository-url>/compare/1.0.0...HEAD
-->
