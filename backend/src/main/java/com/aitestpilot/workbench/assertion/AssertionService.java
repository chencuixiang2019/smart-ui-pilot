package com.aitestpilot.workbench.assertion;

import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AssertionService {

    private final Map<String, AssertionRule> rules = new LinkedHashMap<String, AssertionRule>();
    private int sequence = 100;

    public AssertionService() {
        seed();
    }

    public synchronized AssertionCenterSummary summary() {
        List<AssertionRule> list = rules();
        return new AssertionCenterSummary(
                tabs(),
                metrics(),
                list,
                rules.containsKey("assert_page_title") ? copyRule(rules.get("assert_page_title")) : (list.isEmpty() ? null : list.get(0)),
                typeOptions()
        );
    }

    public synchronized List<AssertionRule> rules() {
        List<AssertionRule> result = new ArrayList<AssertionRule>();
        for (AssertionRule rule : rules.values()) {
            result.add(copyRule(rule));
        }
        return result;
    }

    public synchronized AssertionRule get(String id) {
        return copyRule(rule(id));
    }

    public synchronized AssertionRule create(AssertionRuleRequest request) {
        validateRuleRequest(request);
        String id = "assert_" + (++sequence);
        AssertionRule rule = buildRule(id, request, now());
        rule.setReferenceCount(0);
        rules.put(id, rule);
        return copyRule(rule);
    }

    public synchronized AssertionRule update(String id, AssertionRuleRequest request) {
        validateRuleRequest(request);
        AssertionRule current = rule(id);
        AssertionRule updated = buildRule(id, request, current.getCreatedAt());
        updated.setReferenceCount(current.getReferenceCount());
        updated.setUpdatedAt(now());
        rules.put(id, updated);
        return copyRule(updated);
    }

    public synchronized AssertionValidationResult validate(AssertionValidationRequest request) {
        AssertionValidationResult result = new AssertionValidationResult();
        String type = defaultText(request == null ? null : request.getType(), "page_title");
        String expression = request == null ? null : request.getExpression();
        List<String> errors = new ArrayList<String>();

        if (isBlank(expression)) {
            errors.add("expression is required");
        } else if ("page_title".equals(type) && !expression.contains("title")) {
            errors.add("page_title expression must inspect page.title");
        } else if ("element_exist".equals(type) && !expression.contains("locator") && !expression.contains("#")) {
            errors.add("element_exist expression must include a selector or locator");
        } else if ("status_code".equals(type) && !expression.contains("status")) {
            errors.add("status_code expression must inspect response.status");
        } else if ("response_json".equals(type) && !expression.contains("response") && !expression.contains("json")) {
            errors.add("response_json expression must inspect response json");
        }

        result.setErrors(errors);
        result.setValid(errors.isEmpty());
        result.setValidationStatus(errors.isEmpty() ? "passed" : "failed");
        result.setPreview(preview(type, request == null ? null : request.getExpected(),
                expression, request == null ? null : request.getSelector(),
                request == null ? null : request.getResponsePath()));
        return result;
    }

    public synchronized AssertionReferenceImpact references(String id) {
        AssertionRule rule = rule(id);
        AssertionReferenceImpact impact = new AssertionReferenceImpact();
        impact.setAssertionId(id);
        impact.setTotalReferences(rule.getReferenceCount());
        impact.setDeletable(rule.getReferenceCount() == 0);
        impact.setWarning(rule.getReferenceCount() == 0
                ? "当前断言暂无引用，可以删除。"
                : "当前断言被 " + rule.getReferenceCount() + " 处 DSL 或场景引用，删除前请先替换引用。");
        impact.setReferences(referenceSamples(id, rule.getReferenceCount()));
        return impact;
    }

    public synchronized AssertionDeleteResult delete(String id) {
        AssertionReferenceImpact impact = references(id);
        if (!impact.isDeletable()) {
            return new AssertionDeleteResult(id, false, impact.getWarning());
        }
        rules.remove(id);
        return new AssertionDeleteResult(id, true, "断言已删除。");
    }

    private AssertionRule buildRule(String id, AssertionRuleRequest request, String createdAt) {
        AssertionValidationRequest validationRequest = new AssertionValidationRequest();
        validationRequest.setType(request.getType());
        validationRequest.setExpression(request.getExpression());
        validationRequest.setExpected(request.getExpected());
        AssertionValidationResult validation = validate(validationRequest);

        AssertionRule rule = new AssertionRule();
        rule.setId(id);
        rule.setName(request.getName().trim());
        rule.setType(defaultText(request.getType(), "page_title"));
        rule.setDescription(defaultText(request.getDescription(), "自定义断言规则"));
        rule.setExpression(request.getExpression().trim());
        rule.setExpected(defaultText(request.getExpected(), ""));
        rule.setFailureMessage(defaultText(request.getFailureMessage(), "断言不通过"));
        rule.setSeverity(defaultText(request.getSeverity(), "medium"));
        rule.setShared(request.isShared());
        rule.setOwner("QA Lead");
        rule.setStatus(defaultText(request.getStatus(), "enabled"));
        rule.setStatusTone("enabled".equals(rule.getStatus()) ? "ok" : "warn");
        rule.setValidationStatus(validation.getValidationStatus());
        rule.setValidationMessage(validation.isValid() ? "表达式校验通过" : validation.getErrors().get(0));
        rule.setPreview(validation.getPreview());
        rule.setCreatedAt(createdAt);
        rule.setUpdatedAt(createdAt);
        return rule;
    }

    private void seed() {
        addSeed("assert_page_title", "页面标题断言", "page_title", "验证页面标题是否正确",
                "page.title == \"首页\"", "首页", "页面标题不匹配", "medium", true, 23, "2026-06-18 10:00:00");
        addSeed("assert_element_exist", "元素存在断言", "element_exist", "验证元素是否存在",
                "locator('#loginBtn').isVisible()", "#loginBtn", "登录按钮不存在", "high", true, 16, "2026-06-18 11:00:00");
        addSeed("assert_text_contains", "文本包含断言", "text_contains", "验证文案是否包含内容",
                "locator('.toast').text contains \"成功\"", "成功", "提示文案不包含成功", "medium", false, 8, "2026-06-17 15:30:00");
        addSeed("assert_status_code", "状态码断言", "status_code", "验证接口状态码",
                "response.status == 200", "200", "接口状态码异常", "high", false, 4, "2026-06-17 16:20:00");
        addSeed("assert_response_json", "接口响应断言", "response_json", "验证接口响应 JSON",
                "response.json.success == true", "true", "接口响应 success 不为 true", "high", true, 7, "2026-06-16 09:20:00");
    }

    private void addSeed(String id, String name, String type, String description, String expression, String expected,
                         String failureMessage, String severity, boolean shared, int referenceCount, String createdAt) {
        AssertionRuleRequest request = new AssertionRuleRequest();
        request.setName(name);
        request.setType(type);
        request.setDescription(description);
        request.setExpression(expression);
        request.setExpected(expected);
        request.setFailureMessage(failureMessage);
        request.setSeverity(severity);
        request.setShared(shared);
        request.setStatus("enabled");
        AssertionRule rule = buildRule(id, request, createdAt);
        rule.setReferenceCount(referenceCount);
        rules.put(id, rule);
    }

    private List<AssertionTab> tabs() {
        return Arrays.asList(
                new AssertionTab("all", "全部断言", "团队可见的所有页面、接口和业务断言"),
                new AssertionTab("mine", "我的断言", "当前用户创建或维护的断言"),
                new AssertionTab("shared", "共享断言", "已共享给 DSL 和场景复用的断言")
        );
    }

    private List<AssertionMetric> metrics() {
        int sharedCount = 0;
        int referenceTotal = 0;
        for (AssertionRule rule : rules.values()) {
            if (rule.isShared()) {
                sharedCount++;
            }
            referenceTotal += rule.getReferenceCount();
        }
        return Arrays.asList(
                new AssertionMetric("断言总数", String.valueOf(rules.size()), "页面、接口和业务断言", "blue"),
                new AssertionMetric("共享断言", String.valueOf(sharedCount), "可在 DSL 和场景中引用", "green"),
                new AssertionMetric("引用次数", String.valueOf(referenceTotal), "删除前需检查影响", "orange"),
                new AssertionMetric("校验通过", String.valueOf(validatedCount()), "表达式可执行", "cyan")
        );
    }

    private int validatedCount() {
        int count = 0;
        for (AssertionRule rule : rules.values()) {
            if ("passed".equals(rule.getValidationStatus())) {
                count++;
            }
        }
        return count;
    }

    private List<AssertionTypeOption> typeOptions() {
        return Arrays.asList(
                new AssertionTypeOption("page_title", "页面标题", "校验 page.title 或浏览器标题"),
                new AssertionTypeOption("element_exist", "元素存在", "校验 selector 或 locator 是否可见"),
                new AssertionTypeOption("text_contains", "文本包含", "校验页面或元素文案"),
                new AssertionTypeOption("status_code", "状态码", "校验接口响应状态码"),
                new AssertionTypeOption("response_json", "响应 JSON", "校验接口 JSON 字段")
        );
    }

    private List<AssertionReference> referenceSamples(String id, int total) {
        if (total == 0) {
            return new ArrayList<AssertionReference>();
        }
        List<AssertionReference> references = new ArrayList<AssertionReference>();
        references.add(new AssertionReference("dsl", "dsl_rec_901", "登录流程 DSL", "steps[4].target"));
        references.add(new AssertionReference("scenario", "scn_login_smoke", "登录冒烟场景", "node_assert.config.assertionName"));
        references.add(new AssertionReference("execution", "task_login_regression", "登录回归任务", "runtime.assertions"));
        return references;
    }

    private String preview(String type, String expected, String expression, String selector, String responsePath) {
        return "assertion: " + defaultText(type, "page_title") + "\n"
                + "expected: " + defaultText(expected, "-") + "\n"
                + "expression: " + defaultText(expression, "-") + "\n"
                + "selector: " + defaultText(selector, "-") + "\n"
                + "responsePath: " + defaultText(responsePath, "-");
    }

    private AssertionRule rule(String id) {
        AssertionRule rule = rules.get(id);
        if (rule == null) {
            throw new IllegalArgumentException("Assertion rule not found: " + id);
        }
        return rule;
    }

    private AssertionRule copyRule(AssertionRule source) {
        AssertionRule copy = new AssertionRule();
        copy.setId(source.getId());
        copy.setName(source.getName());
        copy.setType(source.getType());
        copy.setDescription(source.getDescription());
        copy.setExpression(source.getExpression());
        copy.setExpected(source.getExpected());
        copy.setFailureMessage(source.getFailureMessage());
        copy.setSeverity(source.getSeverity());
        copy.setShared(source.isShared());
        copy.setOwner(source.getOwner());
        copy.setReferenceCount(source.getReferenceCount());
        copy.setStatus(source.getStatus());
        copy.setStatusTone(source.getStatusTone());
        copy.setValidationStatus(source.getValidationStatus());
        copy.setValidationMessage(source.getValidationMessage());
        copy.setPreview(source.getPreview());
        copy.setCreatedAt(source.getCreatedAt());
        copy.setUpdatedAt(source.getUpdatedAt());
        return copy;
    }

    private void validateRuleRequest(AssertionRuleRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("assertion request is required");
        }
        if (isBlank(request.getName())) {
            throw new IllegalArgumentException("name is required");
        }
        if (isBlank(request.getExpression())) {
            throw new IllegalArgumentException("expression is required");
        }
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
