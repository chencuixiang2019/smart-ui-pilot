# 场景真实执行与 Allure 风格报告详细设计

## 1. 目标

为场景编排补齐真实执行链路，并为每次场景执行生成系统内置的 Allure 风格报告。报告必须来自真实 Playwright 执行结果，能够追溯场景节点、录制步骤、日志、截图、视频和运行环境，同时不替换现有报告中心汇总功能，不覆盖既有录制资产或历史文件。

## 2. 首版范围

首版支持以下场景能力：

- 开始节点。
- 已确认的录制脚本节点。
- 固定时长等待节点。
- 结束节点。
- 场景级登录态前置器。
- 节点级超时和录制节点的失败后继续执行配置。
- 场景级失败策略、完整视频和最终截图。
- 系统内 Allure 风格执行报告及 HTML 导出。

首版不执行以下节点：

- 条件分支。
- 循环节点。
- 页面条件等待。
- 自定义脚本节点。

场景包含首版不支持的节点时，运行前校验必须返回具体节点名称和不支持原因，不创建执行任务、浏览器进程或空报告。

## 3. 兼容性约束

- 保留 `POST /api/scenarios/{id}/run` 作为场景运行入口。
- 保留当前执行中心、报告中心汇总页和录制回放功能。
- 不修改已有录制脚本原稿、截图、视频、登录态文件和执行数据。
- 新报告使用独立目录 `.aitestpilot/reports/{executionTaskId}/`。
- 场景运行仍立即返回排队结果，真实执行在后台线程中完成。
- 登录态 Cookie、Token、Storage State 路径和敏感变量不得写入报告、接口响应或普通日志。

## 4. 推荐架构

### 4.1 Java 编排层

新增 `ScenarioExecutionRunner`，负责：

1. 获取已通过校验的场景快照。
2. 按连线生成唯一的 P1 主执行路径。
3. 将录制原稿、变量、登录态引用、节点超时和失败策略编译为执行清单。
4. 创建报告草稿并将执行任务由 `pending` 更新为 `running`。
5. 启动共享 Playwright Runner。
6. 消费 Runner 输出的 JSONL 事件，实时更新执行任务、节点日志和报告。
7. 在进程结束、超时或异常时完成报告并持久化。

后台执行使用有界线程池。相同执行任务只能启动一次；重复调度必须返回已有状态，不能创建第二个浏览器进程。

### 4.2 共享 Playwright Runner

新增独立 Python Runner 资源。一次场景执行只创建：

- 一个 Playwright 实例。
- 一个 Chromium 浏览器。
- 一个 BrowserContext。
- 一个 Page。

登录态在创建 BrowserContext 时加载一次，随后所有录制节点共享 Cookie、localStorage、sessionStorage、页面和视频上下文。每个录制原稿在隔离命名空间中编译，识别带 `page` 参数的 Playwright codegen 函数，然后使用共享 Page 调用。

Runner 不拼接并改写用户脚本正文，只在外层注入步骤追踪、变量解析、超时、截图和事件输出。固定等待节点调用共享 Page 的等待方法，避免创建新的浏览器上下文。

### 4.3 事件协议

Runner 标准输出只发送单行 JSON 事件，普通 Python/Playwright 输出写入独立日志文件。事件至少包括：

- `run_started`
- `precondition_started`
- `precondition_finished`
- `node_started`
- `step_started`
- `step_passed`
- `step_failed`
- `node_finished`
- `artifact_created`
- `run_finished`
- `runner_error`

每个事件包含 `executionTaskId`、时间戳和事件类型；节点事件包含 `nodeId`；步骤事件包含 `stepIndex`、`actionType`、可读名称和耗时。失败事件包含经过脱敏、限制长度的错误摘要，完整错误堆栈写入报告附件。

## 5. 执行流程

1. 前端调用 `POST /api/scenarios/{id}/run`。
2. 后端执行现有图校验、录制确认状态校验和登录态可用性校验。
3. 后端执行 P1 能力校验；存在不支持节点时返回 `409` 和具体问题。
4. 创建 `ExecutionTask` 和 `ExecutionReport` 草稿，返回 `executionTaskId` 与 `reportId`。
5. 后台 Runner 将任务更新为 `running` 并启动共享浏览器。
6. 若配置登录态，创建 BrowserContext 时加载 storage state 并恢复 sessionStorage。
7. 按主路径依次执行开始、录制、固定等待和结束节点。
8. 每个步骤实时生成事件、日志和状态；失败时立即截图。
9. 根据 `continueOnFailure` 和场景失败策略决定继续或跳过后续节点。
10. 在 Context 关闭后固化完整 WebM 视频。
11. 捕获最终页面截图并完成报告摘要。
12. 原子写入 `report.json`，执行任务更新为终态并关联 `reportId`。

