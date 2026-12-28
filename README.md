# VocabularyTrainer

<p align="center"><img src="assets/icon.png" width="96" alt="VocabularyTrainer icon" /></p>

[![GitHub release](https://img.shields.io/github/v/release/CGSuperNova/VocabularyTrainer)](https://github.com/CGSuperNova/VocabularyTrainer/releases)
[![License](https://img.shields.io/github/license/CGSuperNova/VocabularyTrainer)](LICENSE)
[![Paper API](https://img.shields.io/badge/Paper-1.21.7+-blue)](https://papermc.io/)

> 一个基于 Paper 原生 Dialog API 的 Minecraft 内嵌词汇训练插件：打开即学、学完即奖、坚持有累积。
> A Minecraft in-game vocabulary trainer built on Paper's native Dialog API: learn on open, earn on finish, build a streak.

**语言 / Language:** [中文](#中文文档) | [English](#english-documentation)

---

# 中文文档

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

## 插件定位

在服务器内提供一个轻量、高可视化的英语词汇学习入口：玩家通过原生 Dialog 界面看英文单词选中文释义，完成后记录当日打卡与连续天数，并通过 Vault 经济等渠道发放奖励。核心指标是「今天是否完成一次学习」，连续打卡的阶梯奖励是长期留存的主引擎。

界面全部使用 Paper 原生 Dialog 构建，不使用箱子 GUI、资源包或协议库；词库采用纯文本记忆（英文单词 → 中文释义），音标与例句为辅助信息，不使用图片联想。

## 核心功能

- **Dialog 驱动的全部界面**：主菜单、词书列表、答题、结果、统计均为原生 Dialog，无 Inventory GUI。
- **四选一答题**：每题以四个独立按钮呈现四个中文释义，直接点击作答；界面实时显示当前进度（第几题/共几题）、已答题数、正确率与上一题对错；干扰项从同词性且释义长度相近的候选池中随机抽取，避免「最长/最短即正确答案」的视觉泄露。
- **打卡与连续天数**：完成一组会话即打卡；开始学习前可自由选择本次打卡词数（5–200，步长 5，默认值取 `books.questions-per-session` 并自动取整），选择会按玩家持久化；跨天判定在打开菜单、开始学习、完成会话时动态计算，不依赖午夜定时任务；支持漏签中断与宽限天数配置。
- **奖励系统**：支持 `MONEY`（Vault）、`COMMAND`、`EXP`、`PERMISSION` 四类奖励；完成奖励可按正确率系数缩放、并可按下述词数比例缩放（基准词数可配置，`COMMAND` 支持 `%count%` 占位符替换为本次实际打卡词数），每日首次完成才发放，连续天数达到 3 / 7 / 14 / 30 时触发阶梯奖励；可按词书分别配置不同的奖励。
- **词库加载**：逐行流式解析 JSONL，兼容 KyleBing/english-vocabulary 的 `full` 与 `simple` 两种 schema；加载在异步线程完成。
- **当日单词不重复**：同一玩家在同一本词书、同一天内，已出现过的单词不会在之后的会话中再次出现；跨天自动重置，过期记录定期清理。
- **数据持久化**：HikariCP 连接池 + SQLite（默认）/ MySQL/MariaDB（可选，均使用内置的 MariaDB Connector/J 驱动），`vt_player` 表记录打卡、连续天数、答题统计与玩家选择的打卡词数（`word_count` 列，旧数据库启动时自动补列），`vt_seen_word` 表记录当日已见单词。SQLite 原生库仅打包主流平台（Linux x86_64/aarch64、Linux-Musl x86_64、Windows x86_64、Mac aarch64），以减小体积；如需其他架构可在 `pom.xml` 的 shade 过滤规则中取消排除。
- **多语言**：全部界面、命令与提示文本抽取到 `language/` 目录下的 `zh_CN.yml`（默认中文）与 `en_US.yml`（英文）；可通过 `config.yml` 的 `language` 或 `/vocab admin language` 切换；可选根据服务器 IP 所在地区提醒管理员切换合适语言。
- **更新检测**：启动时异步检查 GitHub Releases 是否有新版本，失败时回退到 Modrinth；发现新版本时提醒控制台与在线管理员；可通过 `check-update` 开关。
- **热加载兼容**：关闭时完整释放任务、监听器、数据库连接、会话与 bStats 指标，支持 PlugMan 等工具热重载。
- **bStats 统计**：匿名上报插件使用情况（插件 ID `36219`），附带当前语言与词书数量图表。
- **健壮性处理**：奖励发放切回主线程执行；Vault 缺失时跳过金币奖励并告警；答题回调中校验会话是否仍活跃，且校验回调对应的题号，防止玩家退出或旧界面的过期点击串题。

## 兼容与依赖

| 依赖 | 版本 | 是否必需 | 说明 |
| --- | --- | --- | --- |
| Paper | 1.21.7+ | 必需 | 使用 Dialog API（Paper 自 1.21.7 提供开发者 API）；`api-version: '1.21.7'`，已在 1.21.7–1.21.11 及 26.1.2 / 26.2 / 26.3 上验证兼容 |
| Folia | 1.21.7+ | 可选 | 已声明 `folia-supported: true`，调度器统一走 Paper/Folia 通用的 Async/GlobalRegion 调度器 |
| Java | 21 | 必需 | 与 Paper 1.21.7+ 要求一致（26.x 需 Java 25，插件 21 字节码向下兼容） |
| Vault | 1.7.1 API | 可选（软依赖） | `softdepend: [Vault]`；仅 `MONEY` 奖励需要，且还需已安装的经济后端（如 EssentialsX、CMI） |
| 词库文件 | JSONL | 必需 | 需自行准备，见[安装](#安装) |

> VaultAPI 在构建时为 `provided` 作用域，**不会**打包进 JAR，以避免与服务器上的 Vault 产生类加载冲突。
>
> 客户端需为支持 Dialog 的 Minecraft 版本（1.21.6+，与 Paper 1.21.7+ 匹配）。
>
> **服务端兼容性**：本插件依赖 Paper 原生 Dialog API，仅支持 **Paper 及其兼容分支（如 Folia、Purpur）**。在 Spigot、Bukkit、Sponge 上缺少 Dialog API，插件会检测到环境不兼容并输出明确提示后自动禁用，不会崩溃；这些服务端无法运行本插件。

## 安装

1. 构建或获取 `VocabularyTrainer.jar`（见[构建与开发](#构建与开发)），放入服务器的 `plugins/` 目录。
2. 首次启动后，插件会在 `plugins/VocabularyTrainer/` 下生成 `config.yml`、`rewards.yml` 以及 `language/zh_CN.yml`、`language/en_US.yml`。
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
| `language` | `zh_CN` | 界面与消息语言：`zh_CN`（中文，默认）/ `en_US`（英文），也可用 `/vocab admin language` 切换 |
| `check-update` | `true` | 是否自动检测 GitHub / Modrinth 新版本并提醒管理员 |
| `auto-detect-language` | `true` | 是否根据服务器出口 IP 所在地区建议管理员切换语言（仅提醒，不自动更改） |
| `books.directory` | `vocabulary-books` | 词库目录；相对路径基于服务器根目录，绝对路径按原样使用 |
| `books.files` | `[jsonl]` | 加载的文件扩展名后缀 |
| `books.default` | `四级` | 未指定词书时使用的默认词书 id |
| `books.questions-per-session` | `10` | 玩家尚未选择过打卡词数时的默认值；实际可选范围为 5–200、步长 5，该值会被取整到范围内 |
| `checkin.break-on-missed-day` | `true` | 漏签是否中断连续天数 |
| `checkin.grace-days` | `0` | 漏签宽限天数，`0` 为严格模式 |
| `database.type` | `sqlite` | 可选 `sqlite` / `mysql` / `mariadb` |
| `database.sqlite-file` | `vocabulary.db` | SQLite 数据库文件名，位于插件数据目录 |
| `database.table-prefix` | `vt_` | 表名前缀，默认表名为 `vt_player` 与 `vt_seen_word` |
| `database.mysql.*` | 见文件 | MySQL/MariaDB 连接参数 |
| `database.pool-size` | `8` | HikariCP 最大连接数；SQLite 模式下固定为 1 |

### `language/` 目录

插件全部界面、命令与提示文本均在此目录的语言文件中，采用 MiniMessage 格式，占位符形如 `{book}`、`{count}`：

| 文件 | 说明 |
| --- | --- |
| `language/zh_CN.yml` | 简体中文（默认） |
| `language/en_US.yml` | 英文 |

首次启动自动生成且不会覆盖已有文件，可直接编辑自定义文案。修改后执行 `/vocab admin reload` 生效；也可用 `/vocab admin language <zh_CN|en_US>` 切换语言（会写回 `config.yml`）。若 `auto-detect-language: true`，插件会根据服务器出口 IP 所在地区向管理员建议合适的语言，但不会自动更改。

### `rewards.yml`

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `enabled` | `true` | 是否启用奖励 |
| `completion.accuracy-multiplier` | `true` | `MONEY`/`EXP` 奖励按正确率（0–1）缩放 |
| `completion.count-scaling` | `true` | 完成奖励的 `MONEY`/`EXP` 按本次实际打卡词数比例缩放（实际词数 ÷ `base-count`）；阶梯奖励不受词数影响 |
| `completion.base-count` | `10` | 词数基准：`completion.rewards` 中的金额按该词数设定；实际发放 = 金额 × 实际词数 ÷ 基准 |
| `completion.rewards` | 见文件 | 完成会话奖励列表 |
| `daily-first-only` | `true` | 每日仅首次完成发放完成奖励，重复会话不重复发放 |
| `streak-milestones` | `3/7/14/30` | 连续天数恰好达到该值时发放的阶梯奖励 |
| `books.<词书id>.completion.rewards` | 无（示例见文件） | 按词书覆盖完成奖励；填写且非空时替代全局完成奖励 |
| `books.<词书id>.streak-milestones` | 无（示例见文件） | 按词书覆盖阶梯奖励；填写且非空时该词书完全使用此处的阶梯配置 |

奖励项格式：

```yaml
- type: MONEY        # MONEY | COMMAND | EXP | PERMISSION
  amount: 100        # MONEY / EXP 使用（按基准词数设定）
  command: 'give %player% diamond 1'   # COMMAND 使用，支持 %player% / %uuid% / %count%
  permission: vocab.reward.daily       # PERMISSION 使用
```

> `COMMAND` 奖励由控制台执行，物品奖励请通过 `give` 命令实现。当前实现**不支持** `ITEM` 类型。
> `%count%` 会替换为本次实际完成的词数（例如选 200 词但词书只剩 150 词时为 150）。
> `PERMISSION` 奖励通过临时权限附件授予，服务器重启或插件卸载后失效。
> 奖励会叠加缩放：完成奖励实际数值 = 配置金额 × 正确率系数（若启用）× 实际词数 ÷ `base-count`（若启用）；阶梯奖励仍只按正确率缩放。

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
| `/vocab learn [book] [words]` | `vocab.use` | 开始学习；省略 `book` 时使用当前选择的词书或 `books.default`；省略 `words` 时弹出打卡词数选择框，指定 `words` 时直接按该词数开始（5–200，步长 5） |
| `/vocab status` | `vocab.status`（默认允许） | 查看统计 Dialog |
| `/vocab admin book list` | `vocab.admin`（默认 OP） | 在聊天栏列出已加载词书及词条数 |
| `/vocab admin reload` | `vocab.admin` | 重载配置、语言文件、奖励配置与词库 |
| `/vocab admin language <zh_CN\|en_US>` | `vocab.admin` | 切换界面语言并写回 `config.yml` |

命令支持 Tab 补全（子命令、词书 id、语言代码）。控制台执行 `/vocab` 会收到「只能由玩家执行」提示。

### 学习流程

1. 输入 `/vocab` 打开主菜单，可看到今日打卡状态、当前连续天数与当前词书。
2. （可选）点击「选择词书」切换词书；点击「查看统计」查看累计数据。
3. 点击「开始学习」（或使用 `/vocab learn [book]`）后进入打卡词数选择界面：下拉列表提供 5–200（步长 5）的词数选项，确认后按所选词数开始答题；也可用 `/vocab learn [book] [words]` 直接指定词数。
4. 每题显示英文单词、音标（若有）与例句（若有），下方以四个独立按钮呈现中文释义，点击其中一个即作答。
5. 答题 Dialog 顶部实时显示当前进度（第几题/共几题）、已答题数、正确率与上一题的对错；提交后即时反馈对错。完成全部题目后进入结果 Dialog，显示正确率、打卡状态、连续天数与奖励摘要（奖励金额已按实际词数缩放）。
6. 同一本词书当日已出现过的单词不会在之后的会话中出现；若该词书当日已无新词，会提示换一本或次日再来。
7. 当日已打卡时，主菜单的「开始学习」按钮变为「今日已完成（连续 X 天）」，点击后仅显示提示，不再进入学习。

## 常见问题

**Q：启动后没有可用词书 / 提示词库为空？**
A：确认 JSONL 文件已放入 `books.directory` 指定目录（默认服务器根目录下 `vocabulary-books/`），扩展名为 `.jsonl`，且文件不是空的。启动日志会逐本打印加载结果。

**Q：金币奖励没有发放？**
A：检查是否安装了 Vault 与经济后端；`MONEY` 奖励需要二者齐备。缺少时日志会告警，并在聊天栏提示金币奖励已跳过。

**Q：为什么提交答案后没有反应？**
A：答题回调会校验会话是否仍有效。若玩家退出、重连或会话已被替换，过期回调会被忽略。请重新执行 `/vocab learn` 开始新会话。

**Q：连续天数为什么归零了？**
A：默认 `break-on-missed-day: true` 且 `grace-days: 0`，漏签一天即中断。如需宽限，请调整 `checkin` 配置。

**Q：自定义的消息文案怎么改？**
A：编辑 `plugins/VocabularyTrainer/language/` 下对应的语言文件（MiniMessage 格式），然后执行 `/vocab admin reload`。详见[language/ 目录](#language-目录)。

**Q：为什么会提示「发现新版本」或建议切换语言？**
A：启动时插件会异步检查 GitHub Releases（失败时回退 Modrinth）并提醒有 `vocab.admin` 权限的管理员；同时可按服务器 IP 所在地区建议语言。两者均只提醒、不自动更改，可在 `config.yml` 中通过 `check-update` 与 `auto-detect-language` 关闭。

**Q：奖励为什么会随词数变化？可以关闭吗？**
A：`rewards.yml` 中 `completion.count-scaling` 默认开启，完成奖励的 `MONEY`/`EXP` 按「实际词数 ÷ `completion.base-count`」缩放（再叠加正确率系数）；可在 `rewards.yml` 中设为 `false` 关闭，或调整 `base-count` 控制基准。`COMMAND` 奖励可用 `%count%` 取实际词数。

**Q：能否直接打包 VaultAPI 省去服务器安装？**
A：不能。VaultAPI 为 `provided`，打包会导致类加载冲突。

## 构建与开发

```bash
mvn clean package
```

产物为 `target/VocabularyTrainer.jar`（约 4.4 MB；已 shade 所需依赖，Gson、HikariCP 与 bStats 均已重定位；SQLite 原生库仅保留主流平台，MySQL/MariaDB 使用 MariaDB Connector/J）。仓库已配置 GitHub Actions（`.github/workflows/build-and-release.yml`）：每次推送到分支会自动以 JDK 21 + Maven 打包并发布对应版本的 Release。源码仓库：https://github.com/CGSuperNova/VocabularyTrainer.git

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
└── util/      消息辅助、语言管理、更新检测、地区语言建议
```

## 贡献

欢迎通过 Issue 或 Pull Request 反馈问题与改进建议。提交前请确保 `mvn clean package` 通过。

- 仓库地址：https://github.com/CGSuperNova/VocabularyTrainer
- 问题反馈：https://github.com/CGSuperNova/VocabularyTrainer/issues
- 提交 Pull Request：https://github.com/CGSuperNova/VocabularyTrainer/pulls

## 许可证

本项目采用 [MIT License](LICENSE)。

---

# English Documentation

## Table of Contents

- [Positioning](#positioning)
- [Key Features](#key-features)
- [Compatibility & Dependencies](#compatibility--dependencies)
- [Installation](#installation)
- [Configuration](#configuration)
- [Basic Usage](#basic-usage)
- [FAQ](#faq)
- [Build & Development](#build--development)
- [Contributing](#contributing)
- [License](#license)

## Positioning

A lightweight, highly visual in-game entry point for learning English vocabulary: players see an English word in a native Dialog and pick its Chinese meaning. Finishing a session records the daily check-in and streak, then grants rewards through Vault economy and other channels. The core metric is "did you complete one session today", and milestone rewards for consecutive check-ins drive long-term retention.

Every screen is built with Paper's native Dialog API — no inventory GUI, resource pack, or protocol library. Memorization is text-based (English word → Chinese meaning), with phonetics and example sentences as supporting information; no picture association is used.

## Key Features

- **Dialog-driven screens**: the main menu, word book list, quiz, results, and stats are all native Dialogs — no Inventory GUI.
- **Four-choice quiz**: each question shows four Chinese meanings as four separate buttons; click one to answer. The Dialog shows live progress (current/total), answered count, accuracy, and whether the previous answer was correct. Distractors are drawn at random from candidates with the same part of speech and similar meaning length, avoiding the "longest/shortest is correct" visual leak.
- **Check-in & streak**: completing a session counts as a check-in; before starting, players freely choose the session's word count (5–200 in steps of 5; defaults to `books.questions-per-session`, rounded to the grid) and the choice is persisted per player; day rollover is resolved dynamically when opening the menu, starting a session, or finishing a session — no midnight scheduler. Missed days can break the streak, with configurable grace days.
- **Rewards**: four types — `MONEY` (Vault), `COMMAND`, `EXP`, `PERMISSION`. Completion rewards may scale with accuracy and with the session's actual word count (configurable base count; `COMMAND` supports the `%count%` placeholder for the actual word count), and are granted only on the first completion of the day; milestone rewards trigger when the streak reaches exactly 3 / 7 / 14 / 30. Rewards can be configured separately per word book.
- **Word book loading**: streaming JSONL line parsing, compatible with both the `full` and `simple` schemas of KyleBing/english-vocabulary; loading runs on an async thread.
- **No same-day repeats**: within a word book, words a player has already seen today will not appear again in later sessions; the pool resets daily and old records are periodically purged.
- **Persistence**: HikariCP connection pool with SQLite (default) / MySQL / MariaDB (optional — both use the bundled MariaDB Connector/J driver); the `vt_player` table stores check-ins, streaks, answer statistics, and each player's chosen word count (`word_count` column, added automatically to existing databases on startup), and `vt_seen_word` records words seen today. Only mainstream SQLite native libraries are shaded (Linux x86_64/aarch64, Linux-Musl x86_64, Windows x86_64, Mac aarch64) to keep the JAR small; re-enable other architectures in the `pom.xml` shade filter if needed.
- **Multi-language**: all screen, command, and prompt text lives in `language/zh_CN.yml` (default Chinese) and `language/en_US.yml`; switch via `config.yml` `language` or `/vocab admin language`, with an optional region-based suggestion to admins based on the server IP.
- **Update checker**: asynchronously checks GitHub Releases on startup, falling back to Modrinth if GitHub is unreachable; notifies the console and online admins when a newer version is found; toggle with `check-update`.
- **Hot-reload friendly**: releases tasks, listeners, database connections, sessions, and bStats metrics on disable so PlugMan and similar tools can reload it cleanly.
- **bStats metrics**: anonymous usage reporting (plugin ID `36219`) with custom charts for language and loaded word book count.
- **Robustness**: reward granting is scheduled back on the main thread; when Vault is missing, money rewards are skipped with a warning; answer callbacks verify the session is still active and validate the question index, so a stale click from a closed screen cannot answer the wrong question.

## Compatibility & Dependencies

| Dependency | Version | Required | Notes |
| --- | --- | --- | --- |
| Paper | 1.21.7+ | Yes | Uses the Dialog API (Paper's developer API since 1.21.7); `api-version: '1.21.7'`, verified compatible across 1.21.7–1.21.11 and 26.1.2 / 26.2 / 26.3 |
| Folia | 1.21.7+ | Optional | Declares `folia-supported: true`; scheduling uses the Paper/Folia-common Async and GlobalRegion schedulers |
| Java | 21 | Yes | Matches the Paper 1.21.7+ requirement (26.x needs Java 25; Java 21 bytecode runs on it) |
| Vault | 1.7.1 API | Optional (soft dependency) | `softdepend: [Vault]`; needed only for `MONEY` rewards, and requires an economy backend (e.g. EssentialsX, CMI) |
| Word book files | JSONL | Yes | Prepare them yourself; see [Installation](#installation) |

> VaultAPI uses `provided` scope at build time and is **not** shaded into the JAR, avoiding classloader conflicts with the server's Vault.
>
> Clients must run a Minecraft version that supports Dialogs (1.21.6+, matching Paper 1.21.7+).
>
> **Server compatibility**: this plugin relies on Paper's native Dialog API and only runs on **Paper and compatible forks (e.g. Folia, Purpur)**. On Spigot, Bukkit or Sponge the Dialog API is absent, so the plugin detects the incompatible environment, prints a clear message, and disables itself cleanly instead of crashing; these servers cannot run the plugin.

## Installation

1. Build or obtain `VocabularyTrainer.jar` (see [Build & Development](#build--development)) and place it in the server's `plugins/` directory.
2. On first start, the plugin generates `config.yml`, `rewards.yml`, and `language/zh_CN.yml` + `language/en_US.yml` under `plugins/VocabularyTrainer/`.
3. Prepare word books: copy JSONL files from KyleBing/english-vocabulary (e.g. `full_line_jsonl/full/正序/*.jsonl`) into the directory set by `books.directory` in `config.yml` — by default `vocabulary-books/` relative to the server root.
   - The file name is used as the book id; e.g. `四级.jsonl` has id `四级`.
   - JSONL files using the `simple` schema are also supported.
4. For money rewards, install Vault and any economy backend; otherwise money rewards are skipped while other rewards work normally.
5. Restart the server, or run `/vocab admin reload` with the `vocab.admin` permission to reload config and word books.

> Source project for word books: `KyleBing/english-vocabulary` (repository: `https://github.com/KyleBing/english-vocabulary`). Check and comply with its license terms yourself.

## Configuration

### `config.yml`

| Key | Default | Description |
| --- | --- | --- |
| `language` | `zh_CN` | UI/message language: `zh_CN` (Chinese, default) / `en_US` (English); also switchable via `/vocab admin language` |
| `check-update` | `true` | Automatically check GitHub / Modrinth for new releases and notify admins |
| `auto-detect-language` | `true` | Suggest an appropriate language to admins based on the server IP region (advisory only) |
| `books.directory` | `vocabulary-books` | Word book directory; relative paths resolve against the server root, absolute paths are used as-is |
| `books.files` | `[jsonl]` | File extension suffixes to load |
| `books.default` | `四级` | Default book id when no book is specified |
| `books.questions-per-session` | `10` | Default used until a player picks a word count; selectable counts are 5–200 in steps of 5, and this value is rounded into that range |
| `checkin.break-on-missed-day` | `true` | Whether a missed day breaks the streak |
| `checkin.grace-days` | `0` | Grace days before a missed day breaks the streak; `0` is strict |
| `database.type` | `sqlite` | One of `sqlite` / `mysql` / `mariadb` |
| `database.sqlite-file` | `vocabulary.db` | SQLite database file name, inside the plugin data folder |
| `database.table-prefix` | `vt_` | Table name prefix; default tables are `vt_player` and `vt_seen_word` |
| `database.mysql.*` | see file | MySQL/MariaDB connection parameters |
| `database.pool-size` | `8` | HikariCP maximum pool size; fixed to 1 in SQLite mode |

### `language/` directory

All screen, command, and prompt text lives in the language files here, using MiniMessage format with `{placeholder}` style placeholders:

| File | Description |
| --- | --- |
| `language/zh_CN.yml` | Simplified Chinese (default) |
| `language/en_US.yml` | English |

Generated on first start without overwriting existing files, so you may edit them freely. Run `/vocab admin reload` to apply changes, or `/vocab admin language <zh_CN|en_US>` to switch languages (persisted to `config.yml`). When `auto-detect-language: true`, the plugin suggests a suitable language to admins based on the server's egress IP region without changing it automatically.

### `rewards.yml`

| Key | Default | Description |
| --- | --- | --- |
| `enabled` | `true` | Whether rewards are enabled |
| `completion.accuracy-multiplier` | `true` | Scale `MONEY`/`EXP` rewards by accuracy (0–1) |
| `completion.count-scaling` | `true` | Scale `MONEY`/`EXP` completion rewards by the actual word count ratio (actual ÷ `base-count`); milestone rewards are not count-scaled |
| `completion.base-count` | `10` | Base word count: amounts in `completion.rewards` apply at this count; actual = amount × actual words ÷ base |
| `completion.rewards` | see file | Completion reward list |
| `daily-first-only` | `true` | Grant completion rewards only on the first completion of the day; repeat sessions give nothing |
| `streak-milestones` | `3/7/14/30` | Milestone rewards granted when the streak reaches exactly that value |
| `books.<book-id>.completion.rewards` | none (see file for examples) | Per-book completion rewards; when present and non-empty, replace the global completion rewards |
| `books.<book-id>.streak-milestones` | none (see file for examples) | Per-book milestone rewards; when present and non-empty, that book uses only these milestones |

Reward entry format:

```yaml
- type: MONEY        # MONEY | COMMAND | EXP | PERMISSION
  amount: 100        # used by MONEY / EXP (defined for the base word count)
  command: 'give %player% diamond 1'   # used by COMMAND; supports %player% / %uuid% / %count%
  permission: vocab.reward.daily       # used by PERMISSION
```

> `COMMAND` rewards are run by the console; for item rewards use a `give` command. The `ITEM` type is **not** supported.
> `%count%` is replaced with the actual number of words completed (e.g. 150 when 200 were requested but only 150 remained in the book).
> `PERMISSION` rewards are granted through a temporary permission attachment and are lost on server restart or plugin unload.
> Scaling stacks: completion value = configured amount × accuracy (if enabled) × actual words ÷ `base-count` (if enabled); milestone rewards still scale only with accuracy.

Per-book rewards (the key is the book id, i.e. the JSONL file name without its extension, e.g. `四级.jsonl` → `四级`):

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

Books not listed under `books` use the global rewards. A non-empty book-level `completion.rewards` replaces the global completion rewards; a non-empty book-level `streak-milestones` means that book uses only its own milestones (unlisted streaks grant nothing).

## Basic Usage

### Commands & Permissions

| Command | Permission | Description |
| --- | --- | --- |
| `/vocab` (aliases `/vt`, `/vocabulary`) | `vocab.use` (default allow) | Open the main menu Dialog |
| `/vocab learn [book] [words]` | `vocab.use` | Start learning; without `book` uses the selected book or `books.default`; without `words` opens the word count selector, with `words` starts directly at that count (5–200, step 5) |
| `/vocab status` | `vocab.status` (default allow) | Open the stats Dialog |
| `/vocab admin book list` | `vocab.admin` (default OP) | List loaded books and entry counts in chat |
| `/vocab admin reload` | `vocab.admin` | Reload config, language files, reward config, and word books |
| `/vocab admin language <zh_CN\|en_US>` | `vocab.admin` | Switch UI language and persist it to `config.yml` |

Commands support Tab completion (subcommands, book ids, language codes). Running `/vocab` from the console returns a "player only" message.

### Learning Flow

1. Run `/vocab` to open the main menu, showing today's check-in status, current streak, and current book.
2. (Optional) Click "Select Book" to switch books; click "View Stats" for cumulative data.
3. Click "Start Learning" (or run `/vocab learn [book]`): a word count selector opens with a drop-down from 5 to 200 in steps of 5; confirm to begin with that count. `/vocab learn [book] [words]` starts directly with the given count.
4. Each question shows the English word, phonetics (if available), and an example sentence (if available), with four Chinese meanings as four separate buttons; click one to answer.
5. The top of the quiz Dialog shows live progress (current/total), answered count, accuracy, and whether the previous answer was correct; feedback is shown immediately. After the final question, the results Dialog shows accuracy, check-in status, streak, and a reward summary (amounts already reflect word-count scaling).
6. Words already seen today in the same book will not appear again in later sessions; when no new words remain, you are prompted to choose another book or come back tomorrow.
7. Once checked in for the day, the main menu button becomes "Already completed today (streak X)"; clicking it only shows a notice and does not start a session.

## FAQ

**Q: No books available after startup / "word books are empty"?**
A: Make sure JSONL files are in the directory set by `books.directory` (by default `vocabulary-books/` under the server root), use the `.jsonl` extension, and are non-empty. Startup logs print the load result for each book.

**Q: Money rewards were not granted?**
A: Check that Vault and an economy backend are installed; `MONEY` rewards need both. When either is missing, the log warns and chat reports that money rewards were skipped.

**Q: Why does nothing happen after I answer?**
A: Answer callbacks verify the session is still valid. If the player left, rejoined, or the session was replaced, stale callbacks are ignored. Run `/vocab learn` again to start a new session.

**Q: Why did my streak reset to zero?**
A: By default `break-on-missed-day: true` and `grace-days: 0`, so one missed day breaks the streak. Adjust the `checkin` config if you want grace days.

**Q: How do I customise messages?**
A: Edit the language files in `plugins/VocabularyTrainer/language/` (MiniMessage format) and run `/vocab admin reload`. See [language/ directory](#language-directory).

**Q: Why do I see a "new version available" notice or a language suggestion?**
A: On startup the plugin asynchronously checks GitHub Releases (falling back to Modrinth) and notifies admins with `vocab.admin`, and may suggest a language based on the server IP region. Both are advisory only and can be disabled with `check-update` and `auto-detect-language` in `config.yml`.

**Q: Why do rewards change with the word count? Can I disable that?**
A: `completion.count-scaling` is enabled by default in `rewards.yml`: `MONEY`/`EXP` completion rewards scale by "actual words ÷ `completion.base-count`" (stacked with the accuracy multiplier). Set it to `false` to disable, or tune `base-count`. `COMMAND` rewards can use `%count%` for the actual word count.

**Q: Can I shade VaultAPI to avoid installing it on the server?**
A: No. VaultAPI is `provided`; shading it causes classloader conflicts.

## Build & Development

```bash
mvn clean package
```

The artifact is `target/VocabularyTrainer.jar` (~4.4 MB; required dependencies are shaded; Gson, HikariCP, and bStats are relocated; only mainstream SQLite native libraries are included, and MySQL/MariaDB uses MariaDB Connector/J). A GitHub Actions workflow (`.github/workflows/build-and-release.yml`) builds with JDK 21 + Maven and publishes a Release on every branch push. Source repository: https://github.com/CGSuperNova/VocabularyTrainer.git

Code structure:

```
org.buzizi.com.vocabularyTrainer
├── vocab/     word book model, JSONL parsing, question generation
├── study/     sessions and session management
├── checkin/   check-in and streak state machine
├── reward/    reward config, Vault wrapper, granting
├── ui/        Dialog construction and flow orchestration
├── storage/   database and player data repository
├── command/   commands and Tab completion
├── listener/  player join listener
└── util/      message helpers, language manager, update checker, region suggestion
```

## Contributing

Bug reports and improvement suggestions are welcome via Issues or Pull Requests. Make sure `mvn clean package` passes before submitting.

- Repository: https://github.com/CGSuperNova/VocabularyTrainer
- Issues: https://github.com/CGSuperNova/VocabularyTrainer/issues
- Pull requests: https://github.com/CGSuperNova/VocabularyTrainer/pulls

## License

This project is licensed under the [MIT License](LICENSE).
