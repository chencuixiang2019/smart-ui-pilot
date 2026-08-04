# 账号密码登录、RBAC 与应用数据范围设计

## 1. 状态与目标

本设计已经确认，目标是在现有用户管理模块之上打通一套可实际使用的账号密码认证体系，并且不重置已有用户、角色、录制、场景及其他业务数据。

本次交付范围：

- 用户使用用户名和密码登录、退出登录，并在刷新页面后恢复登录状态。
- 使用 Spring Security 服务端 Session，不在浏览器本地存储认证凭据。
- 顶部用户区域显示当前登录用户的姓名和角色，不再固定显示 `QA Lead`。
- 菜单、页面操作和后端接口都执行 RBAC 权限校验。
- 对带有应用归属的业务数据执行应用范围过滤和越权拦截。
- 会话失效返回 `401`，权限或应用范围不足返回 `403`，前端显示中文反馈。
- `mustChangePassword` 字段继续保留，但首次登录不强制修改密码。

本次不实现：

- 记住登录状态、自动续期、单点登录和第三方身份源。
- 登录失败锁定、验证码和多因素认证。
- 密码找回邮件流程。
- 将当前全局共享且没有 `appId` 的环境变量、数据集和 Mock 规则强行迁移为应用级数据。

## 2. 核心约束

- 后端继续使用 Spring Boot `2.7.18` 和 Java 8。
- 新增 `spring-boot-starter-security`，测试新增 `spring-security-test`。
- 认证方式为用户名和密码，密码仍使用现有 PBKDF2 哈希格式。
- Session 有效期为 8 小时，Cookie 使用 `HttpOnly` 和 `SameSite=Lax`。
- 本地 HTTP 开发环境不能强制 `Secure`；生产 HTTPS 环境通过配置启用 `Secure`。
- 所有现有持久化文件采用增量读取和增量迁移，禁止清空或重新生成已有数据。
- 当前隐藏的 DSL 设计器、断言中心、AI 自愈菜单继续隐藏；对应接口仍必须受认证和权限保护。

## 3. 总体架构

### 3.1 后端组件

新增 `security` 包，职责拆分如下：

- `SecurityConfiguration`：Spring Security 过滤链、Session、CORS、CSRF、路由权限和 JSON `401/403` 响应。
- `AuthenticationController`：提供 CSRF、登录、当前用户和退出接口。
- `AuthenticationService`：查找用户、验证密码、创建当前用户快照、更新登录时间和审计日志。
- `AuthenticatedUser`：只保存会话需要的用户、角色、权限及有效应用范围，不包含密码哈希。
- `CurrentUserProvider`：从 `SecurityContext` 读取当前用户，供业务层使用。
- `SessionUserRefreshFilter`：每次请求按用户 ID 重新加载状态、角色、权限和应用范围；用户被禁用或删除时立即使会话失效，角色权限变更无需等待 8 小时。
- `ApplicationScopeGuard`：统一完成 `appId` 是否可见、列表过滤和越权异常抛出。越权异常继承 Spring Security 的 `AccessDeniedException`，确保不会被现有控制器的 `IllegalArgumentException` 处理器误转为 `400`。

现有 `UserManagementService` 增加只供认证模块使用的查询、登录成功时间更新、认证审计和增量权限迁移能力，不向前端暴露密码哈希。

### 3.2 前端组件

- `LoginPage.vue`：用户名、密码、提交中状态及中文错误提示。
- `authApi.js`：获取 CSRF、登录、读取当前用户和退出。
- `apiClient.js`：统一附加 CSRF 请求头，分发 `401/403`，同时保留各服务传入测试 fetcher 的能力。
- `App.vue`：维护 `checking`、`anonymous`、`authenticated` 三种认证状态；只有认证成功后才加载工作台业务数据。
- 现有服务模块逐步切换到 `apiClient`，不得在 `401/403` 时回退到本地种子数据。

## 4. 密码验证

现有密码格式保持不变：

```text
pbkdf2$65536$<Base64 salt>$<Base64 derived key>
```

`PasswordHasher` 增加 `matches(rawPassword, encodedPassword)`：

1. 严格校验格式、算法标识、迭代次数和 Base64 内容。
2. 使用存储的 salt、迭代次数和派生密钥长度重新计算 `PBKDF2WithHmacSHA256`。
3. 使用 `MessageDigest.isEqual` 做常量时间比较。
4. 非法或历史损坏的哈希只返回验证失败，不把解析异常暴露给登录接口。

