# Voyager1 文档索引

本文档是仓库文档的唯一入口，说明**每类信息的权威来源**、文档之间的引用关系，以及版本对应关系。

## 一、权威来源（Single Source of Truth）

| 主题 | 唯一权威 | 其他文档的处理方式 |
|---|---|---|
| 项目定位 / 卖点 / 安装 | [README.md](../README.md)（英文镜像 [README-en.md](../README-en.md)） | 架构与开发文档只放链接 |
| 架构 / 模块 / 端口 / 技术栈 | [ARCHITECTURE.md](ARCHITECTURE.md) | README 只放架构图 + 链接 |
| MCP 工具与 Agent API | [mcp-tools.md](mcp-tools.md) | ARCHITECTURE 一行概括 |
| 开发命令 / 环境变量 / 测试约定 | [DEVELOPMENT.md](DEVELOPMENT.md) | `AGENTS.md` 引用，不复制 |
| 行为需求（规格） | `openspec/specs/`（内部，不随仓库发布） | 其他文档不重复需求描述 |
| 版本历史 | [CHANGELOG.md](../CHANGELOG.md) | README 不写历史 |
| 版本对应 / 文档索引 | 本文档 | — |

> 原则：**同一事实只写一遍**，其他地方引用。文档之间出现冲突时，以本表的权威来源为准。

## 二、版本对应关系

| 版本 | tag | 日期 | commit | 主题 |
|---|---|---|---|---|
| 0.1.0 | —（工作区） | 2026-11-01 | — | 体验升级：任务/通知中心、升级预检与任务化、明暗主题、工具栏/命令面板、响应式与 a11y 基线 |
| 0.0.1 | `v0.0.1` | 2026-08-30 | `7f6d7ec` | 首个可用版本：在线构建、自动部署、SSH/文件、监控、Docker/K8s、权限 |
| 0.0.2 | `v0.0.2` | 2026-09-10 | `c485127` | 环境化 CD、MCP 11 工具、审批闸门、云资产 / FinOps |
| 0.0.3 | `v0.0.3` | 2026-10-28 | `def30f5` | Agent 审计、意图执行、自愈熔断、自动回滚、LLM 可插拔网关、UI 静默失效修复 |

> 日期以 [CHANGELOG.md](../CHANGELOG.md) 的记录为准；commit 为 tag 指向的提交。

当前版本：**0.1.0**（来源：`pom.xml` / `web-vue/package.json`，二者必须一致）。

分支说明：`main` 为发布分支，`feature/v0.0.2` 为开发分支（命名沿用首版，当前与 `main` 指向同一提交）。提交 PR 前请确认目标分支与当前版本一致。

## 三、文档地图

| 文档 | 内容 |
|---|---|
| [README.md](../README.md) | 项目介绍、能力概览、安装与升级、贡献指南 |
| [README-en.md](../README-en.md) | 英文版 README（与中文版同步） |
| [ARCHITECTURE.md](ARCHITECTURE.md) | 整体架构、模块划分、技术栈、核心能力 |
| [mcp-tools.md](mcp-tools.md) | MCP 工具清单、安全边界、Agent API、调用示例 |
| [DEVELOPMENT.md](DEVELOPMENT.md) | 本地开发、构建、启动、环境变量、测试约定 |
| [CHANGELOG.md](../CHANGELOG.md) | 版本变更记录（Keep a Changelog 格式） |
| [../AGENTS.md](../AGENTS.md) | 面向 AI Agent 的项目约定与防回归清单 |
| [../CONTRIBUTING.md](../CONTRIBUTING.md) | 贡献流程与提交规范 |
| [../SECURITY.md](../SECURITY.md) | 安全政策与生产安全须知 |

## 四、更新规则

1. **改行为** → 同步 `CHANGELOG.md` + `openspec/specs/` 对应规格；
2. **改 MCP 工具** → 三处同步：`McpToolRegistry`（注册 + `execute` 分支）、`docs/mcp-tools.md`、`McpToolRegistryTest.testListTools` 数量断言；
3. **改架构 / 模块 / 端口** → 更新 `ARCHITECTURE.md`，README 只改链接；
4. **改版本号** → 五处同步：`pom.xml`、`web-vue/package.json`、`.env.example`、`Dockerfile.local`、`docs/apidoc.json`，并在 `CHANGELOG.md` 增加对应章节；
5. **提交前** 运行 `bash script/docs-check.sh`，校验文档与代码一致；
6. **中英文 README** 必须同结构、同事实、同链接。
