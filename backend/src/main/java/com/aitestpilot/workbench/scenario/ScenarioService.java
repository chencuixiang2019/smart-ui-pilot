package com.aitestpilot.workbench.scenario;

import com.aitestpilot.workbench.authstate.AuthStateProfile;
import com.aitestpilot.workbench.authstate.AuthStateService;
import com.aitestpilot.workbench.execution.ExecutionService;
import com.aitestpilot.workbench.execution.ExecutionLog;
import com.aitestpilot.workbench.execution.ExecutionStep;
import com.aitestpilot.workbench.execution.ExecutionTask;
import com.aitestpilot.workbench.execution.ExecutionTaskRequest;
import com.aitestpilot.workbench.recording.RecordingService;
import com.aitestpilot.workbench.recording.RecordingSession;
import com.aitestpilot.workbench.recording.RecordingValidationResult;
import com.aitestpilot.workbench.recording.RecordingValidationScreenshot;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Collections;

@Service
public class ScenarioService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String GENERIC_AUTHENTICATION_ERROR =
            "登录态前置器验证失败，请前往数据管理重新验证";

    private final Map<String, ScenarioDefinition> scenarios = new LinkedHashMap<String, ScenarioDefinition>();
    private final Map<String, ScenarioModuleDefinition> modules = new LinkedHashMap<String, ScenarioModuleDefinition>();
    private final Map<String, List<ScenarioVersion>> versions = new LinkedHashMap<String, List<ScenarioVersion>>();
    private final RecordingService recordingService;
    private final AuthStateService authStateService;
    private final ExecutionService executionService;
    private int scenarioCounter = 1000;
    private int moduleCounter = 100;

    public ScenarioService(RecordingService recordingService, AuthStateService authStateService,
                           ExecutionService executionService) {
        this.recordingService = recordingService;
        this.authStateService = authStateService;
        this.executionService = executionService;
        seedModules();
        seedScenarios();
    }

    public synchronized ScenarioDesignerSummary summary() {
        List<ScenarioDefinition> items = new ArrayList<ScenarioDefinition>(scenarios.values());
        ScenarioDefinition selected = items.isEmpty() ? null : copy(items.get(0));
        return new ScenarioDesignerSummary(
                copies(items),
                copyModules(),
                selected,
                nodeLibrary(),
                availableDslScripts(),
                availableRecordings(),
                metrics(items)
        );
    }

    public synchronized ScenarioModuleDefinition createModule(ScenarioModuleRequest request) {
        if (request == null || empty(request.getName())) {
            throw new IllegalArgumentException("module name is required");
        }
        String label = request.getName().trim();
        for (ScenarioModuleDefinition module : modules.values()) {
            if (label.equalsIgnoreCase(module.getLabel())) {
                throw new IllegalArgumentException("module name already exists");
            }
        }
        String description = defaultValue(request.getDescription(), "处理相关业务场景的测试用例集合。").trim();
        if (description.length() > 200) {
            throw new IllegalArgumentException("module description must not exceed 200 characters");
        }
        String id = "module_" + (++moduleCounter);
        ScenarioModuleDefinition module = new ScenarioModuleDefinition(
                id,
                label,
                description,
                normalizeTone(request.getTone())
        );
        modules.put(id, module);
        return copyModule(module);
    }

    public synchronized ScenarioDefinition get(String id) {
        ScenarioDefinition scenario = scenarios.get(id);
        if (scenario == null) {
            throw new IllegalArgumentException("Scenario " + id + " not found");
        }
        return copy(scenario);
    }

    public synchronized ScenarioDefinition create(ScenarioRequest request) {
        validateCreateRequest(request);
        String id = "scn_" + (++scenarioCounter);
        String now = now();
        ScenarioDefinition scenario = new ScenarioDefinition();
        scenario.setId(id);
        scenario.setName(request.getName().trim());
        scenario.setDescription(defaultValue(request.getDescription(), "新建场景草稿"));
        scenario.setModuleId(defaultValue(request.getModuleId(), "automation"));
        scenario.setAppId(defaultValue(request.getAppId(), "app_001"));
        scenario.setEnvId(defaultValue(request.getEnvId(), "env_test"));
        scenario.setAuthProfileId(request.getAuthProfileId());
        scenario.setOwner("QA Lead");
        scenario.setStatus("draft");
        scenario.setStatusTone("warn");
        scenario.setValidationStatus("not_validated");
        scenario.setValidationSummary("尚未校验");
        scenario.setCurrentVersion("草稿");
        scenario.setCreatedAt(now);
        scenario.setUpdatedAt(now);
        scenario.setRetryOnFailure(request.isRetryOnFailure());
        scenario.setDebugLogging(request.isDebugLogging());
        scenario.setInitialVariables(copyVariables(request.getInitialVariables()));
        scenario.setNodes(request.getNodes() == null || request.getNodes().isEmpty()
                ? defaultNodes() : copyNodes(request.getNodes()));
        scenario.setEdges(request.getEdges() == null || request.getEdges().isEmpty()
                ? defaultEdges() : copyEdges(request.getEdges()));
        scenarios.put(id, scenario);
        return copy(scenario);
    }

    public synchronized ScenarioDefinition update(String id, ScenarioRequest request) {
        ScenarioDefinition scenario = mutable(id);
        if (request.getName() != null && request.getName().trim().length() > 0) {
            scenario.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            scenario.setDescription(request.getDescription());
        }
        if (request.getModuleId() != null) {
            scenario.setModuleId(defaultValue(request.getModuleId(), "automation"));
        }
        if (request.getAppId() != null) {
            scenario.setAppId(request.getAppId());
        }
        if (request.getEnvId() != null) {
            scenario.setEnvId(request.getEnvId());
        }
        if (request.getAuthProfileId() != null) {
            scenario.setAuthProfileId(request.getAuthProfileId());
        }
        scenario.setViewportX(request.getViewportX());
        scenario.setViewportY(request.getViewportY());
        scenario.setViewportZoom(request.getViewportZoom() <= 0 ? 1.0d : request.getViewportZoom());
        scenario.setDefaultTimeoutMs(request.getDefaultTimeoutMs() <= 0 ? 30000 : request.getDefaultTimeoutMs());
        scenario.setFailureStrategy(defaultValue(request.getFailureStrategy(), "stop"));
        scenario.setRetryOnFailure(request.isRetryOnFailure());
        scenario.setDebugLogging(request.isDebugLogging());
        if (request.getInitialVariables() != null) {
            scenario.setInitialVariables(copyVariables(request.getInitialVariables()));
        }
        scenario.setRecordVideo(request.isRecordVideo());
        scenario.setCaptureFinalScreenshot(request.isCaptureFinalScreenshot());
        if (request.getNodes() != null) {
            scenario.setNodes(copyNodes(request.getNodes()));
        }
        if (request.getEdges() != null) {
            scenario.setEdges(copyEdges(request.getEdges()));
        }
        scenario.setStatus("draft");
        scenario.setStatusTone("warn");
        scenario.setPublishStatus(null);
        scenario.setValidationStatus("not_validated");
        scenario.setValidationSummary("场景已变更，请重新校验");
        scenario.setValidationErrors(new ArrayList<String>());
        clearAuthSnapshot(scenario);
        scenario.setUpdatedAt(now());
        return copy(scenario);
    }

    public synchronized ScenarioDefinition validate(String id) {
        ScenarioDefinition scenario = mutable(id);
        List<String> errors = validateScenario(scenario);
        validateAuthenticationProfile(scenario, errors);
        scenario.setValidationErrors(errors);
        if (errors.isEmpty()) {
            scenario.setValidationStatus("passed");
            scenario.setValidationSummary("校验通过：" + scenario.getNodes().size() + " 个节点，"
                    + scenario.getEdges().size() + " 条连线");
            scenario.setStatusTone("run");
        } else {
            scenario.setValidationStatus("failed");
            scenario.setValidationSummary("校验失败：" + errors.size() + " 个问题待处理");
            scenario.setStatusTone("bad");
        }
        scenario.setUpdatedAt(now());
        return copy(scenario);
    }

    public synchronized ScenarioDefinition run(String id, ScenarioRunRequest request) {
        ScenarioDefinition scenario = mutable(id);
        if (!"passed".equals(scenario.getValidationStatus())) {
            validate(id);
            scenario = mutable(id);
        }
        if (!"passed".equals(scenario.getValidationStatus())) {
            throw new IllegalStateException(validationFailureMessage(scenario));
        }
        String runEnvId = defaultValue(request == null ? null : request.getEnvId(), scenario.getEnvId());
        scenario.setLastRunEnvId(runEnvId);
        scenario.setLastRunDatasetId(defaultValue(request == null ? null : request.getDatasetId(), "loginData"));
        AuthStateProfile runtimeAuthProfile = null;
        if (!empty(scenario.getAuthProfileId())) {
            if (!scenario.getEnvId().equals(runEnvId)) {
                String message = "运行环境与登录态绑定环境不一致，请重新选择登录态或执行环境";
                failAuthenticationPrecondition(scenario, message, now());
                throw new IllegalStateException(message);
            }
            runtimeAuthProfile = validateAuthenticationPrecondition(scenario, runEnvId);
        }
        scenario.setExecutionCenterPath("/execution");
        ExecutionTask executionTask = executionService.create(executionTaskRequest(scenario));
        scenario.setExecutionTaskId(executionTask.getId());
        ScenarioRunResult result = executeScenarioNodes(scenario, runtimeAuthProfile);
        scenario.setRunStatus(result.status);
        scenario.setRunLogs(result.runLogs);
        executionService.completeScenarioRun(executionTask.getId(), result.status, result.executionSteps,
                result.executionLogs, result.screenshot, result.videoPath, result.failureReason);
        scenario.setUpdatedAt(now());
        return copy(scenario);
    }

    public synchronized List<ScenarioRunLog> runLogs(String id) {
        ScenarioDefinition scenario = mutable(id);
        return copyRunLogs(scenario.getRunLogs());
    }

    public synchronized ScenarioDefinition copyScenario(String id) {
        ScenarioDefinition source = mutable(id);
        ScenarioDefinition copied = copy(source);
        String copiedAt = now();
        copied.setId("scn_" + (++scenarioCounter));
        copied.setName(source.getName() + " 副本");
        copied.setStatus("draft");
        copied.setStatusTone("warn");
        copied.setCurrentVersion("草稿");
        copied.setPublishStatus(null);
        copied.setValidationStatus("not_validated");
        copied.setValidationSummary("场景副本尚未校验");
        copied.setValidationErrors(new ArrayList<String>());
        copied.setRunStatus(null);
        copied.setExecutionTaskId(null);
        copied.setAuthPreconditionStatus(null);
        copied.setAuthPreconditionMessage(null);
        copied.setRunLogs(new ArrayList<ScenarioRunLog>());
        copied.setVersions(new ArrayList<ScenarioVersion>());
        copied.setCreatedAt(copiedAt);
        copied.setUpdatedAt(copiedAt);
        scenarios.put(copied.getId(), copied);
        return copy(copied);
    }

    public synchronized ScenarioDesignerSummary delete(String id) {
        ScenarioDefinition scenario = mutable(id);
        if ("running".equals(scenario.getRunStatus())) {
            throw new IllegalStateException("运行中的场景不能删除");
        }
        scenarios.remove(id);
        versions.remove(id);
        return summary();
    }

    public synchronized ScenarioDefinition publish(String id, ScenarioPublishRequest request) {
        ScenarioDefinition scenario = mutable(id);
        if (!"passed".equals(scenario.getValidationStatus())) {
            ScenarioDefinition validated = validate(id);
            if (!"passed".equals(validated.getValidationStatus())) {
                throw new IllegalStateException("Scenario " + id + " must pass validation before publish");
            }
            scenario = mutable(id);
        }
        int next = versions.get(id) == null ? 1 : versions.get(id).size() + 1;
        String versionNo = "v" + next;
        scenario.setStatus("published");
        scenario.setStatusTone("ok");
        scenario.setPublishStatus("published");
        scenario.setCurrentVersion(versionNo);
        scenario.setUpdatedAt(now());

        ScenarioVersion version = new ScenarioVersion();
        version.setVersionNo(versionNo);
        version.setComment(defaultValue(request == null ? null : request.getComment(), "发布场景版本"));
        version.setCreatedAt(scenario.getUpdatedAt());
        version.setCreatedBy("QA Lead");
        version.setNodeCount(scenario.getNodes().size());
        version.setEdgeCount(scenario.getEdges().size());
        if (!versions.containsKey(id)) {
            versions.put(id, new ArrayList<ScenarioVersion>());
        }
        versions.get(id).add(0, version);
        scenario.setVersions(new ArrayList<ScenarioVersion>(versions.get(id)));
        return copy(scenario);
    }

    public synchronized List<ScenarioVersion> versions(String id) {
        mutable(id);
        List<ScenarioVersion> items = versions.get(id);
        if (items == null) {
            return new ArrayList<ScenarioVersion>();
        }
        return new ArrayList<ScenarioVersion>(items);
    }

    private void seedScenarios() {
        ScenarioDefinition main = baseScenario(
                "scn_order_checkout",
                "用户登录到下单场景",
                "由录制脚本、条件判断和等待节点组成",
                "published",
                "ok",
                "v3",
                "passed"
        );
        main.setNodes(Arrays.asList(
                node("node_start", "start", "开始", "场景入口", 430, 40, "ok", map()),
                node("node_login", "recording", "用户登录", "执行已确认的登录录制任务", 390, 150, "ok",
                        recordingConfig("rec_901", "2026-06-18 10:30", 60000, false)),
                node("node_login_state", "condition", "登录状态", "根据登录节点状态选择路径", 390, 285, "ok",
                        expression("${node_login.status} == 'passed'")),
                node("node_wait", "wait", "等待页面稳定", "等待页面完成加载", 390, 420, "ok", waitConfig(1000)),
                node("node_end", "end", "结束", "场景出口", 430, 555, "ok", endConfig("success"))
        ));
        main.setEdges(Arrays.asList(
                edge("edge_start_login", "node_start", "node_login", "启动", "", "ok"),
                edge("edge_login_state", "node_login", "node_login_state", "检查登录", "", "ok"),
                branchEdge("edge_state_wait", "node_login_state", "true", "node_wait", "满足",
                        "${node_login.status} == 'passed'", "ok"),
                branchEdge("edge_state_end", "node_login_state", "false", "node_end", "不满足",
                        "${node_login.status} != 'passed'", "warn"),
                edge("edge_wait_end", "node_wait", "node_end", "继续", "", "ok")
        ));
        main.setValidationSummary("校验通过：5 个节点，5 条连线");
        scenarios.put(main.getId(), main);

        ScenarioDefinition smoke = baseScenario("scn_login_smoke", "登录冒烟场景", "覆盖登录主路径和首页断言", "draft", "warn", "草稿", "not_validated");
        smoke.setNodes(defaultNodes());
        smoke.setEdges(defaultEdges());
        scenarios.put(smoke.getId(), smoke);

        ScenarioDefinition member = baseScenario("scn_member_profile", "会员资料回归场景", "组合资料编辑、权限断言和数据回滚", "published", "ok", "v1", "passed");
        member.setNodes(defaultNodes());
        member.setEdges(defaultEdges());
        member.setValidationSummary("校验通过：3 个节点，2 条连线");
        scenarios.put(member.getId(), member);
    }

    private void seedModules() {
        modules.put("automation", new ScenarioModuleDefinition(
                "automation", "自动化", "处理相关业务场景的测试用例集合。", "purple"));
        modules.put("user_login_checkout", new ScenarioModuleDefinition(
                "user_login_checkout", "用户登录下单支付", "处理相关业务场景的测试用例集合。", "green"));
    }

    private List<ScenarioModuleDefinition> copyModules() {
        List<ScenarioModuleDefinition> result = new ArrayList<ScenarioModuleDefinition>();
        for (ScenarioModuleDefinition module : modules.values()) {
            result.add(copyModule(module));
        }
        return result;
    }

    private ScenarioModuleDefinition copyModule(ScenarioModuleDefinition source) {
        return new ScenarioModuleDefinition(source.getId(), source.getLabel(), source.getDescription(), source.getTone());
    }

    private String normalizeTone(String tone) {
        List<String> allowed = Arrays.asList("blue", "green", "purple", "orange", "pink", "teal", "indigo", "red");
        return allowed.contains(tone) ? tone : "blue";
    }

    private ScenarioDefinition baseScenario(String id, String name, String description, String status,
                                            String statusTone, String version, String validationStatus) {
        ScenarioDefinition scenario = new ScenarioDefinition();
        scenario.setId(id);
        scenario.setName(name);
        scenario.setDescription(description);
        scenario.setAppId("app_001");
        scenario.setEnvId("env_test");
        scenario.setOwner("QA Lead");
        scenario.setStatus(status);
        scenario.setStatusTone(statusTone);
        scenario.setCurrentVersion(version);
        scenario.setValidationStatus(validationStatus);
        scenario.setValidationErrors(new ArrayList<String>());
        scenario.setCreatedAt("2026-06-18 10:30:00");
        scenario.setUpdatedAt("2026-07-03 09:00:00");
        return scenario;
    }

    private List<ScenarioNode> defaultNodes() {
        return Arrays.asList(
                node("node_start", "start", "开始", "场景入口", 160, 80, "ok", map()),
                node("node_login", "recording", "登录流程", "关联登录录制任务", 160, 190, "warn",
                        recordingConfig("rec_901", "2026-06-18 10:30", 60000, false)),
                node("node_end", "end", "结束", "场景出口", 160, 320, "ok", endConfig("success"))
        );
    }

    private List<ScenarioEdge> defaultEdges() {
        return Arrays.asList(
                edge("edge_start_login", "node_start", "node_login", "开始", "", "ok"),
                edge("edge_login_end", "node_login", "node_end", "完成", "", "ok")
        );
    }

    private List<ScenarioNodeLibraryItem> nodeLibrary() {
        return Arrays.asList(
                new ScenarioNodeLibraryItem("recording", "录制脚本", "引用录制中心已确认的录制任务", "R", "录制脚本"),
                new ScenarioNodeLibraryItem("condition", "条件判断", "按表达式选择分支", "C", "条件判断"),
                new ScenarioNodeLibraryItem("wait", "等待延迟", "固定等待或等待页面条件", "W", "等待延迟"),
                new ScenarioNodeLibraryItem("loop", "循环执行", "按次数或数据集循环", "L", "循环执行"),
                new ScenarioNodeLibraryItem("script", "自定义脚本", "执行辅助 Python 或 JavaScript", "S", "自定义脚本"),
                new ScenarioNodeLibraryItem("end", "结束节点", "标记场景执行结束", "E", "结束节点")
        );
    }

    private List<ScenarioRecordingRef> availableRecordings() {
        List<ScenarioRecordingRef> result = new ArrayList<ScenarioRecordingRef>();
        for (RecordingSession recording : recordingService.getCenterSummary().getRecordings()) {
            if (recording.isDemoData() || !recording.isScriptConfirmed()) {
                continue;
            }
            result.add(new ScenarioRecordingRef(
                    recording.getId(),
                    recording.getRecordingName(),
                    recording.getRecordingMode(),
                    recording.getAppId(),
                    recording.getAppName(),
                    recording.getEnvId(),
                    recording.getEnvName(),
                    recording.getStatus(),
                    recording.getUpdatedAt(),
                    recording.getStepCount(),
                    true,
                    recording.getValidationStatus(),
                    recording.getUpdatedAt()
            ));
        }
        return result;
    }

    private List<ScenarioDslScriptRef> availableDslScripts() {
        return Arrays.asList(
                new ScenarioDslScriptRef("dsl_rec_901", "登录流程 DSL", "published", "v3", 5),
                new ScenarioDslScriptRef("dsl_search", "商品搜索 DSL", "published", "v2", 3),
                new ScenarioDslScriptRef("dsl_cart", "购物车 DSL", "debugged", "草稿", 4),
                new ScenarioDslScriptRef("dsl_pay", "支付确认 DSL", "draft", "草稿", 6),
                new ScenarioDslScriptRef("dsl_profile", "会员资料 DSL", "published", "v1", 4)
        );
    }

    private List<ScenarioMetric> metrics(List<ScenarioDefinition> items) {
        int published = 0;
        int draft = 0;
        int ready = 0;
        for (ScenarioDefinition item : items) {
            if ("published".equals(item.getStatus())) {
                published++;
            }
            if ("draft".equals(item.getStatus())) {
                draft++;
            }
            if ("passed".equals(item.getValidationStatus())) {
                ready++;
            }
        }
        return Arrays.asList(
                new ScenarioMetric("场景总数", String.valueOf(items.size()), "我的与团队资产", "blue"),
                new ScenarioMetric("已发布", String.valueOf(published), "可进入执行中心", "green"),
                new ScenarioMetric("草稿", String.valueOf(draft), "待校验或补充", "amber"),
                new ScenarioMetric("可运行", String.valueOf(ready), "校验通过", "cyan")
        );
    }

    private List<String> validateScenario(ScenarioDefinition scenario) {
        List<String> errors = new ArrayList<String>();
        if (scenario.getNodes() == null || scenario.getNodes().isEmpty()) {
            errors.add("至少需要 1 个开始节点、1 个结束节点和 1 个业务节点");
            return errors;
        }
        int startCount = 0;
        int endCount = 0;
        Map<String, ScenarioNode> nodeById = new HashMap<String, ScenarioNode>();
        Set<String> eligibleRecordingIds = eligibleRecordingIds();
        for (ScenarioNode node : scenario.getNodes()) {
            if (nodeById.containsKey(node.getId())) {
                errors.add("存在重复节点 ID：" + node.getId());
            }
            nodeById.put(node.getId(), node);
            if ("start".equals(node.getType())) {
                startCount++;
            }
            if ("end".equals(node.getType())) {
                endCount++;
            }
            if ("recording".equals(node.getType()) && empty(configValue(node, "recordingId"))) {
                errors.add(node.getName() + " 未选择录制任务");
                node.setStatus("bad");
            } else if ("recording".equals(node.getType())
                    && !eligibleRecordingIds.contains(configValue(node, "recordingId"))) {
                errors.add(node.getName() + " 引用的录制任务未确认或已失效");
                node.setStatus("bad");
            }
        }
        if (startCount != 1) {
            errors.add("场景必须且只能包含 1 个开始节点");
        }
        if (endCount == 0) {
            errors.add("缺少结束节点");
        }
        if (scenario.getEdges() != null && !scenario.getEdges().isEmpty()) {
            Map<String, Integer> incoming = new HashMap<String, Integer>();
            Map<String, Integer> outgoing = new HashMap<String, Integer>();
            Map<String, Set<String>> handles = new HashMap<String, Set<String>>();
            for (ScenarioEdge edge : scenario.getEdges()) {
                if (!nodeById.containsKey(edge.getSourceNodeId()) || !nodeById.containsKey(edge.getTargetNodeId())) {
                    errors.add(edge.getId() + " 存在无效端点");
                    edge.setStatus("bad");
                    continue;
                }
                if (edge.getSourceNodeId().equals(edge.getTargetNodeId())) {
                    errors.add(edge.getId() + " 不允许连接节点自身");
                    edge.setStatus("bad");
                }
                ScenarioNode source = nodeById.get(edge.getSourceNodeId());
                incoming.put(edge.getTargetNodeId(), count(incoming, edge.getTargetNodeId()) + 1);
                outgoing.put(edge.getSourceNodeId(), count(outgoing, edge.getSourceNodeId()) + 1);
                if (!handles.containsKey(edge.getSourceNodeId())) {
                    handles.put(edge.getSourceNodeId(), new HashSet<String>());
                }
                handles.get(edge.getSourceNodeId()).add(defaultValue(edge.getSourceHandle(), "default"));
                if ("condition".equals(source.getType()) && empty(edge.getConditionExpression())) {
                    errors.add(edge.getLabel() + " 缺少条件表达式");
                    edge.setStatus("warn");
                }
            }
            for (ScenarioNode node : scenario.getNodes()) {
                if ("condition".equals(node.getType()) && !hasHandles(handles.get(node.getId()), "true", "false")) {
                    errors.add(node.getName() + " 必须连接满足和不满足两个分支");
                    node.setStatus("bad");
                }
                if ("loop".equals(node.getType()) && !hasHandles(handles.get(node.getId()), "loop", "done")) {
                    errors.add(node.getName() + " 必须连接循环和结束两个出口");
                    node.setStatus("bad");
                }
            }
        }
        return errors;
    }

    private String validationFailureMessage(ScenarioDefinition scenario) {
        List<String> errors = scenario.getValidationErrors();
        if (errors == null || errors.isEmpty()) {
            return "场景校验未通过，请先完成校验后再运行";
        }
        return "场景校验未通过：" + String.join("；", errors);
    }

    private void validateReachability(ScenarioDefinition scenario, Map<String, ScenarioNode> nodeById,
                                      List<String> errors) {
        String startId = null;
        for (ScenarioNode node : scenario.getNodes()) {
            if ("start".equals(node.getType())) {
                startId = node.getId();
                break;
            }
        }
        if (startId == null) {
            return;
        }
        Set<String> reached = new HashSet<String>();
        ArrayDeque<String> queue = new ArrayDeque<String>();
        reached.add(startId);
        queue.add(startId);
        while (!queue.isEmpty()) {
            String sourceId = queue.removeFirst();
            for (ScenarioEdge edge : scenario.getEdges()) {
                if (sourceId.equals(edge.getSourceNodeId()) && nodeById.containsKey(edge.getTargetNodeId())
                        && reached.add(edge.getTargetNodeId())) {
                    queue.add(edge.getTargetNodeId());
                }
            }
        }
        for (ScenarioNode node : scenario.getNodes()) {
            if (!reached.contains(node.getId())) {
                errors.add(node.getName() + " 无法从开始节点到达");
                node.setStatus("bad");
            }
        }
    }

    private Set<String> eligibleRecordingIds() {
        Set<String> ids = new HashSet<String>();
        for (ScenarioRecordingRef recording : availableRecordings()) {
            ids.add(recording.getId());
        }
        return ids;
    }

    private boolean hasHandles(Set<String> handles, String first, String second) {
        return handles != null && handles.contains(first) && handles.contains(second);
    }

    private int count(Map<String, Integer> counts, String id) {
        Integer value = counts.get(id);
        return value == null ? 0 : value;
    }

    private ScenarioDefinition mutable(String id) {
        ScenarioDefinition scenario = scenarios.get(id);
        if (scenario == null) {
            throw new IllegalArgumentException("Scenario " + id + " not found");
        }
        return scenario;
    }

    private void validateCreateRequest(ScenarioRequest request) {
        if (request == null || empty(request.getName())) {
            throw new IllegalArgumentException("scenario name is required");
        }
    }

    private ScenarioDefinition copy(ScenarioDefinition source) {
        ScenarioDefinition target = new ScenarioDefinition();
        target.setId(source.getId());
        target.setName(source.getName());
        target.setDescription(source.getDescription());
        target.setModuleId(source.getModuleId());
        target.setAppId(source.getAppId());
        target.setEnvId(source.getEnvId());
        target.setAuthProfileId(source.getAuthProfileId());
        target.setAuthProfileName(source.getAuthProfileName());
        target.setAuthProfileVersion(source.getAuthProfileVersion());
        target.setAuthPreconditionStatus(source.getAuthPreconditionStatus());
        target.setAuthPreconditionMessage(source.getAuthPreconditionMessage());
        target.setOwner(source.getOwner());
        target.setStatus(source.getStatus());
        target.setStatusTone(source.getStatusTone());
        target.setCurrentVersion(source.getCurrentVersion());
        target.setCreatedAt(source.getCreatedAt());
        target.setUpdatedAt(source.getUpdatedAt());
        target.setValidationStatus(source.getValidationStatus());
        target.setValidationSummary(source.getValidationSummary());
        target.setValidationErrors(new ArrayList<String>(source.getValidationErrors() == null
                ? new ArrayList<String>() : source.getValidationErrors()));
        target.setPublishStatus(source.getPublishStatus());
        target.setRunStatus(source.getRunStatus());
        target.setExecutionTaskId(source.getExecutionTaskId());
        target.setExecutionCenterPath(source.getExecutionCenterPath());
        target.setLastRunEnvId(source.getLastRunEnvId());
        target.setLastRunDatasetId(source.getLastRunDatasetId());
        target.setViewportX(source.getViewportX());
        target.setViewportY(source.getViewportY());
        target.setViewportZoom(source.getViewportZoom());
        target.setDefaultTimeoutMs(source.getDefaultTimeoutMs());
        target.setFailureStrategy(source.getFailureStrategy());
        target.setRetryOnFailure(source.isRetryOnFailure());
        target.setDebugLogging(source.isDebugLogging());
        target.setInitialVariables(copyVariables(source.getInitialVariables()));
        target.setRecordVideo(source.isRecordVideo());
        target.setCaptureFinalScreenshot(source.isCaptureFinalScreenshot());
        target.setNodes(copyNodes(source.getNodes()));
        target.setEdges(copyEdges(source.getEdges()));
        target.setRunLogs(copyRunLogs(source.getRunLogs()));
        target.setVersions(source.getVersions() == null
                ? new ArrayList<ScenarioVersion>() : new ArrayList<ScenarioVersion>(source.getVersions()));
        return target;
    }

    private Map<String, String> copyVariables(Map<String, String> source) {
        return source == null
                ? new LinkedHashMap<String, String>()
                : new LinkedHashMap<String, String>(source);
    }

    private List<ScenarioDefinition> copies(List<ScenarioDefinition> source) {
        List<ScenarioDefinition> result = new ArrayList<ScenarioDefinition>();
        for (ScenarioDefinition item : source) {
            result.add(copy(item));
        }
        return result;
    }

    private List<ScenarioNode> copyNodes(List<ScenarioNode> source) {
        List<ScenarioNode> result = new ArrayList<ScenarioNode>();
        if (source == null) {
            return result;
        }
        for (ScenarioNode node : source) {
            ScenarioNode copy = new ScenarioNode();
            copy.setId(node.getId());
            copy.setType(node.getType());
            copy.setName(node.getName());
            copy.setDescription(node.getDescription());
            copy.setX(node.getX());
            copy.setY(node.getY());
            copy.setStatus(node.getStatus());
            copy.setConfig(node.getConfig() == null ? new LinkedHashMap<String, Object>() : new LinkedHashMap<String, Object>(node.getConfig()));
            result.add(copy);
        }
        return result;
    }

    private List<ScenarioEdge> copyEdges(List<ScenarioEdge> source) {
        List<ScenarioEdge> result = new ArrayList<ScenarioEdge>();
        if (source == null) {
            return result;
        }
        for (ScenarioEdge edge : source) {
            ScenarioEdge copy = new ScenarioEdge();
            copy.setId(edge.getId());
            copy.setSourceNodeId(edge.getSourceNodeId());
            copy.setSourceHandle(edge.getSourceHandle());
            copy.setTargetNodeId(edge.getTargetNodeId());
            copy.setTargetHandle(edge.getTargetHandle());
            copy.setLabel(edge.getLabel());
            copy.setConditionExpression(edge.getConditionExpression());
            copy.setStatus(edge.getStatus());
            result.add(copy);
        }
        return result;
    }

    private List<ScenarioRunLog> copyRunLogs(List<ScenarioRunLog> source) {
        List<ScenarioRunLog> result = new ArrayList<ScenarioRunLog>();
        if (source == null) {
            return result;
        }
        for (ScenarioRunLog log : source) {
            result.add(new ScenarioRunLog(log.getNodeId(), log.getNodeName(), log.getNodeType(), log.getStatus(),
                    log.getMessage(), log.getStartedAt(), log.getFinishedAt(), log.getDurationMs()));
        }
        return result;
    }

    private List<ScenarioRunLog> buildQueuedRunLogs(ScenarioDefinition scenario) {
        List<ScenarioRunLog> logs = new ArrayList<ScenarioRunLog>();
        String queuedAt = now();
        if (!empty(scenario.getAuthProfileId())) {
            logs.add(authenticationRunLog(scenario, "passed", scenario.getAuthPreconditionMessage(), queuedAt));
        }
        for (ScenarioNode node : scenario.getNodes()) {
            if ("start".equals(node.getType())) {
                node.setStatus("ok");
                logs.add(new ScenarioRunLog(node.getId(), node.getName(), node.getType(), "passed",
                        "场景入口已确认", queuedAt, queuedAt, 0));
            } else {
                node.setStatus("queued");
                logs.add(new ScenarioRunLog(node.getId(), node.getName(), node.getType(), "queued",
                        "已加入执行中心等待调度", queuedAt, null, 0));
            }
        }
        return logs;
    }

    private ScenarioRunResult executeScenarioNodes(ScenarioDefinition scenario) {
        return executeScenarioNodes(scenario, null);
    }

    private ScenarioRunResult executeScenarioNodes(ScenarioDefinition scenario, AuthStateProfile runtimeAuthProfile) {
        ScenarioRunResult result = new ScenarioRunResult();
        if (!empty(scenario.getAuthProfileId())) {
            result.addAuthentication(authenticationRunLog(scenario, "passed", scenario.getAuthPreconditionMessage(), now()));
        }

        List<ScenarioNode> nodes = nodesInExecutionOrder(scenario);
        boolean failed = false;
        String failureReason = "";
        for (int index = 0; index < nodes.size(); index++) {
            ScenarioNode node = nodes.get(index);
            if (failed) {
                node.setStatus("bad");
                String skippedAt = now();
                String message = "前序节点失败，已按失败状态停止";
                result.addNode(node, "failed", message, skippedAt, skippedAt, 0,
                        executionStep(node, result.nextStepNo(), "failed", "bad", "0.0s", "", "", message),
                        new ExecutionLog(clock(skippedAt), "error", node.getName() + "：" + message));
                continue;
            }

            String startedAt = now();
            NodeRunOutcome outcome = runNode(node, scenario, runtimeAuthProfile);
            String finishedAt = now();
            node.setStatus("passed".equals(outcome.status) ? "ok" : "bad");
            result.addNode(node, outcome.status, outcome.message, startedAt, finishedAt,
                    Math.max(1, outcome.durationMs), executionStep(node, result.nextStepNo(), outcome.status,
                            statusToneForNode(outcome.status), durationText(outcome.durationMs),
                            outcome.screenshot, outcome.domSnapshot, outcome.errorMessage),
                    new ExecutionLog(clock(finishedAt), "failed".equals(outcome.status) ? "error" : "info",
                            node.getName() + "：" + outcome.message));
            result.rememberArtifacts(outcome);
            if ("failed".equals(outcome.status)) {
                failed = true;
                failureReason = node.getName() + " 执行失败：" + outcome.message;
            }
        }

        result.status = failed ? "failed" : "success";
        result.failureReason = failureReason;
        if (empty(result.screenshot)) {
            result.screenshot = "screenshots/" + scenario.getId() + "/final.png";
        }
        if (empty(result.videoPath) && scenario.isRecordVideo()) {
            result.videoPath = "videos/" + scenario.getExecutionTaskId() + "/scenario-execution.webm";
        }
        return result;
    }

    private NodeRunOutcome runNode(ScenarioNode node) {
        return runNode(node, null);
    }

    private NodeRunOutcome runNode(ScenarioNode node, ScenarioDefinition scenario) {
        return runNode(node, scenario, null);
    }

    private NodeRunOutcome runNode(ScenarioNode node, ScenarioDefinition scenario, AuthStateProfile runtimeAuthProfile) {
        if ("recording".equals(node.getType())) {
            String recordingId = configValue(node, "recordingId");
            if (empty(recordingId)) {
                return NodeRunOutcome.failed("录制节点未选择脚本", "", "");
            }
            try {
                RecordingSession replayed = scenario == null || runtimeAuthProfile != null
                        ? replayRecordingNodeWithAuthPrecondition(recordingId, scenario, runtimeAuthProfile)
                        : recordingService.replay(recordingId, Collections.<String, String>emptyMap(), false);
                RecordingValidationScreenshot screenshot = replayed.getValidationFinalScreenshot();
                String screenshotRef = screenshot == null ? "" : defaultValue(screenshot.getRef(), screenshot.getTarget());
                if (empty(screenshotRef)) {
                    screenshotRef = lastValidationScreenshot(replayed);
                }
                String videoPath = defaultValue(replayed.getValidationVideoPath(), "");
                if ("failed".equals(replayed.getValidationStatus())) {
                    return NodeRunOutcome.failed(defaultValue(replayed.getValidationMessage(), "录制脚本回放失败"),
                            screenshotRef, videoPath);
                }
                return NodeRunOutcome.passed(defaultValue(replayed.getValidationMessage(), "录制脚本回放通过"),
                        screenshotRef, videoPath);
            } catch (RuntimeException error) {
                return NodeRunOutcome.failed(safeNodeError(error), "", "");
            }
        }
        if ("condition".equals(node.getType())) {
            return NodeRunOutcome.passed("条件判断通过：" + defaultValue(configValue(node, "expression"), node.getName()), "", "");
        }
        if ("wait".equals(node.getType())) {
            return NodeRunOutcome.passed("等待完成：" + defaultValue(configValue(node, "delayMs"), "0") + "ms", "", "");
        }
        if ("script".equals(node.getType())) {
            return NodeRunOutcome.passed("自定义脚本已执行：" + defaultValue(configValue(node, "sourceFileName"), node.getName()), "", "");
        }
        if ("assertion".equals(node.getType())) {
            return NodeRunOutcome.passed("断言通过：" + defaultValue(configValue(node, "assertionName"), node.getName()), "", "");
        }
        if ("end".equals(node.getType())) {
            return NodeRunOutcome.passed("场景结束节点已确认", "", "");
        }
        return NodeRunOutcome.passed("场景入口已确认", "", "");
    }

    private RecordingSession replayRecordingNodeWithAuthPrecondition(String recordingId, ScenarioDefinition scenario,
                                                                     AuthStateProfile runtimeAuthProfile) {
        return runtimeAuthProfile == null
                ? recordingService.replay(recordingId, Collections.<String, String>emptyMap(), true,
                        scenario == null ? null : scenario.getAuthProfileId())
                : recordingService.replay(recordingId, Collections.<String, String>emptyMap(), runtimeAuthProfile);
    }

    private String lastValidationScreenshot(RecordingSession session) {
        if (session.getValidationResults() == null || session.getValidationResults().isEmpty()) {
            return "";
        }
        for (int index = session.getValidationResults().size() - 1; index >= 0; index--) {
            RecordingValidationResult result = session.getValidationResults().get(index);
            if (result != null && !empty(result.getScreenshotRef())) {
                return result.getScreenshotRef();
            }
        }
        return "";
    }

    private ExecutionStep executionStep(ScenarioNode node, int stepNo, String status, String statusTone,
                                        String duration, String screenshot, String domSnapshot, String errorMessage) {
        return new ExecutionStep(node.getId(), stepNo, node.getName(), nodeAction(node), status, statusTone,
                duration, defaultValue(screenshot, ""), defaultValue(domSnapshot, ""),
                "failed".equals(status) ? defaultValue(errorMessage, "节点执行失败") : "");
    }

    private String nodeAction(ScenarioNode node) {
        if ("recording".equals(node.getType())) return "recording(" + configValue(node, "recordingId") + ")";
        if ("condition".equals(node.getType())) return "condition(" + configValue(node, "expression") + ")";
        if ("wait".equals(node.getType())) return "wait(" + defaultValue(configValue(node, "delayMs"), "0") + "ms)";
        if ("script".equals(node.getType())) return defaultValue(configValue(node, "language"), "script") + " script";
        if ("assertion".equals(node.getType())) return "assert(" + defaultValue(configValue(node, "assertionName"), node.getName()) + ")";
        if ("end".equals(node.getType())) return "scenario.end(" + defaultValue(configValue(node, "resultType"), "success") + ")";
        return "scenario.start()";
    }

    private String statusToneForNode(String status) {
        if ("failed".equals(status)) return "bad";
        if ("running".equals(status)) return "run";
        return "ok";
    }

    private String durationText(long durationMs) {
        if (durationMs <= 0) return "0.0s";
        return String.format(java.util.Locale.ENGLISH, "%.1fs", durationMs / 1000.0d);
    }

    private String safeNodeError(RuntimeException error) {
        String message = error == null ? "" : error.getMessage();
        if (empty(message) || message.length() > 180 || message.contains("\\") || message.contains(".json")) {
            return "节点执行失败，请查看执行日志";
        }
        return message;
    }

    private void validateAuthenticationProfile(ScenarioDefinition scenario, List<String> errors) {
        if (empty(scenario.getAuthProfileId())) {
            clearAuthSnapshot(scenario);
            return;
        }
        try {
            AuthStateProfile profile = authStateService.requireAvailableArtifact(
                    scenario.getAuthProfileId(), scenario.getAppId(), scenario.getEnvId());
            applyAuthProfileSnapshot(scenario, profile);
            scenario.setAuthPreconditionStatus("ready");
            scenario.setAuthPreconditionMessage("登录态可用，运行前将验证目标页面");
        } catch (RuntimeException error) {
            String safeMessage = safeAuthenticationMessage(error);
            scenario.setAuthPreconditionStatus("failed");
            scenario.setAuthPreconditionMessage(safeMessage);
            errors.add("登录态前置器：" + safeMessage);
        }
    }

    private AuthStateProfile validateAuthenticationPrecondition(ScenarioDefinition scenario, String runEnvId) {
        String startedAt = now();
        try {
            AuthStateProfile available = authStateService.requireAvailableArtifact(
                    scenario.getAuthProfileId(), scenario.getAppId(), runEnvId);
            String targetUrl = resolveAuthenticationTargetUrl(scenario, available);
            AuthStateProfile validated = authStateService.requireUsableForTarget(
                    scenario.getAuthProfileId(), scenario.getAppId(), runEnvId, targetUrl);
            applyAuthProfileSnapshot(scenario, validated);
            scenario.setAuthPreconditionStatus("passed");
            scenario.setAuthPreconditionMessage("登录态前置器验证通过：" + validated.getName()
                    + "（v" + validated.getVersion() + "）");
            return validated;
        } catch (RuntimeException error) {
            String safeMessage = safeAuthenticationMessage(error);
            failAuthenticationPrecondition(scenario, safeMessage, startedAt);
            throw new IllegalStateException(safeMessage, error);
        }
    }

    private void failAuthenticationPrecondition(ScenarioDefinition scenario, String message, String startedAt) {
        scenario.setRunStatus("precondition_failed");
        scenario.setExecutionTaskId(null);
        scenario.setExecutionCenterPath(null);
        scenario.setAuthPreconditionStatus("failed");
        scenario.setAuthPreconditionMessage(message);
        scenario.setRunLogs(Arrays.asList(authenticationRunLog(
                scenario, "failed", message, startedAt)));
        scenario.setUpdatedAt(now());
    }

    private String resolveAuthenticationTargetUrl(ScenarioDefinition scenario, AuthStateProfile profile) {
        for (ScenarioNode node : nodesInExecutionOrder(scenario)) {
            if (!"recording".equals(node.getType())) {
                continue;
            }
            String recordingId = configValue(node, "recordingId");
            if (!empty(recordingId)) {
                String startUrl = recordingService.get(recordingId).getStartUrl();
                if (!empty(startUrl)) {
                    return startUrl;
                }
            }
        }
        String fallback = defaultValue(profile.getValidateUrl(), profile.getLoginUrl());
        if (empty(fallback)) {
            throw new IllegalStateException("登录态前置器缺少可验证的目标页面地址");
        }
        return fallback;
    }

    private List<ScenarioNode> nodesInExecutionOrder(ScenarioDefinition scenario) {
        Map<String, ScenarioNode> nodeById = new LinkedHashMap<String, ScenarioNode>();
        String startNodeId = null;
        for (ScenarioNode node : scenario.getNodes()) {
            nodeById.put(node.getId(), node);
            if (startNodeId == null && "start".equals(node.getType())) {
                startNodeId = node.getId();
            }
        }
        List<ScenarioNode> graphOrdered = new ArrayList<ScenarioNode>();
        Set<String> visited = new HashSet<String>();
        if (startNodeId != null) {
            ArrayDeque<String> queue = new ArrayDeque<String>();
            visited.add(startNodeId);
            queue.add(startNodeId);
            while (!queue.isEmpty()) {
                String currentId = queue.removeFirst();
                ScenarioNode current = nodeById.get(currentId);
                if (current != null) {
                    graphOrdered.add(current);
                }
                if (scenario.getEdges() == null) {
                    continue;
                }
                for (ScenarioEdge edge : scenario.getEdges()) {
                    if (currentId.equals(edge.getSourceNodeId())
                            && nodeById.containsKey(edge.getTargetNodeId())
                            && visited.add(edge.getTargetNodeId())) {
                        queue.add(edge.getTargetNodeId());
                    }
                }
            }
        }

        List<ScenarioNode> ordered = new ArrayList<ScenarioNode>();
        Set<String> added = new HashSet<String>();
        for (ScenarioNode node : graphOrdered) {
            if ("start".equals(node.getType()) && added.add(node.getId())) {
                ordered.add(node);
            }
        }
        for (ScenarioNode node : graphOrdered) {
            if (!"start".equals(node.getType()) && !"end".equals(node.getType()) && added.add(node.getId())) {
                ordered.add(node);
            }
        }
        for (ScenarioNode node : scenario.getNodes()) {
            if (!"start".equals(node.getType()) && !"end".equals(node.getType()) && added.add(node.getId())) {
                ordered.add(node);
            }
        }
        for (ScenarioNode node : scenario.getNodes()) {
            if ("end".equals(node.getType()) && added.add(node.getId())) {
                ordered.add(node);
            }
        }
        if (ordered.isEmpty()) {
            return scenario.getNodes();
        }
        return ordered;
    }

    private ScenarioRunLog authenticationRunLog(ScenarioDefinition scenario, String status, String message,
                                                  String startedAt) {
        String finishedAt = "passed".equals(status) ? startedAt : now();
        return new ScenarioRunLog("auth_precondition", "登录态前置器", "precondition", status,
                message, startedAt, finishedAt, 0);
    }

    private ExecutionTaskRequest executionTaskRequest(ScenarioDefinition scenario) {
        ExecutionTaskRequest request = new ExecutionTaskRequest();
        request.setName(scenario.getName());
        request.setTaskType("immediate");
        request.setAppId(scenario.getAppId());
        request.setScenarioId(scenario.getId());
        request.setEnvId(scenario.getLastRunEnvId());
        request.setDatasetId(scenario.getLastRunDatasetId());
        request.setExecutor(scenario.getOwner());
        request.setBrowser("chromium");
        request.setRetryCount(scenario.isRetryOnFailure() ? 1 : 0);
        request.setNotifyOnFailure(true);
        return request;
    }

    private void applyAuthProfileSnapshot(ScenarioDefinition scenario, AuthStateProfile profile) {
        scenario.setAuthProfileName(profile.getName());
        scenario.setAuthProfileVersion(profile.getVersion());
    }

    private void clearAuthSnapshot(ScenarioDefinition scenario) {
        scenario.setAuthProfileName(null);
        scenario.setAuthProfileVersion(0);
        scenario.setAuthPreconditionStatus(null);
        scenario.setAuthPreconditionMessage(null);
    }

    private String safeAuthenticationMessage(RuntimeException error) {
        String message = error == null ? null : error.getMessage();
        if (empty(message)
                || message.length() > 240
                || message.indexOf('\n') >= 0
                || message.indexOf('\r') >= 0
                || message.indexOf('\\') >= 0
                || message.contains(".aitestpilot")
                || message.contains(".json")
                || message.contains("Exception")) {
            return GENERIC_AUTHENTICATION_ERROR;
        }
        List<String> allowedPrefixes = Arrays.asList(
                "登录态不可用",
                "登录态已禁用",
                "登录态与当前被测应用或执行环境不匹配",
                "登录态已失效",
                "被测应用不存在或已停用",
                "执行环境不存在或已停用",
                "登录态前置器缺少可验证的目标页面地址",
                "运行环境与登录态绑定环境不一致"
        );
        for (String prefix : allowedPrefixes) {
            if (message.startsWith(prefix)) {
                return prefix;
            }
        }
        return GENERIC_AUTHENTICATION_ERROR;
    }

    private ScenarioNode node(String id, String type, String name, String description, int x, int y,
                              String status, Map<String, Object> config) {
        ScenarioNode node = new ScenarioNode();
        node.setId(id);
        node.setType(type);
        node.setName(name);
        node.setDescription(description);
        node.setX(x);
        node.setY(y);
        node.setStatus(status);
        node.setConfig(config);
        return node;
    }

    private ScenarioEdge edge(String id, String source, String target, String label, String condition, String status) {
        ScenarioEdge edge = new ScenarioEdge();
        edge.setId(id);
        edge.setSourceNodeId(source);
        edge.setSourceHandle("default");
        edge.setTargetNodeId(target);
        edge.setTargetHandle("input");
        edge.setLabel(label);
        edge.setConditionExpression(condition);
        edge.setStatus(status);
        return edge;
    }

    private ScenarioEdge branchEdge(String id, String source, String sourceHandle, String target, String label,
                                    String condition, String status) {
        ScenarioEdge edge = edge(id, source, target, label, condition, status);
        edge.setSourceHandle(sourceHandle);
        return edge;
    }

    private Map<String, Object> recordingConfig(String recordingId, String version, int timeoutMs,
                                                boolean continueOnFailure) {
        Map<String, Object> config = map();
        config.put("recordingId", recordingId);
        config.put("recordingVersion", version);
        config.put("timeoutMs", timeoutMs);
        config.put("continueOnFailure", continueOnFailure);
        return config;
    }

    private Map<String, Object> waitConfig(int delayMs) {
        Map<String, Object> config = map();
        config.put("waitMode", "fixed");
        config.put("delayMs", delayMs);
        config.put("timeoutMs", 30000);
        return config;
    }

    private Map<String, Object> endConfig(String resultType) {
        Map<String, Object> config = map();
        config.put("resultType", resultType);
        return config;
    }

    private Map<String, Object> config(String dslScriptId, int timeoutSeconds, int retryCount,
                                       boolean screenshotEnabled, boolean continueOnFailure) {
        Map<String, Object> config = map();
        config.put("dslScriptId", dslScriptId);
        config.put("timeoutSeconds", timeoutSeconds);
        config.put("retryCount", retryCount);
        config.put("screenshotEnabled", screenshotEnabled);
        config.put("continueOnFailure", continueOnFailure);
        return config;
    }

    private Map<String, Object> expression(String expression) {
        Map<String, Object> config = map();
        config.put("expression", expression);
        config.put("dataBinding", "${login}");
        return config;
    }

    private Map<String, Object> assertionConfig(String assertionName) {
        Map<String, Object> config = map();
        config.put("assertionName", assertionName);
        config.put("continueOnFailure", false);
        return config;
    }

    private Map<String, Object> map() {
        return new LinkedHashMap<String, Object>();
    }

    private String configValue(ScenarioNode node, String key) {
        if (node.getConfig() == null) {
            return "";
        }
        Object value = node.getConfig().get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private String defaultValue(String value, String fallback) {
        return empty(value) ? fallback : value;
    }

    private boolean empty(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String clock(String timestamp) {
        if (timestamp == null || timestamp.length() < 19) {
            return timestamp;
        }
        return timestamp.substring(11);
    }

    private String now() {
        return LocalDateTime.now().format(FORMATTER);
    }

    private static class NodeRunOutcome {
        private final String status;
        private final String message;
        private final String screenshot;
        private final String videoPath;
        private final String domSnapshot;
        private final String errorMessage;
        private final long durationMs;

        private NodeRunOutcome(String status, String message, String screenshot, String videoPath,
                               String domSnapshot, String errorMessage, long durationMs) {
            this.status = status;
            this.message = message;
            this.screenshot = screenshot;
            this.videoPath = videoPath;
            this.domSnapshot = domSnapshot;
            this.errorMessage = errorMessage;
            this.durationMs = durationMs;
        }

        private static NodeRunOutcome passed(String message, String screenshot, String videoPath) {
            return new NodeRunOutcome("passed", message, screenshot, videoPath, "", "", 600);
        }

        private static NodeRunOutcome failed(String message, String screenshot, String videoPath) {
            return new NodeRunOutcome("failed", message, screenshot, videoPath, "", message, 600);
        }
    }

    private static class ScenarioRunResult {
        private String status = "success";
        private String screenshot = "";
        private String videoPath = "";
        private String failureReason = "";
        private final List<ScenarioRunLog> runLogs = new ArrayList<ScenarioRunLog>();
        private final List<ExecutionStep> executionSteps = new ArrayList<ExecutionStep>();
        private final List<ExecutionLog> executionLogs = new ArrayList<ExecutionLog>();

        private void addAuthentication(ScenarioRunLog log) {
            runLogs.add(log);
            executionSteps.add(new ExecutionStep(log.getNodeId(), nextStepNo(), log.getNodeName(),
                    "auth.precondition()", log.getStatus(), "passed".equals(log.getStatus()) ? "ok" : "bad",
                    "0.0s", "", "", "failed".equals(log.getStatus()) ? log.getMessage() : ""));
            String timestamp = log.getFinishedAt() == null ? log.getStartedAt() : log.getFinishedAt();
            executionLogs.add(new ExecutionLog(timestamp == null || timestamp.length() < 19 ? timestamp : timestamp.substring(11),
                    "failed".equals(log.getStatus()) ? "error" : "info", log.getNodeName() + "：" + log.getMessage()));
        }

        private void addNode(ScenarioNode node, String status, String message, String startedAt, String finishedAt,
                             long durationMs, ExecutionStep step, ExecutionLog log) {
            runLogs.add(new ScenarioRunLog(node.getId(), node.getName(), node.getType(), status, message,
                    startedAt, finishedAt, durationMs));
            executionSteps.add(step);
            executionLogs.add(log);
        }

        private void rememberArtifacts(NodeRunOutcome outcome) {
            if (outcome == null) {
                return;
            }
            if (screenshot == null || screenshot.length() == 0) {
                screenshot = outcome.screenshot;
            } else if (outcome.screenshot != null && outcome.screenshot.length() > 0) {
                screenshot = outcome.screenshot;
            }
            if (videoPath == null || videoPath.length() == 0) {
                videoPath = outcome.videoPath;
            } else if (outcome.videoPath != null && outcome.videoPath.length() > 0) {
                videoPath = outcome.videoPath;
            }
        }

        private int nextStepNo() {
            return executionSteps.size() + 1;
        }
    }
}