登录名去除首尾空格并按不区分大小写查找；密码保持原样，不做 trim。

## 5. 会话与认证接口

统一返回现有 `ApiResponse<T>` 结构。

### 5.1 `GET /api/auth/csrf`

公开接口，返回：

```json
{
  "success": true,
  "message": "ok",
  "data": {
    "headerName": "X-CSRF-TOKEN",
    "token": "..."
  }
}
```

前端启动和会话失效后获取一次，所有非 GET/HEAD/OPTIONS 请求携带该请求头。

### 5.2 `POST /api/auth/login`

请求：

```json
{
  "username": "admin",
  "password": "Admin123!"
}
```

成功后建立服务端 Session、轮换 Session ID、更新 `lastLoginAt`、记录登录审计并返回当前用户。新安装的种子管理员仍为 `admin / Admin123!`；已有用户密码不被修改。

用户名或密码错误返回 `401` 和“用户名或密码错误”。已停用用户返回 `403` 和“账号已停用，请联系管理员”。缺少字段返回 `400`。

### 5.3 `GET /api/auth/me`

已登录时返回：

```json
{
  "id": "user_admin",
  "name": "系统管理员",
  "username": "admin",
  "roleId": "role_system_admin",
  "roleName": "系统管理员",
  "permissionKeys": ["menu.dashboard.view"],
  "scopeType": "all",
  "applicationIds": [],
  "mustChangePassword": false
}
```

未登录、Session 过期、用户被删除或禁用时返回 `401`。

### 5.4 `POST /api/auth/logout`

使当前 Session 失效、清理 SecurityContext、记录退出审计并返回成功。该接口允许匿名调用但仍校验 CSRF；重复退出不报业务异常。

## 6. 权限模型与增量迁移

保留现有权限键，新增：

- `menu.settings.view`：查看系统设置。
- `action.settings.manage`：修改系统设置。

迁移规则：

1. 每次启动都检查权限定义，不因 `users` 或 `roles` 非空而跳过迁移。
2. 只向 `role_system_admin` 追加缺少的新权限键，不删除它已有的权限。
3. 其他预置角色和自定义角色不自动扩权。
4. 不修改已有用户的密码、状态、角色、应用范围和 `mustChangePassword`。
5. 数据文件只有实际发生迁移时才写回。

角色范围与用户范围共同生效，取最小权限：

- 只有角色 `dataScope=all` 且用户 `scopeType=all` 时，有效范围才是全部应用。
- 任一侧为 `applications` 时，有效范围为用户 `applicationIds`。
- 应用级角色不允许给用户配置“全部应用”；新增或编辑时前后端都校验。
- 历史异常组合不会自动改数据，而是按无授权应用处理，管理员可在用户管理中修正。

## 7. 后端路由权限

前端按钮隐藏不能替代后端校验。路由按下表执行，未列出的 `/api/**` 默认要求已登录。

| 接口范围 | 读取权限 | 写入或执行权限 |
| --- | --- | --- |
| `/api/workbench/**` | `menu.dashboard.view` | 不适用 |
| `/api/recordings/**`, `/api/ai-recordings/**` | `menu.recording.view` | `action.recording.manage` |
| `/api/scenarios/**` | `menu.scenario.view` | `action.scenario.manage`；`/{id}/run` 另需 `action.execution.run` |
| `/api/data-management/**`, `/api/test-applications/**`, `/api/execution-environments/**`, `/api/test-accounts/**`, `/api/environments/**`, `/api/datasets/**`, `/api/mock-rules/**`, `/api/auth-states/**`, `/api/script-variables/**` | `menu.data.view` | `action.data.manage` |
| `/api/execution-tasks/**` | `menu.execution.view` | `action.execution.run` |
| `/api/reports/**` | `menu.report.view` | `/export` 需 `action.report.export` |
| `/api/user-management/**`, `/api/platform-users/**`, `/api/platform-roles/**`, `/api/platform-permissions/**` | `menu.users.view` | `action.users.manage` |
| `/api/settings/**` | `menu.settings.view` | `action.settings.manage` |
| `/api/dsl-scripts/**` | `menu.recording.view` | `action.recording.manage` |
| `/api/assertions/**` | `menu.scenario.view` | `action.scenario.manage` |
| `/api/healing-records/**`, `/api/healing/**` | `menu.execution.view` | `action.execution.run` |
| `/artifacts/**` | 已登录 | 不适用 |

