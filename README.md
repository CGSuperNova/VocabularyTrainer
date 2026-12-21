# VocabularyTrainer

[![GitHub release](https://img.shields.io/github/v/release/CGSuperNova/VocabularyTrainer)](https://github.com/CGSuperNova/VocabularyTrainer/releases)
[![License](https://img.shields.io/github/license/CGSuperNova/VocabularyTrainer)](LICENSE)
[![Paper API](https://img.shields.io/badge/Paper-1.21.11+-blue)](https://papermc.io/)

> 一个基于 Paper 原生 Dialog API 的 Minecraft 内嵌词汇训练插件：打开即学、学完即奖、坚持有累积。

| 项目 | 说明 |
| --- | --- |
| 插件版本 | `1.0.0` |
| 目标平台 | Paper `1.21.11`（`api-version: 1.21.11`，`load: POSTWORLD`） |
| Java | 21 |
| 主类 | `org.buzizi.com.vocabularyTrainer.VocabularyTrainer` |
| 构建 | Maven（`mvn clean package`） |
| 仓库 | https://github.com/CGSuperNova/VocabularyTrainer.git |
| 许可证 | [MIT](LICENSE) |

---

## 目录

- [插件定位](#插件定位)
- [核心功能](#核心功能)
- [兼容与依赖](#兼容与依赖)
- [安装](#安装)
- [配置](#配置)
- [基本使用](#基本使用)
- [常见问题](#常见问题)
- [构建与开发](#构建与开发)
- [贡献](#贡献)
- [许可证](#许可证)

---

## 插件定位

在服务器内提供一个轻量、高可视化的英语词汇学习入口：玩家通过原生 Dialog 界面看英文单词选中文释义，完成后记录当日打卡与连续天数，并通过 Vault 经济等渠道发放奖励。核心指标是「今天是否完成一次学习」，连续打卡的阶梯奖励是长期留存的主引擎。

界面全部使用 Paper 原生 Dialog 构建，不使用箱子 GUI、资源包或协议库；词库采用纯文本记忆（英文单词 → 中文释义），音标与例句为辅助信息，不使用图片联想。

## 核心功能

- **Dialog 驱动的全部界面**：主菜单、词书列表、答题、结果、统计均为原生 Dialog，无 Inventory GUI。
- **四选一答题**：每题以四个独立按钮呈现四个中文释义，直接点击作答；界面实时显示当前进度（第几题/共几题）、已答题数、正确率与上一题对错；干扰项从同词性且释义长度相近的候选池中随机抽取，避免「最长/最短即正确答案」的视觉泄露。
- **打卡与连续天数**：完成一组会话即打卡；跨天判定在打开菜单、开始学习、完成会话时动态计算，不依赖午夜定时任务；支持漏签中断与宽限天数配置。
- **奖励系统**：支持 `MONEY`（Vault）、`COMMAND`、`EXP`、`PERMISSION` 四类奖励；完成奖励可按正确率系数缩放，每日首次完成才发放，连续天数达到 3 / 7 / 14 / 30 时触发阶梯奖励；可按词书分别配置不同的奖励。
- **词库加载**：逐行流式解析 JSONL，兼容 KyleBing/english-vocabulary 的 `full` 与 `simple` 两种 schema；加载在异步线程完成。
- **数据持久化**：HikariCP 连接池 + SQLite（默认）/ MySQL/MariaDB（可选），`vt_player` 表记录打卡、连续天数与答题统计。
- **健壮性处理**：奖励发放切回主线程执行；Vault 缺失时跳过金币奖励并告警；答题回调中校验会话是否仍活跃，且校验回调对应的题号，防止玩家退出或旧界面的过期点击串题。

## 兼容与依赖

| 依赖 | 版本 | 是否必需 | 说明 |
| --- | --- | --- | --- |
| Paper | 1.21.11 | 必需 | 使用 Dialog API；`api-version` 已锁定为 `1.21.11` |
| Java | 21 | 必需 | 与 Paper 1.21.11 要求一致 |
| Vault | 1.7.1 API | 可选（软依赖） | `softdepend: [Vault]`；仅 `MONEY` 奖励需要，且还需已安装的经济后端（如 EssentialsX、CMI） |
| 词库文件 | JSONL | 必需 | 需自行准备，见[安装](#安装) |

> VaultAPI 在构建时为 `provided` 作用域，**不会**打包进 JAR，以避免与服务器上的 Vault 产生类加载冲突。
>
> 客户端需为支持 Dialog 的 Minecraft 版本（与 Paper 1.21.11 匹配）。

## 安装

1. 构建或获取 `VocabularyTrainer.jar`（见[构建与开发](#构建与开发)），放入服务器的 `plugins/` 目录。
2. 首次启动后，插件会在 `plugins/VocabularyTrainer/` 下生成 `config.yml` 与 `rewards.yml`。
3. 准备词库：将 KyleBing/english-vocabulary 的 JSONL 文件（例如 `full_line_jsonl/full/正序/*.jsonl`）复制到 `config.yml` 中 `books.directory` 指定的目录，默认相对服务器根目录的 `vocabulary-books/`。
   - 支持文件名作为词书 id，例如 `四级.jsonl` 的 id 为 `四级`。
   - 也兼容 `simple` schema 的 JSONL。
4. 需要金币奖励时，安装 Vault 及任一经济后端；否则金币奖励会跳过，其余奖励正常工作。
5. 重启服务器，或使用 `vocab.admin` 权限执行 `/vocab admin reload` 重载配置与词库。

> 词库来源项目名称：`KyleBing/english-vocabulary`（仓库地址：`https://github.com/KyleBing/english-vocabulary`）。请自行确认并遵守其许可条款。

## 配置

### `config.yml`

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `language` | `zh_CN` | 语言标识（预留，当前版本未据此切换文案） |
| `books.directory` | `vocabulary-books` | 词库目录；相对路径基于服务器根目录，绝对路径按原样使用 |
| `books.files` | `[jsonl]` | 加载的文件扩展名后缀 |
| `books.default` | `四级` | 未指定词书时使用的默认词书 id |
| `books.questions-per-session` | `10` | 每会话题数；小于 1 时按 1 处理 |
| `checkin.break-on-missed-day` | `true` | 漏签是否中断连续天数 |
| `checkin.grace-days` | `0` | 漏签宽限天数，`0` 为严格模式 |
| `database.type` | `sqlite` | 可选 `sqlite` / `mysql` / `mariadb` |
| `database.sqlite-file` | `vocabulary.db` | SQLite 数据库文件名，位于插件数据目录 |
| `database.table-prefix` | `vt_` | 表名前缀，默认表名为 `vt_player` |
| `database.mysql.*` | 见文件 | MySQL/MariaDB 连接参数 |
| `database.pool-size` | `8` | HikariCP 最大连接数；SQLite 模式下固定为 1 |
| `messages.*` | 见文件 | MiniMessage 格式文案 |

> **关于 `messages.*`**：当前版本实际接入的键为 `player-only`、`no-permission`、`no-books`、`book-not-found`、`study-start`。`prefix`、`already-checked-in`、`correct`、`wrong`、`no-active-session` 已在文件中定义但尚未被代码调用，修改它们暂不会影响游戏内文案。

### `rewards.yml`

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `enabled` | `true` | 是否启用奖励 |
| `completion.accuracy-multiplier` | `true` | `MONEY`/`EXP` 奖励按正确率（0–1）缩放 |
| `completion.rewards` | 见文件 | 完成会话奖励列表 |
| `daily-first-only` | `true` | 每日仅首次完成发放完成奖励，重复会话不重复发放 |
| `streak-milestones` | `3/7/14/30` | 连续天数恰好达到该值时发放的阶梯奖励 |
| `books.<词书id>.completion.rewards` | 无（示例见文件） | 按词书覆盖完成奖励；填写且非空时替代全局完成奖励 |
| `books.<词书id>.streak-milestones` | 无（示例见文件） | 按词书覆盖阶梯奖励；填写且非空时该词书完全使用此处的阶梯配置 |

奖励项格式：

```yaml
- type: MONEY        # MONEY | COMMAND | EXP | PERMISSION
  amount: 100        # MONEY / EXP 使用
  command: 'give %player% diamond 1'   # COMMAND 使用，支持 %player% / %uuid%
  permission: vocab.reward.daily       # PERMISSION 使用
```

> `COMMAND` 奖励由控制台执行，物品奖励请通过 `give` 命令实现。当前实现**不支持** `ITEM` 类型。
> `PERMISSION` 奖励通过临时权限附件授予，服务器重启或插件卸载后失效。

按词书分别配置奖励（键为词书 id，即去掉扩展名的 JSONL 文件名，如 `四级.jsonl` 对应 `四级`）：

```yaml
books:
  四级:
    completion:
      rewards:
        - type: MONEY
          amount: 50
  考研:
    completion:
      rewards:
        - type: MONEY
          amount: 200
    streak-milestones:
      7:
        - type: MONEY
          amount: 300
```

未在 `books` 下列出的词书使用全局奖励；词书级 `completion.rewards` 非空时替代全局完成奖励，词书级 `streak-milestones` 非空时该词书完全使用自己的阶梯配置（未列出的天数不发放阶梯奖励）。

## 基本使用

### 命令与权限

| 命令 | 权限 | 说明 |
| --- | --- | --- |
| `/vocab`（别名 `/vt`、`/vocabulary`） | `vocab.use`（默认允许） | 打开主菜单 Dialog |
| `/vocab learn [book]` | `vocab.use` | 直接开始学习；省略 `book` 时使用当前选择的词书或 `books.default` |
| `/vocab status` | `vocab.status`（默认允许） | 查看统计 Dialog |
| `/vocab admin book list` | `vocab.admin`（默认 OP） | 在聊天栏列出已加载词书及词条数 |
| `/vocab admin reload` | `vocab.admin` | 重载配置、奖励配置与词库 |

命令支持 Tab 补全（子命令、词书 id）。控制台执行 `/vocab` 会收到「只能由玩家执行」提示。

### 学习流程

1. 输入 `/vocab` 打开主菜单，可看到今日打卡状态、当前连续天数与当前词书。
2. （可选）点击「选择词书」切换词书；点击「查看统计」查看累计数据。
3. 点击「开始学习」（或使用 `/vocab learn [book]`）进入答题。
4. 每题显示英文单词、音标（若有）与例句（若有），下方以四个独立按钮呈现中文释义，点击其中一个即作答。
5. 答题 Dialog 顶部实时显示当前进度（第几题/共几题）、已答题数、正确率与上一题的对错；提交后即时反馈对错。完成全部题目后进入结果 Dialog，显示正确率、打卡状态、连续天数与奖励摘要。
6. 当日已打卡时，主菜单的「开始学习」按钮变为「今日已完成（连续 X 天）」，点击后仅显示提示，不再进入学习。

## 常见问题

**Q：启动后没有可用词书 / 提示词库为空？**
A：确认 JSONL 文件已放入 `books.directory` 指定目录（默认服务器根目录下 `vocabulary-books/`），扩展名为 `.jsonl`，且文件不是空的。启动日志会逐本打印加载结果。

**Q：金币奖励没有发放？**
A：检查是否安装了 Vault 与经济后端；`MONEY` 奖励需要二者齐备。缺少时日志会告警，并在聊天栏提示金币奖励已跳过。

**Q：为什么提交答案后没有反应？**
A：答题回调会校验会话是否仍有效。若玩家退出、重连或会话已被替换，过期回调会被忽略。请重新执行 `/vocab learn` 开始新会话。

**Q：连续天数为什么归零了？**
A：默认 `break-on-missed-day: true` 且 `grace-days: 0`，漏签一天即中断。如需宽限，请调整 `checkin` 配置。

**Q：自定义的消息文案没生效？**
A：参见[关于 `messages.*`](#配置)——部分消息键当前尚未被代码调用。

**Q：能否直接打包 VaultAPI 省去服务器安装？**
A：不能。VaultAPI 为 `provided`，打包会导致类加载冲突。

## 构建与开发

```bash
mvn clean package
```

产物为 `target/VocabularyTrainer-1.0.0.jar`（已 shade 所需依赖，Gson 与 HikariCP 已重定位）。源码仓库：https://github.com/CGSuperNova/VocabularyTrainer.git

代码结构：

```
org.buzizi.com.vocabularyTrainer
├── vocab/     词库模型、JSONL 解析、出题
├── study/     会话与会话管理
├── checkin/   打卡与连续天数状态机
├── reward/    奖励配置、Vault 封装、发放
├── ui/        Dialog 构建与流程编排
├── storage/   数据库与玩家数据仓储
├── command/   命令与 Tab 补全
├── listener/  玩家加入监听
└── util/      消息辅助
```

## 贡献

欢迎通过 Issue 或 Pull Request 反馈问题与改进建议。提交前请确保 `mvn clean package` 通过。

- 仓库地址：https://github.com/CGSuperNova/VocabularyTrainer
- 问题反馈：https://github.com/CGSuperNova/VocabularyTrainer/issues
- 提交 Pull Request：https://github.com/CGSuperNova/VocabularyTrainer/pulls

## 许可证

本项目采用 [MIT License](LICENSE)。
