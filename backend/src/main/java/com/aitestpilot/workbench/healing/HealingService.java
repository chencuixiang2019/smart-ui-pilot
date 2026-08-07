package com.aitestpilot.workbench.healing;

import com.aitestpilot.workbench.execution.HealingAnalysisRequest;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HealingService {

    private final Map<String, HealingRecord> records = new LinkedHashMap<String, HealingRecord>();
    private int sequence = 100;
    private int dslVersionSequence = 5;
    private int verifySequence = 3000;

    public HealingService() {
        seed();
    }

    public synchronized HealingCenterSummary summary() {
        List<HealingRecord> list = records();
        return new HealingCenterSummary(tabs(), metrics(), list,
                records.containsKey("heal_search_selector") ? copyRecord(records.get("heal_search_selector")) : (list.isEmpty() ? null : list.get(0)));
    }

    public synchronized List<HealingRecord> records() {
        List<HealingRecord> result = new ArrayList<HealingRecord>();
        for (HealingRecord record : records.values()) {
            result.add(copyRecord(record));
        }
        return result;
    }

    public synchronized HealingRecord get(String id) {
        return copyRecord(record(id));
    }

    public synchronized HealingRecord analyze(HealingAnalysisRequest request) {
        String id = "heal_" + (++sequence);
        HealingRecord record = buildRecord(id,
                defaultText(request == null ? null : request.getExecutionTaskId(), "exec_search_goods"),
                defaultText(request == null ? null : request.getFailedStepId(), "step_search_assert"),
                "搜索商品测试失败",
                "搜索场景",
                "test",
                "analyzed",
                "not_started");
        records.put(id, record);
        return copyRecord(record);
    }

    public synchronized HealingRecord apply(String id, HealingApplyRequest request) {
        HealingRecord record = record(id);
        String suggestionId = defaultText(request == null ? null : request.getSuggestionId(), firstSuggestionId(record));
        record.setAppliedSuggestionId(suggestionId);
        record.setCreatedDslVersion(nextDslVersion());
        record.setStatus("applied");
        record.setStatusTone("ok");
        record.setVerifyStatus("not_started");
        record.setVerifyStatusTone("warn");
        record.setUpdatedAt(now());
        markSuggestion(record, suggestionId, "applied", "ok");
        return copyRecord(record);
    }

    public synchronized HealingRecord autoRepair(String id, HealingAutoRepairRequest request) {
        HealingRecord record = record(id);
        int minConfidence = request == null || request.getMinConfidence() <= 0 ? 85 : request.getMinConfidence();
        HealingSuggestion candidate = highestAutoSuggestion(record);
        if (candidate == null || candidate.getConfidence() < minConfidence) {
            record.setStatus("analyzed");
            record.setStatusTone("warn");
            record.setVerifyStatus("blocked");
            record.setVerifyStatusTone("bad");
            record.setUpdatedAt(now());
            return copyRecord(record);
        }
        record.setAppliedSuggestionId(candidate.getId());
        record.setCreatedDslVersion(nextDslVersion());
        record.setStatus("auto_repaired");
        record.setStatusTone("ok");
        record.setVerifyStatus(request != null && request.isAutoVerify() ? "queued" : "not_started");
        record.setVerifyStatusTone(request != null && request.isAutoVerify() ? "run" : "warn");
        record.setUpdatedAt(now());
        markSuggestion(record, candidate.getId(), "auto_repaired", "ok");
        return copyRecord(record);
    }

    public synchronized HealingRecord verify(String id, HealingVerifyRequest request) {
        HealingRecord record = record(id);
        record.setStatus("verified");
        record.setStatusTone("ok");
        record.setVerifyStatus("passed");
        record.setVerifyStatusTone("ok");
        record.setVerifyExecutionTaskId("exec_healing_verify_" + (++verifySequence));
        if (isBlank(record.getCreatedDslVersion())) {
            record.setCreatedDslVersion(nextDslVersion());
        }
        record.setUpdatedAt(now());
        return copyRecord(record);
    }

    private void seed() {
        HealingRecord search = buildRecord("heal_search_selector", "exec_search_goods", "step_search_assert",
                "搜索商品测试失败", "搜索场景", "test", "analyzed", "not_started");
        records.put(search.getId(), search);

        HealingRecord login = buildRecord("heal_login_wait", "exec_login_regression", "step_login_wait",
                "登录回归测试等待超时", "用户登录场景", "test", "applied", "queued");
        login.setFailureType("wait_timeout");
        login.setFailureTypeLabel("等待超时");
        login.setConfidence(82);
        login.setCreatedDslVersion("dsl_fix_v4");
        login.setAppliedSuggestionId("sug_wait_visible");
        login.setAiReason("登录按钮渲染受灰度开关影响，建议等待按钮可见并增加网络空闲判断。");
        records.put(login.getId(), login);

        HealingRecord history = buildRecord("heal_order_verified", "exec_order_checkout", "step_pay_assert",
                "下单流程测试已修复", "下单场景", "test", "verified", "passed");
        history.setCreatedDslVersion("dsl_fix_v3");
        history.setVerifyExecutionTaskId("exec_healing_verify_2888");
        history.setHistorySummary("历史自动修复 18 次，验证通过 12 次。");
        records.put(history.getId(), history);
    }

    private HealingRecord buildRecord(String id, String executionTaskId, String failedStepId, String taskName,
                                      String scenarioName, String envName, String status, String verifyStatus) {
        HealingRecord record = new HealingRecord();
        record.setId(id);
        record.setExecutionTaskId(executionTaskId);
        record.setFailedStepId(failedStepId);
        record.setTaskName(taskName);
        record.setScenarioName(scenarioName);
        record.setEnvName(envName);
        record.setFailureTime("2026-06-18 10:30:25");
        record.setFailureType("selector_missing");
        record.setFailureTypeLabel("元素定位失败");
        record.setFailureSummary("搜索结果断言失败：页面返回空列表，疑似 selector 或测试数据失效。");
        record.setStatus(status);
        record.setStatusTone(statusTone(status));
        record.setAiReason("AI 判断 selector #user_name 已失效，页面 DOM 中新增 input id=\"username\" name=\"username\"，建议改用 input[name=\"username\"] 并保留 #username 作为备选定位器。");
        record.setConfidence(90);
        record.setImpactScope("影响 2 个 DSL / 1 个场景");
        record.setOldSelector("#user_name");
        record.setRecommendedSelector("input[name=\"username\"]");
        record.setScreenshot("login-page-failure");
        record.setDomDiff(domDiff());
        record.setSuggestions(suggestions());
        record.setVerifyStatus(verifyStatus);
        record.setVerifyStatusTone(verifyStatusTone(verifyStatus));
        record.setVerifyExecutionTaskId("");
        record.setCreatedDslVersion("");
        record.setAppliedSuggestionId("");
        record.setHistorySummary("历史自动修复 18 次，验证通过 12 次。");
        record.setUpdatedAt(now());
        return record;
    }

    private List<HealingTab> tabs() {
        return Arrays.asList(
                new HealingTab("analysis", "失败分析", "查看失败截图、DOM 快照和 AI 原因"),
                new HealingTab("suggestions", "修复建议", "选择高置信度建议应用到新 DSL 版本"),
                new HealingTab("history", "修复历史", "追踪已应用建议和验证执行结果")
        );
    }

    private List<HealingMetric> metrics() {
        int analyzed = 0;
        int applied = 0;
        int verified = 0;
        int totalConfidence = 0;
        for (HealingRecord record : records.values()) {
            if ("analyzed".equals(record.getStatus())) {
                analyzed++;
            }
            if ("applied".equals(record.getStatus()) || "auto_repaired".equals(record.getStatus())) {
                applied++;
            }
            if ("verified".equals(record.getStatus())) {
                verified++;
            }
            totalConfidence += record.getConfidence();
        }
        int avgConfidence = records.isEmpty() ? 0 : Math.round(totalConfidence / (float) records.size());
        return Arrays.asList(
                new HealingMetric("待处理", String.valueOf(analyzed), "需要人工采纳或自动修复", "red"),
                new HealingMetric("已应用", String.valueOf(applied), "已创建修复 DSL 版本", "blue"),
                new HealingMetric("验证通过", String.valueOf(verified), "修复后执行通过", "green"),
                new HealingMetric("平均置信度", avgConfidence + "%", "AI 失败分析可信度", "cyan")
        );
    }

    private List<HealingSuggestion> suggestions() {
        return Arrays.asList(
                new HealingSuggestion("sug_selector_primary", "替换主 selector",
                        "将 #user_name 替换为 input[name=\"username\"]，并创建 DSL 修复版本。",
                        90, true, "#user_name", "input[name=\"username\"]", "replace_selector", "pending", "ok"),
                new HealingSuggestion("sug_selector_fallback", "增加备用定位器",
                        "保留 #username 作为备用定位器，提升后续页面小改版的稳定性。",
                        84, true, "#user_name", "#username", "add_fallback_selector", "pending", "warn"),
                new HealingSuggestion("sug_wait_visible", "等待元素可见",
                        "输入前等待用户名输入框可见，降低页面异步加载导致的失败。",
                        76, false, "#user_name", "locator.waitFor({ state: 'visible' })", "add_wait", "pending", "warn")
        );
    }

    private String domDiff() {
        return "<form id=\"loginForm\">\n"
                + "  <label>用户名</label>\n"
                + "- <input id=\"user_name\" type=\"text\" />\n"
                + "+ <input id=\"username\" name=\"username\" type=\"text\" />\n"
                + "  <label>密码</label>\n"
                + "  <input id=\"password\" type=\"password\" />\n"
                + "  <button id=\"loginBtn\">登录</button>\n"
                + "</form>";
    }

    private HealingRecord record(String id) {
        HealingRecord record = records.get(id);
        if (record == null) {
            throw new IllegalArgumentException("Healing record not found: " + id);
        }
        return record;
    }

    private HealingRecord copyRecord(HealingRecord source) {
        HealingRecord copy = new HealingRecord();
        copy.setId(source.getId());
        copy.setHealingRecordId(source.getHealingRecordId());
        copy.setExecutionTaskId(source.getExecutionTaskId());
        copy.setFailedStepId(source.getFailedStepId());
        copy.setTaskName(source.getTaskName());
        copy.setScenarioName(source.getScenarioName());
        copy.setEnvName(source.getEnvName());
        copy.setFailureTime(source.getFailureTime());
        copy.setFailureType(source.getFailureType());
        copy.setFailureTypeLabel(source.getFailureTypeLabel());
        copy.setFailureSummary(source.getFailureSummary());
        copy.setStatus(source.getStatus());
        copy.setStatusTone(source.getStatusTone());
        copy.setAiReason(source.getAiReason());
        copy.setConfidence(source.getConfidence());
        copy.setImpactScope(source.getImpactScope());
        copy.setOldSelector(source.getOldSelector());
        copy.setRecommendedSelector(source.getRecommendedSelector());
        copy.setScreenshot(source.getScreenshot());
        copy.setDomDiff(source.getDomDiff());
        copy.setSuggestions(new ArrayList<HealingSuggestion>(source.getSuggestions()));
        copy.setVerifyStatus(source.getVerifyStatus());
        copy.setVerifyStatusTone(source.getVerifyStatusTone());
        copy.setVerifyExecutionTaskId(source.getVerifyExecutionTaskId());
        copy.setCreatedDslVersion(source.getCreatedDslVersion());
        copy.setAppliedSuggestionId(source.getAppliedSuggestionId());
        copy.setHistorySummary(source.getHistorySummary());
        copy.setUpdatedAt(source.getUpdatedAt());
        return copy;
    }

    private HealingSuggestion highestAutoSuggestion(HealingRecord record) {
        HealingSuggestion result = null;
        for (HealingSuggestion suggestion : record.getSuggestions()) {
            if (!suggestion.isAutoApplicable()) {
                continue;
            }
            if (result == null || suggestion.getConfidence() > result.getConfidence()) {
                result = suggestion;
            }
        }
        return result;
    }

    private void markSuggestion(HealingRecord record, String suggestionId, String status, String tone) {
        for (HealingSuggestion suggestion : record.getSuggestions()) {
            if (suggestion.getId().equals(suggestionId)) {
                suggestion.setStatus(status);
                suggestion.setStatusTone(tone);
            }
        }
    }

    private String firstSuggestionId(HealingRecord record) {
        return record.getSuggestions().isEmpty() ? "" : record.getSuggestions().get(0).getId();
    }

    private String nextDslVersion() {
        return "dsl_fix_v" + (++dslVersionSequence);
    }

    private String statusTone(String status) {
        if ("verified".equals(status) || "applied".equals(status) || "auto_repaired".equals(status)) {
            return "ok";
        }
        if ("analyzed".equals(status)) {
            return "warn";
        }
        return "gray";
    }

    private String verifyStatusTone(String status) {
        if ("passed".equals(status)) {
            return "ok";
        }
        if ("queued".equals(status)) {
            return "run";
        }
        if ("blocked".equals(status) || "failed".equals(status)) {
            return "bad";
        }
        return "warn";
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