规则顺序必须先匹配具体执行接口和 HTTP 方法，再匹配路径范围，避免 GET 权限放宽写接口。

兼容现有 AI 录制流程：`GET /api/settings/ai-provider` 返回的 token 已脱敏，因此允许具有 `menu.recording.view` 或 `menu.settings.view` 任一权限的用户读取；`PUT /api/settings/ai-provider` 始终只允许 `action.settings.manage`。`/api/auth/csrf`、`/api/auth/login` 和 `/api/auth/logout` 允许匿名访问，`/api/auth/me` 要求已登录。

## 8. 应用数据范围

### 8.1 统一规则

`ApplicationScopeGuard` 提供：

```java
boolean canAccess(String appId);
void requireAccess(String appId);
<T> List<T> filter(List<T> values, Function<T, String> appIdGetter);
boolean hasAllApplications();
```

- `scopeType=all` 的有效用户可访问全部应用。
- `scopeType=applications` 只能访问 `applicationIds` 中的应用。
- 列表、下拉选项和汇总中的资源先过滤，再计算数量和默认选中项。
- 详情、修改、删除、复制、启动、停止、验证、执行和导出都先从实体解析 `appId`，再校验。
- 创建请求按请求中的 `appId` 校验；受限用户不能创建新的被测应用。
- 越权统一返回 `403` 和“无权访问该应用数据”，不能用 `404` 或空结果掩盖写操作。

### 8.2 必须覆盖的应用级资源

- 录制任务及 AI 录制任务。
- 场景、场景引用的录制列表和场景运行。
- 执行任务、执行日志和重跑任务。
- 登录态前置器。
- 报告查询和导出中的 `appId`。
- 被测应用本身及所有应用下拉选项。
- 工作台中能够追溯到应用的资产列表和统计。

当查询参数为 `appId=all` 或未传 `appId` 时，后端使用当前用户的有效应用集合聚合，不能理解为全平台。

### 8.3 当前共享资源

执行环境、环境变量、测试账号、数据集和 Mock 规则的现有模型没有稳定的 `appId` 归属。为避免猜测归属并破坏历史数据，本次保持为平台共享资源，但仍要求 `menu.data.view` 或 `action.data.manage`。后续需要应用隔离时应先为这些实体增加明确的 `appId` 和兼容迁移方案。

## 9. 前端行为

### 9.1 启动与登录

1. 页面启动进入 `checking`，只显示加载状态。
2. 获取 CSRF 后调用 `/api/auth/me`。
3. `200` 时保存当前用户到 Vue 内存状态并加载业务数据。
4. `401` 时显示登录页，不渲染侧栏、工作台或本地种子业务数据。
5. 登录成功后加载用户有权查看的第一个菜单，优先工作台。
6. 退出后清空内存状态和页面选择，返回登录页。

不将密码、Session ID、权限或当前用户写入 `localStorage`、`sessionStorage` 或 URL。

### 9.2 菜单与操作

菜单键和权限键映射：

```text
dashboard -> menu.dashboard.view
recording -> menu.recording.view
scenario  -> menu.scenario.view
data      -> menu.data.view
execution -> menu.execution.view
report    -> menu.report.view
users     -> menu.users.view
settings  -> menu.settings.view
```

DSL、断言和 AI 自愈继续由 `HIDDEN_NAV_KEYS` 隐藏，即使角色拥有其映射权限也不显示。

操作按钮按对应 `action.*` 权限隐藏或禁用：录制管理、场景管理、数据管理、执行、报告导出、用户管理和系统设置。用户通过旧页面状态指向无权菜单时，自动切换到第一个有权菜单。

顶部用户区域显示姓名、角色和姓名首字；点击后提供退出命令。用户名过长时截断并通过 title 显示完整内容。

### 9.3 `401/403` 处理

- 任一请求收到 `401`：只触发一次全局会话失效处理，清空当前用户并返回登录页，提示“登录状态已失效，请重新登录”。
- 任一请求收到 `403`：保持登录状态，显示“无权限执行此操作”或后端返回的中文应用范围错误。
- `401/403` 不允许被服务模块 catch 后转换成本地 fallback 数据。
- 后端不可用继续显示明确的连接失败提示，但不能绕过登录展示完整业务页面。

