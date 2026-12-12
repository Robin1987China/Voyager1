# Changelog

本文件记录 Voyager1 的主要变更。格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。版本与 tag 的对应关系见 [docs/README.md](docs/README.md)。

## [Unreleased]

暂无。

## [0.1.0] - 2026-11-01

### Added

- **设计令牌（v0.1.0 I1）**：新增 `web-vue/src/theme/tokens.ts`，提供 light/dark 两套语义令牌；
  `theme/dsh.ts` 支持按模式生成 Naive 主题覆盖与 `--v1-*` CSS 变量（保留 `--dsh-*` 兼容）
- **升级预检**：系统升级从「一键确认」改为预检弹窗（目标版本、节点数、离线/版本未知风险、回滚说明），
  需勾选知晓并输入节点数才能执行
- **样式审计**：新增 `web-vue/scripts/style-audit.mjs`（`npm run style:audit`），阻止新增硬编码色值，CI 已接入
- **任务中心**：新增 `ASYNC_TASK` / `ASYNC_TASK_STEP`（Flyway `V5`）、`/task/*` API 与 SSE 进度流；
  状态机 PENDING → RUNNING → SUCCEEDED/FAILED，支持协作式取消
- **通知中心**：新增 `NOTIFICATION` 表与 `/notification/*` API；顶栏新增通知铃（未读角标、全部已读、点击跳转）
- **升级预检 API**：`POST /system/upgrade/preflight` 只读返回目标版本、节点清单与风险（离线/版本未知/Agent 包缺失），
  升级页改为后端预检优先、失败回退本地判断
- **顶栏任务中心**：运行中任务角标、进度、取消入口（10s 轮询）
- **页面工具栏**：面包屑、`Cmd/Ctrl+K` 全局搜索（路由/菜单）、浏览器标题随页签同步
- **响应式与可访问性基线**：≤992px 自动折叠侧栏、表格横向滚动、全局 `:focus-visible`、`prefers-reduced-motion`
- **侧栏信息架构重构**：7 个后端分组在前端重排为「总览 + 交付 / 资源 / 运维 / 成本」；
  子项补统一图标；品牌区改为 Voyager1 + 版本；侧栏宽度 272→232；选中态加左侧指示条
- **顶栏统一**：搜索（Cmd+K）、通知、任务、工作空间、用户统一为 32px 控件；
  移除独立面包屑行，页面标题与浏览器标题统一
- **12 页信息层级重构（第二批）**：系统总览资源分布图+快捷入口；构建页 3 指标+7 天趋势图；
  版本四态指标；环境/部署/应用/K8s/升级指标区；部署记录时间线抽屉；K8s 资源分布图；FinOps 图表空态
- **12 页信息层级重构（第一批）**：新增 `PageHero` / `StatCard` / `ChartCard` / `SectionCard`；
  总览接入 KPI 卡（今日构建、7 天成功率、待审批部署、运行中任务）+ 构建趋势图 + 待审批列表；
  应用/构建/版本/环境/部署记录/K8s/FinOps/升级 8 页接入页面语义；FinOps 增加成本分布图
- **部署 / K8s 预检**：新增 `POST /environment/deploy/preflight`、`POST /k8s/resource/preflight`；
  部署审批与 K8s 删除/缩容/重启执行前展示影响面、风险与回滚提示，需勾选确认
- **性能**：`CustomTable` 空数据加载时显示骨架屏；日志超过 5000 行自动关闭 Prism 高亮
- **升级执行任务化**：新增 `AgentUpgradeService`（headless，支持 HTTP/WebSocket 两种通道）+
  `POST /system/upgrade/execute` → 异步任务；步骤进度、协作式取消、完成/失败通知；
  升级页执行改为 REST + 任务进度抽屉，失败回退旧 WebSocket 通道

### Fixed

- 明暗主题混用：light 模式不再套用暗色调色板，切换主题时同步刷新 CSS 变量
- 登录页品牌标题在窄屏折行：卡片宽度自适应、字距与字号收敛，补充 480px 断点
- 页签右键菜单改用 Naive `@select`（原 `option.props.onClick` 可能无响应）；`$notification.warn` 改为 `warning`
- 登录表单 `autocomplete` 改为标准值（username / current-password）
- 登录页在矮屏（≤720px 高）不再裁切表单：取消绝对居中、支持滚动并压缩品牌区

## [0.0.3] - 2026-10-28

### Added

