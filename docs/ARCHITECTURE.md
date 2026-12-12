# Voyager1 架构说明

> 适用版本：**v0.1.0**　｜　文档索引见 [README.md](README.md)，MCP 细节见 [mcp-tools.md](mcp-tools.md)

Voyager1 是一款轻量级的原生运维平台（在线构建、自动部署、日常运维、项目监控、多云与成本治理），采用 **Server + Agent** 架构。

## 整体架构

```
┌──────────────────────────────────────────────────────────────┐
│                    浏览器 / CLI / AI Agent                    │
│        Web 控制台 · 终端 · MCP 客户端（Cursor / Claude Code）   │
└───────────────────────────┬──────────────────────────────────┘
                            │ HTTP + WebSocket / JSON-RPC(MCP)
┌───────────────────────────▼──────────────────────────────────┐
│                      Server（端口 2122）                      │
│  控制面：应用 · 构建 · 版本 · 环境 · 审批 · 权限 · 监控 · MCP   │
│  集成面：Git · 制品库 · K8s · 云厂商 API · 账单 · 邮件/Webhook  │
└───────────────────────────┬──────────────────────────────────┘
                            │ agent-transport（HTTP + WebSocket，SPI）
┌───────────────────────────▼──────────────────────────────────┐
│                      Agent（端口 2123）                       │
│            执行面：构建 · 脚本 · 进程 · 文件 · 日志流          │
└──────────────────────────────────────────────────────────────┘
```

- **Server**：控制面，负责编排、权限、审批、审计，并对外暴露 MCP 工具。
- **Agent**：执行面，部署在被管主机上，执行构建/脚本/进程管理，通过 WebSocket 回传终端与日志流。

## 模块结构（`modules/`）

| 模块 | 职责 |
|---|---|
| `server` | 服务端主程序（controller / service / socket / 权限 / oauth2 / monitor / mcp） |
| `agent` | 节点端主程序 |
| `common` | 共享基础类与跨端契约（含 `io.voyager1.core.api.ApiResult` 统一响应体） |
| `agent-transport` | Server ↔ Agent 传输层（SPI） |
| `sub-plugin` | 功能插件（git-clone / svn-clone / docker-cli / ssh-jsch / email / webhook / encrypt） |

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Java 17 + Spring Boot 3.5.16 + Maven 多模块 |
| 前端 | Vue 3.5 + Vite 5 + TypeScript + Naive UI 2.45（`web-vue/`），i18n 四语言 |
| 存储 | H2 默认；Spring profile 可切 MySQL / MariaDB / PostgreSQL；Flyway 迁移（`V1`–`V4`） |
| 通信 | HTTP + WebSocket（终端 / 日志流）+ JSch SSH + JGit / SvnKit |
| 集成 | fabric8（K8s）、云厂商 OpenAPI、Docker CLI、SMTP / Webhook |

## 核心设计

### 存储与迁移
数据访问以 **JPA**（`io.voyager1.core.jpa`，`JpaBaseService` / `JpaQuerySupport`）为主，实体位于 `io.voyager1.core.entity`（55 个）。数据库结构由 **Flyway** 管理（`modules/server/src/main/resources/db/migration`，基线 `V1` + 增量 `V2`–`V5`），切换数据库时激活对应 profile（`application-{mysql,mariadb,postgresql}.yml`）。

> 历史快照见 `docs/archive/schema-h2-2026-08-31.sql`；当前 schema 以 Flyway 迁移为准。

### 插件机制
`sub-plugin` 下各功能插件通过 `@PluginConfig(name = "...")` 声明，由 `PluginFactory` 在启动时扫描并加载，支持按需扩展构建/部署能力。

### 通信
Server 与 Agent 之间通过 `agent-transport` 抽象（HTTP + WebSocket）通信，WebSocket 用于终端和日志的实时回传；命令带幂等键与执行状态，支持断线重连与日志续传。

### 权限与审计
多租户工作空间隔离 + 注解式功能点鉴权（`@Feature` + `PermissionInterceptor`）+ 操作日志（`WebAopLog`）；AI 调用与人工调用共用同一套权限与审计，不设旁路。

## 业务能力

