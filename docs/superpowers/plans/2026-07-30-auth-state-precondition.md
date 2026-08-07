# 登录态前置器实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 增加可复用的 Playwright Storage State 登录态，并接入手动录制和执行验证。

**Architecture:** 使用独立 `authstate` 领域服务管理登录态元数据和状态文件；现有录制会话仅保存引用。Playwright codegen 使用 `--save-storage` 获取状态、使用 `--load-storage` 录制，Python 回放使用 `storage_state` 加载，空引用保持旧行为。

**Tech Stack:** Java 8、Spring Boot 2.7、Jackson、Vue 3、Vite、Playwright CLI、Node test、JUnit 5/MockMvc。

## Global Constraints

- 未选择登录态时必须保持所有现有录制、停止录制和执行验证行为不变。
- 不向前端或日志返回 Cookie、LocalStorage Token 或状态文件正文。
- 所有新行为先写失败测试并确认 RED，再写最小实现。
- 不改动 AI 录制和导入录制业务规则。

---

### Task 1: 登录态领域与 API

**Files:**
- Create: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateProfile.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateProfileRequest.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateService.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateController.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/authstate/AuthStateControllerTest.java`

**Interfaces:**
- Produces: `list()`, `create(request)`, `capture(id)`, `validate(id)`, `updateStatus(id, request)`, `delete(id)` and `requireUsable(id, appId, envId)`。

- [ ] 写 MockMvc 失败测试，覆盖创建、列表脱敏、捕获、验证、禁用、删除和无效状态错误。
- [ ] 运行 `mvn -Dtest=AuthStateControllerTest test`，确认接口不存在导致失败。
- [ ] 实现最小领域对象、JSON 元数据持久化和 REST API。
- [ ] 再运行定向测试并确认通过。

### Task 2: Playwright 获取与录制加载

**Files:**
- Create: `backend/src/main/java/com/aitestpilot/workbench/authstate/AuthStateCaptureLauncher.java`
- Create: `backend/src/main/java/com/aitestpilot/workbench/authstate/ProcessAuthStateCaptureLauncher.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/ProcessPlaywrightCodegenLauncher.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingSession.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/CreateRecordingRequest.java`
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/RecordingService.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/authstate/ProcessAuthStateCaptureLauncherTest.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/recording/ProcessPlaywrightCodegenLauncherTest.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/recording/RecordingControllerTest.java`

**Interfaces:**
- Consumes: `AuthStateService.requireUsable` 返回不含状态正文的可用 Profile 和服务端状态文件路径。
- Produces: 录制任务字段 `authProfileId/authProfileName/authProfileVersion/authStatePath`，其中路径不通过 JSON 暴露。

- [ ] 写失败测试，断言获取命令含 `--save-storage`、录制命令含 `--load-storage`，空引用命令保持不变。
- [ ] 运行定向测试确认 RED。
- [ ] 实现捕获启动器、任务引用和录制启动验证。
- [ ] 运行定向测试确认 GREEN。

### Task 3: 执行验证加载登录态

**Files:**
- Modify: `backend/src/main/java/com/aitestpilot/workbench/recording/ProcessPlaywrightReplayLauncher.java`
- Test: `backend/src/test/java/com/aitestpilot/workbench/recording/ProcessPlaywrightReplayLauncherTest.java`

**Interfaces:**
- Consumes: `RecordingSession.rawAuthStatePath()`。
- Produces: 有登录态时生成 `browser.new_context(storage_state=..., record_video_dir=...)`，无登录态时保留原代码。

- [ ] 写失败测试覆盖有登录态和无登录态两种脚本输出。
- [ ] 运行定向测试确认 RED。
- [ ] 实现条件式 `storage_state` 参数和回放前可用性校验。
- [ ] 运行定向测试确认 GREEN。

### Task 4: 前端 API 与登录态管理

**Files:**
- Modify: `frontend/src/services/dataApi.js`
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/assets/main.css`
- Test: `frontend/tests/dataApi.test.js`
- Test: `frontend/tests/dataManagementContract.test.js`

**Interfaces:**
- Produces: 登录态列表、创建、获取、验证、状态更新和删除 API；数据管理登录态标签页与操作弹窗。

- [ ] 写失败测试覆盖 API 路径、数据归一化和页面交互契约。
- [ ] 运行两组测试确认 RED。
- [ ] 实现标签页、列表、创建弹窗、操作按钮及状态反馈。
- [ ] 运行两组测试确认 GREEN。

### Task 5: 手动录制选择登录态

**Files:**
- Modify: `frontend/src/services/recordingApi.js`
- Modify: `frontend/src/App.vue`
- Test: `frontend/tests/recordingApi.test.js`
- Test: `frontend/tests/recordingListContract.test.js`

**Interfaces:**
- Consumes: `dataCenter.authProfiles`。
- Produces: 手动录制请求可选字段 `authProfileId`，仅展示匹配应用、环境且状态为 `valid` 的配置。

- [ ] 写失败测试断言请求透传 `authProfileId` 和界面过滤规则。
- [ ] 运行测试确认 RED。
- [ ] 实现录制弹窗选择器、说明和任务详情展示。
- [ ] 运行测试确认 GREEN。

### Task 6: 全量验证与运行自测

**Files:**
- Modify: `.gitignore`

- [ ] 运行 `npm test`，要求 0 失败。
- [ ] 运行 Maven 全量测试，要求 0 失败。
- [ ] 运行 `npm run build`，要求退出码 0。
- [ ] 打包并后台重启前后端。
- [ ] 使用 API 创建测试登录态，验证状态文件正文不出现在响应中。
- [ ] 浏览器检查数据管理和手动录制弹窗在桌面宽度下无溢出。
- [ ] 删除自测登录态，确认现有录制列表和场景功能仍可访问。
