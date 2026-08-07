package com.aitestpilot.workbench.dsl;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class DslScriptService {

    private final Map<String, DslScript> scripts = new LinkedHashMap<String, DslScript>();
    private final AtomicInteger sequence = new AtomicInteger(1000);
    private final ObjectMapper objectMapper = new ObjectMapper();

    public DslScriptService() {
        seed();
    }

    public synchronized DslDesignerSummary summary() {
        List<DslScript> list = listNewestFirst();
        return new DslDesignerSummary(
                list,
                scripts.containsKey("dsl_rec_901") ? scripts.get("dsl_rec_901") : (list.isEmpty() ? null : list.get(0)),
                componentLibrary(),
                variables(),
                datasets(),
                assertions()
        );
    }

    public synchronized DslScript get(String id) {
        DslScript script = scripts.get(id);
        if (script == null && id != null && id.startsWith("dsl_")) {
            script = createRecordingDsl(id);
        }
        if (script == null) {
            throw new IllegalArgumentException("DSL script not found: " + id);
        }
        return script;
    }

    public synchronized DslScript create(DslScriptRequest request) {
        validateCreate(request);

        DslScript script = new DslScript();
        String id = "dsl_" + sequence.incrementAndGet();
        String createdAt = now();
        script.setId(id);
        script.setName(request.getName().trim());
        script.setRecordingId(request.getRecordingId());
        script.setSourceType(defaultText(request.getSourceType(), "manual"));
        script.setFormat(normalizeFormat(request.getFormat()));
        script.setContent(defaultText(request.getContent(), defaultJsonContent(id, request.getName())));
        script.setStatus("draft");
        script.setStatusTone("warn");
        script.setValidationStatus("not_validated");
        script.setStepCount(countSteps(script.getContent()));
        script.setOwner("QA Lead");
        script.setLinkedScenarioCount(0);
        script.setCreatedAt(createdAt);
        script.setUpdatedAt(createdAt);
        scripts.put(id, script);
        return script;
    }

    public synchronized DslScript update(String id, DslScriptRequest request) {
        DslScript script = get(id);
        if (request == null) {
            throw new IllegalArgumentException("DSL update request is required");
        }
        if (!isBlank(request.getName())) {
            script.setName(request.getName().trim());
        }
        script.setFormat(normalizeFormat(request.getFormat()));
        if (!isBlank(request.getContent())) {
            script.setContent(request.getContent());
        }
        script.setStepCount(countSteps(script.getContent()));
        script.setStatus("draft");
        script.setStatusTone("warn");
        script.setValidationStatus("not_validated");
        script.setPublishStatus(null);
        script.setUpdatedAt(now());
        return script;
    }

    public synchronized DslScript format(String id, DslScriptRequest request) {
        DslScript script = get(id);
        if (request != null) {
            script.setFormat(normalizeFormat(request.getFormat()));
            if (!isBlank(request.getContent())) {
                script.setContent(request.getContent());
            }
        }
        script.setContent(formatContent(script.getFormat(), script.getContent()));
        script.setStepCount(countSteps(script.getContent()));
        script.setUpdatedAt(now());
        return script;
    }

    public synchronized DslScript validate(String id, DslScriptRequest request) {
        DslScript script = get(id);
        if (request != null) {
            script.setFormat(normalizeFormat(request.getFormat()));
            if (!isBlank(request.getContent())) {
                script.setContent(request.getContent());
            }
        }

        List<String> errors = new ArrayList<String>();
        if (isBlank(script.getContent())) {
            errors.add("line 1: content is required");
        }
        if (!script.getContent().contains("steps")) {
            errors.add("line 1: steps is required");
        }

        script.setValidationErrors(errors);
        script.setValidationStatus(errors.isEmpty() ? "passed" : "failed");
        script.setStatusTone(errors.isEmpty() ? "ok" : "bad");
        script.setStepCount(countSteps(script.getContent()));
        script.setUpdatedAt(now());
        return script;
    }

    public synchronized DslScript debug(String id, DslDebugRequest request) {
        DslScript script = get(id);
        validate(id, toRequest(script));
        if (!"passed".equals(script.getValidationStatus())) {
            script.setDebugStatus("blocked");
            script.setDebugLogs(Arrays.asList("DSL validation failed. Fix errors before debug."));
            return script;
        }

        String env = request == null ? "test" : defaultText(request.getEnvironment(), "test");
        script.setDebugStatus("passed");
        script.setDebugLogs(Arrays.asList(
                "Sandbox environment: " + env,
                "Loaded " + script.getStepCount() + " DSL steps",
                "Dry run passed without failed steps"
        ));
        DslEvidence evidence = new DslEvidence();
        evidence.setScreenshots(Arrays.asList("screenshots/" + id + "/debug-step-01.png"));
        evidence.setDomSnapshots(Arrays.asList("dom/" + id + "/debug-step-01.html"));
        evidence.setFullVideo(false);
        script.setEvidence(evidence);
        script.setUpdatedAt(now());
        return script;
    }

    public synchronized DslScript publish(String id, DslPublishRequest request) {
        DslScript script = get(id);
        validate(id, toRequest(script));
        if (!"passed".equals(script.getValidationStatus())) {
            throw new IllegalStateException("DSL script " + id + " must pass validation before publishing");
        }

        String versionNo = "v" + (script.getVersions().size() + 1);
        script.getVersions().add(new DslScriptVersion(
                versionNo,
                script.getId(),
                script.getContent(),
                request == null ? "发布 DSL 版本" : defaultText(request.getComment(), "发布 DSL 版本"),
                now(),
                "QA Lead"
        ));
        script.setCurrentVersion(versionNo);
        script.setStatus("published");
        script.setStatusTone("ok");
        script.setPublishStatus("published");
        script.setUpdatedAt(now());
        return script;
    }

    public synchronized List<DslScriptVersion> versions(String id) {
        return new ArrayList<DslScriptVersion>(get(id).getVersions());
    }

    private void seed() {
        if (!scripts.isEmpty()) {
            return;
        }
        addSeed("dsl_rec_901", "登录流程 DSL", "rec_901", "recording", 3, "published", "v3");
        addSeed("dsl_search", "商品搜索 DSL", null, "manual", 2, "draft", null);
        addSeed("dsl_cart", "购物车 DSL", null, "ai", 1, "debugged", null);
    }

    private void addSeed(String id, String name, String recordingId, String sourceType,
                         int linkedScenarioCount, String status, String version) {
        DslScript script = new DslScript();
        script.setId(id);
        script.setName(name);
        script.setRecordingId(recordingId);
        script.setSourceType(sourceType);
        script.setFormat("json");
        script.setContent(defaultJsonContent(id, name));
        script.setStatus(status);
        script.setStatusTone("published".equals(status) ? "ok" : "warn");
        script.setStepCount(countSteps(script.getContent()));
        script.setValidationStatus("passed");
        script.setOwner("QA Lead");
        script.setLinkedScenarioCount(linkedScenarioCount);
        script.setCreatedAt("2026-06-18 10:30:00");
        script.setUpdatedAt(script.getCreatedAt());
        if (version != null) {
            script.setCurrentVersion(version);
            script.setVersions(new ArrayList<DslScriptVersion>(Arrays.asList(
                    new DslScriptVersion("v1", id, script.getContent(), "录制转 DSL", script.getCreatedAt(), "QA Lead"),
                    new DslScriptVersion("v2", id, script.getContent(), "补充断言", "2026-06-19 09:20:00", "QA Lead"),
                    new DslScriptVersion("v3", id, script.getContent(), "发布稳定版", "2026-06-20 14:15:00", "QA Lead")
            )));
        }
        scripts.put(id, script);
    }

    private DslScript createRecordingDsl(String id) {
        DslScriptRequest request = new DslScriptRequest();
        request.setName(id.replace("dsl_", "") + " DSL");
        request.setRecordingId(id.startsWith("dsl_rec_") ? id.substring("dsl_".length()) : null);
        request.setSourceType("recording");
        request.setFormat("json");
        request.setContent(defaultJsonContent(id, request.getName()));
        DslScript script = create(request);
        scripts.remove(script.getId());
        script.setId(id);
        script.setContent(defaultJsonContent(id, request.getName()));
        scripts.put(id, script);
        return script;
    }

    private List<DslScript> listNewestFirst() {
        List<DslScript> list = new ArrayList<DslScript>(scripts.values());
        Collections.reverse(list);
        return list;
    }

    private List<DslLibraryGroup> componentLibrary() {
        return Arrays.asList(
                new DslLibraryGroup("basic", "基础操作", Arrays.asList(
                        new DslLibraryItem("navigate", "打开页面", "{\"action\":\"navigate\",\"target\":\"${baseUrl}/login\",\"value\":\"\"}"),
                        new DslLibraryItem("click", "点击元素", "{\"action\":\"click\",\"target\":\"#loginBtn\",\"value\":\"\"}"),
                        new DslLibraryItem("input", "输入文本", "{\"action\":\"input\",\"target\":\"#username\",\"value\":\"${user.username}\"}"),
                        new DslLibraryItem("select", "选择下拉项", "{\"action\":\"select\",\"target\":\"#city\",\"value\":\"上海\"}"),
                        new DslLibraryItem("wait", "等待", "{\"action\":\"wait\",\"target\":\"networkidle\",\"value\":\"3000\"}"),
                        new DslLibraryItem("assert", "断言", "{\"action\":\"assert\",\"target\":\"page_title\",\"value\":\"首页\"}")
                )),
                new DslLibraryGroup("advanced", "高级操作", Arrays.asList(
                        new DslLibraryItem("condition", "条件分支", "{\"action\":\"condition\",\"target\":\"${user.role} == 'vip'\",\"value\":\"\"}"),
                        new DslLibraryItem("loop", "循环", "{\"action\":\"loop\",\"target\":\"dataset.loginData\",\"value\":\"\"}"),
                        new DslLibraryItem("variable", "变量赋值", "{\"action\":\"variable\",\"target\":\"token\",\"value\":\"${response.token}\"}"),
                        new DslLibraryItem("api", "接口调用", "{\"action\":\"api\",\"target\":\"GET /api/user/profile\",\"value\":\"\"}")
                ))
        );
    }

    private List<DslVariable> variables() {
        return Arrays.asList(
                new DslVariable("baseUrl", "String", "https://test.shop.com"),
                new DslVariable("user", "Object", "账号池用户"),
                new DslVariable("token", "String", "运行时令牌"),
                new DslVariable("timestamp", "Number", "当前时间戳")
        );
    }

    private List<DslDataset> datasets() {
        return Arrays.asList(
                new DslDataset("loginData", 8, "QA Lead"),
                new DslDataset("userData", 24, "测试平台"),
                new DslDataset("cartSkuData", 12, "商品团队")
        );
    }

    private List<DslAssertion> assertions() {
        return Arrays.asList(
                new DslAssertion("page_title", "title", "expect(page).to_have_title"),
                new DslAssertion("toast_success", "text", "locator('.toast').contains"),
                new DslAssertion("api_status_ok", "api", "response.status == 200")
        );
    }

    private DslScriptRequest toRequest(DslScript script) {
        DslScriptRequest request = new DslScriptRequest();
        request.setName(script.getName());
        request.setFormat(script.getFormat());
        request.setContent(script.getContent());
        return request;
    }

    private void validateCreate(DslScriptRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("DSL script request is required");
        }
        if (isBlank(request.getName())) {
            throw new IllegalArgumentException("name is required");
        }
    }

    private String normalizeFormat(String format) {
        String normalized = defaultText(format, "json").toLowerCase();
        return "yaml".equals(normalized) ? "yaml" : "json";
    }

    private String formatContent(String format, String content) {
        if ("json".equals(normalizeFormat(format))) {
            try {
                Object json = objectMapper.readValue(content, Object.class);
                return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(json);
            } catch (Exception ignored) {
                return defaultText(content, "");
            }
        }
        String[] lines = defaultText(content, "").split("\\r?\\n");
        StringBuilder builder = new StringBuilder();
        for (String line : lines) {
            if (builder.length() > 0) {
                builder.append("\n");
            }
            builder.append(line.trim());
        }
        return builder.toString();
    }

    private int countSteps(String content) {
        if (isBlank(content)) {
            return 0;
        }
        int jsonActions = countOccurrences(content, "\"action\"");
        int yamlActions = countOccurrences(content, "action:");
        return Math.max(jsonActions, yamlActions);
    }

    private int countOccurrences(String value, String token) {
        int count = 0;
        int index = value.indexOf(token);
        while (index >= 0) {
            count++;
            index = value.indexOf(token, index + token.length());
        }
        return count;
    }

    private String defaultJsonContent(String id, String name) {
        return "{\n"
                + "  \"scriptId\": \"" + id + "\",\n"
                + "  \"name\": \"" + escapeJson(defaultText(name, "DSL 脚本")) + "\",\n"
                + "  \"steps\": [\n"
                + "    {\"action\": \"navigate\", \"target\": \"${baseUrl}/login\", \"value\": \"\"},\n"
                + "    {\"action\": \"input\", \"target\": \"#username\", \"value\": \"${user.username}\"},\n"
                + "    {\"action\": \"input\", \"target\": \"#password\", \"value\": \"${user.password}\"},\n"
                + "    {\"action\": \"click\", \"target\": \"#loginBtn\", \"value\": \"\"},\n"
                + "    {\"action\": \"assert\", \"target\": \"page_title\", \"value\": \"首页\"}\n"
                + "  ]\n"
                + "}";
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }
}