### 交付域（CI/CD）
- **应用交付**：应用 → 构建配置 → 构建历史 → 版本；构建产物与版本绑定
- **版本状态机**：`Developing`（开发中，CI+CD 可用）→ `Submitted`（已提测，冻结 CI）→ `Released`（已发布）；测试失败 `Returned`（已打回，解锁 CI）
- **环境化 CD**：dev / test / prod 环境定义（策略 `CI_CD` / `CD_ONLY`、审批开关）+ 目标绑定
- **部署目标**：NODE / K8S / SSH 三类统一抽象；按发布方式（项目 / SSH / 本地命令 / Docker 镜像等）策略分发
- **审批与回滚**：需审批环境落「待审批」记录，批准后异步执行；发布失败自动打回版本并解锁 CI
- **触发方式**：手动 / cron / WebHook；提测后自动 CD 到 test（`VOYAGER1_ENV_AUTO_CD` 可关）

### 运行域（Ops）
- 项目监控与告警（邮件 / 钉钉 / 微信），异常自动重启
- 在线 SSH 终端、文件管理、脚本库与定时任务
- Docker 容器管理、K8s 集群管理（fabric8：资源列表/详情/扩缩容/重启/日志/事件/manifest 部署）

### 多云域（Cloud）
- 统一 `ICloudProvider` SPI，已接入 **7 家**：阿里云、腾讯云、华为云、AWS、Azure、GCP、火山引擎
- 云账号（凭证 AES 加密存储）→ 实例同步 → 一键纳管为 SSH 机器；K8s 集群通过 kubeconfig 接入
- 统一资源模型，供 FinOps 做成本归集

### 经营域（FinOps）
- 账单导入（CSV）与云厂商账单同步，统一成本明细模型
- 多维成本分析（账号 / 项目 / 标签 / 时间）
- 标签归集规则（厂商 + tagKey/tagValue → 项目）
- 预算与超支检查、闲置资源识别

## 任务中心与通知

- **异步任务**：`ASYNC_TASK` / `ASYNC_TASK_STEP`（Flyway `V5`），状态机 `PENDING → RUNNING → SUCCEEDED | FAILED`，
  取消为协作式（`CANCELING → CANCELED`）；`GET /task/{id}/stream` 提供 SSE 进度，前端不支持流式时轮询。
- **站内通知**：`NOTIFICATION` 表 + `/notification/*`，按用户隔离未读与已读；构建、部署、审批、升级事件可落通知。
- **升级预检**：`POST /system/upgrade/preflight` 只读返回目标版本、节点清单、离线/版本未知/Agent 包缺失等风险；
  当前不承诺自动回滚（`rollbackSupported=false`），UI 明示需备份。

## AI 能力（MCP / Agent / AIOps）

- **MCP Server**：`POST /mcp`（JSON-RPC 2.0），把 **11 个**运维能力暴露为工具，复用 JWT 鉴权、`@Feature` 权限与审计；工具清单与安全边界见 [mcp-tools.md](mcp-tools.md)
- **意图执行**：`service/agent/AgentIntentService` 把自然语言拆解为有序工具调用序列，`POST /agent/intent/execute` 逐条执行，遇审批即停
- **审批闸门**：`service/agent/AgentApprovalService`，高危工具（`deploy.publish` / `ssh.execute`）需人工审批，超时自动拒绝；内置危险命令黑名单
- **执行审计**：`AGENT_AUDIT` 记录会话 / 意图 / 工具 / 入参 / 结果 / 耗时，可查询与回放
- **AIOps 自愈**：`service/agent/SelfHealService`，告警 → 根因 → 修复动作映射；告警类型白名单、连续失败熔断、人工中止、危险动作走审批
- **LLM 可插拔网关**：`voyager1.llm.*`（默认关闭），开启后意图解析与根因分析由模型完成，未配置或失败自动回落规则版

## 目录速览

```
├── modules/           # 后端多模块（server / agent / common / agent-transport / sub-plugin）
├── web-vue/           # 前端（Vue 3 + Vite + Naive UI）
├── docs/              # 技术文档（索引见 docs/README.md）
├── script/            # 构建 / 部署 / UI 巡检 / 文档校验脚本
├── openspec/          # 需求规格（内部，不随仓库发布）
└── docker-compose*.yml
```