## 6. 状态规则

报告支持：

- `QUEUED`：任务已创建，Runner 尚未接收。
- `RUNNING`：浏览器正在执行。
- `PASSED`：所有应执行节点和步骤通过。
- `FAILED`：断言、定位、登录态或业务步骤失败。
- `BROKEN`：Runner 崩溃、脚本不可编译、基础设施异常或整体超时。
- `CANCELED`：用户取消执行。

节点和步骤支持 `PASSED`、`FAILED`、`BROKEN`、`SKIPPED`。任一节点失败后停止时，所有尚未执行节点必须显式写为 `SKIPPED`，不能继续保持排队状态。

最终报告状态计算规则：

- 存在 `BROKEN` 节点时为 `BROKEN`。
- 否则存在 `FAILED` 节点时为 `FAILED`。
- 用户取消时为 `CANCELED`。
- 所有应执行节点通过时为 `PASSED`。

## 7. 报告领域模型

### 7.1 ExecutionReport

- `id`
- `executionTaskId`
- `scenarioId`
- `scenarioName`
- `scenarioVersion`
- `status`
- `startedAt`
- `finishedAt`
- `durationMs`
- `summary`
- `nodes`
- `timeline`
- `artifacts`
- `environment`
- `failureSummary`
- `createdAt`
- `updatedAt`

### 7.2 ReportSummary

- `totalNodes`
- `passedNodes`
- `failedNodes`
- `brokenNodes`
- `skippedNodes`
- `totalSteps`
- `passedSteps`
- `failedSteps`
- `passRate`

### 7.3 ReportNodeResult

- `nodeId`
- `nodeName`
- `nodeType`
- `status`
- `startedAt`
- `finishedAt`
- `durationMs`
- `message`
- `steps`
- `artifactIds`

### 7.4 ReportStepResult

- `index`
- `name`
- `actionType`
- `status`
- `startedAt`
- `finishedAt`
- `durationMs`
- `errorSummary`
- `artifactIds`

### 7.5 ReportArtifact

- `id`
- `type`: `final_screenshot`、`failure_screenshot`、`video`、`log` 或 `stack_trace`
- `name`
- `contentType`
- `relativePath`
- `size`
- `nodeId`
- `stepIndex`
- `createdAt`

接口不返回磁盘绝对路径，只返回受控附件地址。

### 7.6 ReportEnvironment

- `appId`
- `appName`
- `envId`
- `envName`
- `browser`
- `viewport`
- `executor`
- `datasetId`
- `authProfileName`
- `authProfileVersion`
- `variables`

敏感变量只保存变量键和掩码值。

## 8. 持久化

目录结构：

```text
.aitestpilot/reports/{executionTaskId}/
  report.json
  events.jsonl
  execution.log
  stack-trace.txt
  final.png
  failures/
    {nodeId}-{stepIndex}.png
  video/
    execution.webm
  export/
    report.html
```

报告更新先写 `report.json.tmp`，完成序列化后再原子替换 `report.json`。读取损坏文件时返回明确错误，不删除文件。清理策略不在首版自动执行，避免误删历史报告。

## 9. API 设计

### 9.1 场景运行响应

`POST /api/scenarios/{id}/run` 保持原路径，在返回场景数据中补充：

- `executionTaskId`
- `latestReportId`
- `runStatus`
- `executionCenterPath`
- `reportPath`

### 9.2 执行报告

- `GET /api/reports/executions`：按时间倒序返回执行报告列表。
- `GET /api/reports/executions/{executionTaskId}`：返回完整报告详情。
- `GET /api/reports/executions/{executionTaskId}/timeline`：返回时间线。
- `GET /api/reports/executions/{executionTaskId}/artifacts`：返回附件元数据。
- `GET /api/reports/artifacts/{artifactId}`：流式返回受控附件。
- `POST /api/reports/executions/{executionTaskId}/export`：生成并返回单文件 HTML 报告下载地址。

报告处于 `QUEUED` 或 `RUNNING` 时，详情接口返回当前快照，不返回 404。不存在的执行任务返回 404；报告文件损坏返回 500 和可读错误，不暴露磁盘路径。