- **Agent 执行审计**：新增 `AGENT_AUDIT` 表与 `POST /agent/audit/list`、`POST /agent/audit/session`，
  每次 MCP 工具调用留痕（会话 / 意图 / 工具 / 入参 / 结果 / 耗时），审计写入失败不影响工具调用
- **意图执行闭环**：`POST /agent/intent/execute` 按序执行解析出的工具序列；遇到需审批的危险工具即停止
- **自愈自治能力**：告警类型白名单、连续失败熔断、人工中止（`POST /agent/self-heal/abort`）、
  自愈执行入口（`POST /agent/self-heal/execute`）
- **部署失败自动回滚**：`DeploymentService` 失败回写时把已提测版本打回并解锁 CI，
  开关 `voyager1.agent.auto-rollback-enabled`（默认开启）
- **审批超时自动拒绝**：每分钟扫描过期待审批单并置为「已超时」
- **LLM 可插拔网关**：`voyager1.llm.*` 配置；未配置时沿用规则版，行为不变

### Fixed

- 意图解析移除了指向已删除 `pipeline.trigger` 的映射（旧 Pipeline 功能已下线）
- 意图解析补充「环境」关键词，`environment.list` 可被自然语言命中
- `docs/mcp-tools.md` 与实际 11 个工具对齐（删除不存在的 `pipeline.*`，补充 `selfHeal.diagnose`）
- 补齐 `CHANGELOG.md` / `CHANGELOG-BETA.md`（`modules/server/pom.xml` 已引用但文件缺失）
- 修复前端组件库迁移遗留的静默失效：`n-card` 标题插槽（`#title` → `#header`）、`n-badge` 取值、
  `n-tabs` / `n-collapse` API、统计数字与卡头渲染等

### Changed

- **文档体系重构**：新增 [docs/README.md](docs/README.md) 作为文档索引与权威来源说明；
  `ARCHITECTURE.md` / `mcp-tools.md` / `DEVELOPMENT.md` / `AGENTS.md` / `README(-en).md` 与 v0.0.3 对齐
  （模块列表、11 个 MCP 工具、7 家云、FinOps、审计与 LLM 网关）
- **文档一致性校验**：新增 `script/docs-check.sh`，校验版本号、MCP 工具、模块表、云厂商与禁用表述

### Removed

- 退役已下线的 Pipeline 能力规格（功能在 0.0.2 移除，规格移至 `openspec/changes/archive/2026-10-31-retire-pipeline-specs/`）

## [0.0.2] - 2026-09-10

### Added

- **环境化 CD**：dev/test/prod 环境定义（策略 `CI_CD` / `CD_ONLY`、审批开关）+ 目标绑定，
  支持 **NODE / K8S / SSH** 三类部署目标（含工作区权限校验）
- **部署审批**：需审批环境落「待审批」记录，批准后异步执行、拒绝闭环
- **K8S 容器交付**：Dockerfile 构建 + 递归 apply 多 manifest
- **MCP 工具网关**：基于 JSON-RPC 2.0 的 11 个工具，危险工具审批闸门
- **AIOps 自愈诊断**：进程停止告警自动触发根因与修复动作建议
- **四语言 i18n**：`zh_cn` / `en_us` / `zh_hk` / `zh_tw`，统一 `i18n_ + md5(zh)[:10]` key
- **DSH 深蓝灰主题**：`web-vue/src/theme/dsh.ts` 作为配色唯一权威 + `--dsh-*` CSS 变量
- **云资产 / FinOps**：多云账号与实例管理、账单导入与成本分析

### Fixed

- 修复全局「薄纱」蒙层导致的暗色发灰问题
- 修复 mustache 字面量 i18n key 渲染出原始 key 的问题
- 补齐 6 处暗色漏网（`theme="light"` 侧栏、失效 CSS 变量、白底页脚）
- 登录页品牌标题折行（字距过大超出卡片宽度）
- `main.ts` 全局错误提示漏接 i18n
- 节点文件上传 multipart 丢失、表单转发缺 `Content-Type`、`FileUtil.move` 目标为目录等问题

### Changed

- 应用交付体系重构：以「应用（Application）」为第一公民，废弃旧 Pipeline API（旧端点返回 404）
- 持久层迁移到 Spring Data JPA，Flyway 精简为单基线 `V1` + 增量 `V2`/`V3`

## [0.0.1] - 2026-08-30

### Added

- 首个可用版本：在线构建、自动部署、日常运维（SSH 终端/文件、脚本库）、项目监控、
  Docker 与 K8S 资源管理、用户与权限组、Server + Agent 双进程架构
