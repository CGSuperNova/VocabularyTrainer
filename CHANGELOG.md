# 变更日志

本文件所有重要变更均会记录在此。

格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

> **占位符说明**：当前 git 仓库无提交历史与标签，无法确认真实的历史版本与发布日期。
> 因此版本号与日期保留为 `<version>`、`<date>` 等占位字段，请在发布时替换为实际值。
> 下文 `[<version>] - <date>` 对应当前工作树的实现（`plugin.yml` 中为 `1.0.0`，`pom.xml` 中为 `1.0-SNAPSHOT`）。

## [Unreleased]

<!-- 尚未发布的变更记录在此。当前暂无已确认的待发布条目。 -->

## [<version>] - <date>

> 对应当前初始实现。发布时请将 `<version>` 替换为实际版本号（如 `1.0.0`），`<date>` 替换为 `YYYY-MM-DD`。

### Added

- 基于 Paper 原生 Dialog API 的全部界面：主菜单、词书列表、答题、结果与统计，无 Inventory GUI。
- 四选一答题：每题使用 `singleOption` 输入承载四个中文释义，显示单词、音标与例句（若词库提供）。
- 词库加载：逐行流式解析 JSONL，兼容 KyleBing/english-vocabulary 的 `full` 与 `simple` 两种 schema，异步加载。
- 出题逻辑：干扰项从同词性、释义长度相近的候选池中随机抽取，并做长度截断以避免视觉泄露。
- 打卡与连续天数状态机：触发式跨天判定，支持漏签中断与宽限天数配置。
- 奖励系统：支持 `MONEY`（Vault）、`COMMAND`、`EXP`、`PERMISSION` 四类奖励；完成奖励可按正确率缩放；每日首次完成发放；连续天数 3 / 7 / 14 / 30 阶梯奖励。
- 数据持久化：HikariCP 连接池，SQLite（默认）/ MySQL / MariaDB（可选），`vt_player` 表记录打卡、连续天数与答题统计。
- 命令 `/vocab`（别名 `/vt`、`/vocabulary`）及子命令 `learn`、`status`、`admin book list`、`admin reload`，支持 Tab 补全。
- 权限节点：`vocab.use`、`vocab.status`、`vocab.admin`、`vocab.reward.daily`。
- `config.yml` 与 `rewards.yml` 配置文件，首次启动自动生成。
- Vault 软依赖：缺失金币后端时跳过 `MONEY` 奖励并告警，其余奖励正常工作。
- 会话有效性校验：答题回调中校验会话是否仍活跃，忽略玩家退出或会话替换后的过期回调。

### Changed

- 优化：奖励发放（Vault 存款、命令执行）切回主线程执行，数据库读写在异步线程完成，避免阻塞主线程。
- 优化：`singleOption` 宽度显式限制在合法范围（1–1024），避免客户端显示异常。
- 优化：答案反馈即时显示，提交后即时构建并展示下一题 Dialog。
- 文档：新增 `README.md` 与 `CHANGELOG.md`。

### Deprecated

- `config.yml` 中的 `prefix`、`already-checked-in`、`correct`、`wrong`、`no-active-session` 消息键已定义但当前代码未调用，暂不建议使用。

### Removed

- **破坏性变更**：不提供 `ITEM` 奖励类型。物品奖励请改用 `COMMAND` 类型配置 `give` 命令，以避免插件自行维护物品序列化。
- 不使用 Inventory GUI、资源包或协议库实现界面，全部改为 Paper 原生 Dialog。

### Fixed

- 修复奖励权限授予时调用不存在的 `PermissionAttachment#setRemovalTimestamp` 导致的编译失败，改为无时限权限附件。
- 修复干扰项反复复用的问题：从长度相近的候选池中随机抽取，并加入兜底扩展逻辑。
- 修正 Dialog API 调用以匹配 Paper 1.21.11 实际签名（如使用 `OptionEntry.create(...)`、读取答案使用 `DialogResponseView#getText(...)`）。
- 修正词库目录相对路径解析：相对路径统一基于服务器根目录。

### Security

<!-- 暂无已确认的安全相关变更。 -->

## 升级注意事项

- **奖励配置迁移**：旧配置中若存在 `ITEM` 类型奖励，需改写为 `COMMAND` 类型（例如 `give %player% diamond 1`），否则该奖励项会被忽略。
- **界面机制变更**：界面由 Inventory GUI 改为 Dialog 后，依赖旧版 GUI 交互习惯的玩家需适应新界面；服务端无需资源包。
- **Vault 打包方式**：VaultAPI 为 `provided` 作用域，切勿将 VaultAPI 打进 JAR；金币奖励需要服务端安装 Vault 与经济后端。
- **词库位置**：词库文件需放置在 `books.directory` 指定目录（默认服务器根目录下 `vocabulary-books/`），相对路径不再基于插件数据目录。
- **配置重载**：修改配置后需执行 `/vocab admin reload` 或重启服务器；`rewards.yml` 与 `config.yml` 首次启动生成，升级时不会覆盖已有文件。
- **数据库**：表名为 `<database.table-prefix>player`（默认 `vt_player`）；切换数据库类型时请自行迁移数据。

<!-- 版本链接占位：发布后补充
[<version>]: <repository-url>/releases/tag/<version>
[Unreleased]: <repository-url>/compare/<version>...HEAD
-->