## 10. 前端设计

### 10.1 入口

- 场景编排运行后，在顶部状态消息和执行日志标题区显示“查看报告”。
- 执行中按钮显示“查看实时报告”，终态显示“查看报告”。
- 执行中心任务详情在存在 `reportId` 时显示“执行报告”。
- 报告中心新增“执行报告”页签，现有测试总览、趋势分析和质量看板保持不变。

### 10.2 报告详情页面

页面采用工作台内置布局，不嵌套外部 Allure 页面：

- 顶部：返回、报告名称、状态、执行时间、重新运行、导出 HTML。
- 概览：状态统计、通过率、耗时、失败摘要和最终截图。
- 节点与步骤：左侧层级树，右侧步骤详情、错误和附件。
- 时间线：按节点展示持续时间和状态。
- 附件：截图、完整视频、日志和错误堆栈。
- 环境：应用、环境、浏览器、登录态版本、数据集和脱敏变量。

运行中页面每 1 秒轮询报告详情；进入终态后停止轮询。页面离开或组件卸载时必须清理定时器。

## 11. 错误处理

- 登录态前置器失败：生成 `FAILED` 报告，登录态节点失败，业务节点全部跳过。
- 录制脚本不可编译：当前节点 `BROKEN`，保存编译错误附件。
- Playwright 步骤失败：当前步骤和节点 `FAILED`，立即截图。
- 节点超时：当前节点 `BROKEN`，终止当前脚本执行。
- Runner 整体超时：强制结束进程，保留已有事件、日志、截图和视频。
- 视频固化失败：执行结果保持原状态，附件区记录视频生成失败，不把业务执行改为失败。
- 报告持久化失败：执行任务标记 `BROKEN`，日志记录可读原因，不删除临时文件。

## 12. 安全设计

- Runner 命令行不携带 Token、Cookie 或变量明文。
- 登录态和变量通过受控文件传递，文件权限沿用现有 `.aitestpilot` 运行目录策略。
- 日志写入前使用现有敏感信息脱敏能力。
- 附件接口只能读取报告根目录中登记过的相对路径，拒绝路径穿越。
- HTML 导出对名称、日志、错误和变量进行 HTML 转义。
- 报告不返回登录态绝对路径和原始 storage state。

## 13. 测试策略

### 13.1 后端单元与集成测试

- P1 图编译顺序正确。
- 不支持节点在创建执行任务前被拒绝。
- 一个场景只启动一个共享 BrowserContext。
- 多个录制函数接收同一个 Page。
- 登录态只加载一次。
- 节点失败后，后续节点正确标记为跳过或继续。
- JSONL 事件正确转换为报告节点和步骤。
- 报告原子持久化并可在服务重启后读取。
- 附件接口拒绝未登记路径和路径穿越。
- 敏感信息不会出现在报告 JSON、日志和接口响应中。

### 13.2 前端测试

- 三个报告入口只在存在报告时展示。
- 运行中报告轮询，终态后停止。
- 概览统计、节点树、步骤详情、时间线、附件和环境正确渲染。
- 失败节点、跳过节点和 Broken 状态使用不同视觉状态。
- 截图可放大，视频可播放，日志可查看。
- 报告页面在桌面和移动视口无文字溢出或控件重叠。

### 13.3 端到端验收

1. 创建包含两个已确认录制节点的线性场景。
2. 选择有效登录态并运行。
3. 验证两个录制节点在同一浏览器上下文中连续执行。
4. 验证报告实时显示节点和步骤进度。
5. 验证成功场景生成最终截图、完整视频和 `PASSED` 报告。
6. 制造第二个节点失败，验证失败截图、错误详情和 `FAILED` 报告。
7. 分别验证停止执行和继续执行两种失败策略。
8. 重启后端，验证报告仍可打开，既有录制资产未发生变化。

## 14. 验收标准

- “运行场景”会真实执行 Playwright 录制脚本，而不是只停留在 `QUEUED`。
- 同一场景内所有录制节点共享浏览器登录状态和页面上下文。
- 每次执行都有唯一且可持久化的报告。
- 报告能定位到具体失败节点和 Playwright 步骤。
- 报告包含最终截图、失败截图、完整视频和执行日志。
- 后续未执行节点不再长期显示排队，而是明确显示 `SKIPPED`。
- 报告可从场景编排、执行中心和报告中心进入。
- 服务重启后报告仍存在。
- 当前录制中心、执行中心和报告中心原有功能及历史数据不受影响。
