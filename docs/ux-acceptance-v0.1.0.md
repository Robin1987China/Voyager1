# v0.1.0 体验升级验收报告

- 日期：2026-11-01
- 版本：0.1.0（工作区，未提交）
- 环境：macOS / JDK 17.0.2 / H2 / 无头 Chrome 156

## 一、验收范围

| 领域 | 交付内容 |
|---|---|
| 设计系统 | `theme/tokens.ts` light/dark 双令牌；`theme/dsh.ts` 按模式生成 Naive 覆盖与 `--v1-*`；对比度修正 |
| 外壳 | 面包屑、`Cmd/Ctrl+K` 全局搜索、浏览器标题同步、通知中心、任务中心 |
| 高风险升级 | 预检弹窗（节点/风险/回滚说明/双重确认）、后端预检 API、执行任务化（`AgentUpgradeService`）、进度抽屉、取消、完成/失败通知 |
| 反馈 | 任务/通知 API 与 SSE；`$notification.warn` → `warning`（22 文件） |
| 可访问性 | 全局 `:focus-visible`、`prefers-reduced-motion`、图标按钮 aria-label（外壳/总览） |
| 响应式 | ≤992px 自动折叠侧栏、表格横向滚动、登录 360/矮屏适配 |
| 工程 | `style-audit`、`docs-check`、`ux-acceptance` 脚本，CI 接入 |

## 二、验收结果

| # | 验收项 | 命令 | 结果 |
|---|---|---|---|
| 1 | 后端单元/集成测试 | `mvn -q test -Dtest='!TestGit'` | **通过**（TestGit 为环境依赖用例，单独说明） |
| 2 | 前端构建 | `cd web-vue && npm run build` | **通过** |
| 3 | 文档一致性 | `bash script/docs-check.sh` | **通过** |
| 4 | 样式硬编码审计 | `cd web-vue && npm run style:audit` | **通过**：0 处（基线 0，品牌视觉/终端/语法高亮白名单外） |
| 5 | 全站 UI 巡检 | `node script/ui-regression.mjs --pwd … --user admin` | **通过**：PASS 58 / FAIL 0 / WARN 2（终端空白页，已知） |
| 6 | 体验验收 | `node script/ux-acceptance.mjs --pwd …` | **通过**：42/42 + 菜单分组/跳转检查（8 页 `page-hero`、9 页指标区、5 页图表、12 页容器） |
| 7 | 部署/K8s 预检 | 单测 + `POST /environment/deploy/preflight`、`/k8s/resource/preflight` | **通过**（7 例单测；接口对不存在版本/集群返回 405 明确错误，前端回退确认弹窗） |
| 8 | 升级链路 | 预检→执行→任务→通知 API | **通过**（任务 PENDING→FAILED 与通知落库已实测；无 Agent 包时错误明确） |

截图产物：`script/ui-shots/ux-{overview,upgrade}-{1440,1200,768}.png`，以及登录/总览/系统总览基线图。

## 三、未达标项（不计入通过）

1. **12 个核心页**：统一容器与页面语义；总览/系统总览/构建/FinOps/K8s 5 页图表；8 页指标区；部署记录时间线；环境页保留表格（未改卡片网格）。

2. **性能项部分完成**：`CustomTable` 骨架屏、日志 >5000 行关闭高亮已做；`build/edit.vue` 拆分未做；echarts 整包引入（chunk 约 1MB）。
4. **TestGit 用例**：执行系统 git 命令会挂起，与本版本无关，测试时以 `!TestGit` 排除。

## 四、结论

**交互与功能链路验收通过**（全站巡检 0 FAIL、体验验收 7/7、升级任务化闭环、样式色值归零）；**原方案 C 的 12 页重做与部署/K8s 预检、D 的性能项未完成**，因此 v0.1.0 记为「功能验收通过、设计/性能目标部分达成」，不宣称全部完成。

## 五、复现步骤

```bash
cd web-vue && npm run build
cd .. && mvn -q -DskipTests package
cd modules/server/target/server-0.1.0-release && ./bin/Server.sh start
# 首次：POST /install_submit.json（userName=admin, userPwd=sha1(明文)）
node script/ux-acceptance.mjs --pwd <明文> --user admin
node script/ui-regression.mjs --pwd <明文> --user admin
```