## 10. CSRF、CORS 与 Session 安全

- 使用 Spring Security CSRF 保护，`/api/auth/csrf` 可匿名获取 token。
- 登录、退出和全部业务写请求都必须携带 CSRF 请求头。
- CORS 只允许配置中的前端来源；本地允许 `http://127.0.0.1:*` 和 `http://localhost:*`，并允许凭据。
- 登录成功时使用 Spring Security 会话固定攻击保护轮换 Session ID。
- Session Cookie 不可被 JavaScript 读取。
- 认证日志和错误日志不得记录原始密码、Session ID、CSRF token 或密码哈希。

## 11. 审计

沿用用户管理审计数据，新增：

- `user_login`：记录用户、时间和成功登录，不记录密码或 Session。
- `user_logout`：记录用户主动退出。

登录失败不写入当前用户审计列表，避免不存在用户名污染业务审计；只写不含密码的安全日志。现有用户、角色增删改审计的操作人由固定“本地管理员”改为当前登录用户姓名；认证模块单元测试无 SecurityContext 时保留“系统任务”作为兜底。

## 12. 错误响应

Security 入口点和访问拒绝处理器统一返回 JSON：

```json
{
  "success": false,
  "message": "登录状态已失效，请重新登录",
  "data": null
}
```

状态码与中文文案：

- `400`：登录参数或业务参数不正确。
- `401`：用户名或密码错误；未登录；Session 过期。
- `403`：账号停用；缺少权限；应用范围越权；CSRF 校验失败。
- `409`：保留现有业务冲突语义。

## 13. 测试策略

### 13.1 后端

- `PasswordHasherTest`：正确密码、错误密码、损坏哈希、常量时间比较路径。
- `AuthenticationServiceTest`：成功登录、用户名大小写、错误密码、禁用用户、登录时间和审计。
- `AuthenticationControllerTest`：CSRF、登录、`me`、退出、Session 恢复和 JSON 错误。
- `SecurityAuthorizationTest`：未登录 `401`；各菜单读权限；各操作写权限；隐藏模块接口映射；设置权限。
- `ApplicationScopeGuardTest`：全部应用、指定应用、空范围和越权。
- 各业务控制器补充范围测试：列表过滤、详情 `403`、创建 `403`、执行/复制/删除 `403`、`appId=all` 聚合不越界。
- `UserManagementServiceTest`：旧数据加载后只向系统管理员追加设置权限，不覆盖用户和角色。

### 13.2 前端

- `authApi.test.js`：CSRF、登录、`me`、退出和中文错误。
- `apiClient.test.js`：写请求 CSRF、单次 `401` 通知、`403` 保持会话、保留自定义 fetcher。
- `loginContract.test.js`：登录字段、提交状态和错误显示。
- `appAuthContract.test.js`：启动检查、匿名不渲染业务、当前用户显示、退出、菜单过滤、无权页面回退。
- 现有 API 测试补充：`401/403` 不返回 fallback。
- 现有全部前后端测试和生产构建必须继续通过。

### 13.3 集成验收账号

在隔离测试数据文件中准备：

- 系统管理员：可查看和操作全部菜单与应用。
- QA 负责人：无用户管理写权限时看不到管理按钮，直接调用写接口返回 `403`。
- 指定应用测试工程师：只能看到授权应用的录制、场景、任务和报告，直接访问其他应用资源返回 `403`。
- 只读用户：可查看授权内容，所有写接口返回 `403`。
- 禁用用户：无法登录；已登录后被禁用，下一个请求返回 `401`。

## 14. 验收标准

1. 使用现有有效账号密码可登录；错误密码、禁用账号和过期 Session 有明确中文反馈。
2. 刷新页面保持登录，超过 8 小时或退出后必须重新登录。
3. 顶部显示真实用户姓名和角色，可正常退出。
4. 不同角色只能看到有权菜单和操作，直接调用无权接口同样被拒绝。
5. 指定应用用户无法从列表、下拉、详情、修改、执行或报告中访问未授权应用数据。
6. 用户禁用、角色权限或应用范围变更在下一次请求生效。
7. 首次登录不强制修改密码，`mustChangePassword` 数据仍保留。
8. 现有持久化用户、角色和业务数据内容不被重置；系统管理员只增量获得新设置权限。
9. 后端测试、前端测试、前端生产构建及至少一轮登录权限集成测试全部通过。
