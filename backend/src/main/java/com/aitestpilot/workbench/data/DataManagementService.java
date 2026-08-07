package com.aitestpilot.workbench.data;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DataManagementService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Map<String, TestApplication> applications = new LinkedHashMap<String, TestApplication>();
    private final Map<String, ExecutionEnvironment> executionEnvironments = new LinkedHashMap<String, ExecutionEnvironment>();
    private final Map<String, TestAccount> accounts = new LinkedHashMap<String, TestAccount>();
    private final Map<String, String> accountSecrets = new LinkedHashMap<String, String>();
    private final Map<String, EnvironmentVariable> variables = new LinkedHashMap<String, EnvironmentVariable>();
    private final Map<String, String> variableSecrets = new LinkedHashMap<String, String>();
    private final Map<String, TestDataset> datasets = new LinkedHashMap<String, TestDataset>();
    private final Map<String, MockRule> mockRules = new LinkedHashMap<String, MockRule>();
    private final List<DataAuditLog> auditLogs = new ArrayList<DataAuditLog>();
    private int applicationCounter = 100;
    private int environmentCounter = 100;
    private int accountCounter = 100;
    private int variableCounter = 100;
    private int datasetCounter = 100;
    private int mockRuleCounter = 100;
    private int auditCounter = 1000;

    public DataManagementService() {
        seed();
    }

    public synchronized DataManagementSummary summary() {
        return new DataManagementSummary(
                tabs(),
                metrics(),
                applications(),
                executionEnvironments(),
                accounts(),
                environmentVariables("env_test"),
                datasets(),
                mockRules(),
                aiGenerationPresets(),
                auditLogs()
        );
    }

    public synchronized List<TestAccount> accounts() {
        return copyAccounts(new ArrayList<TestAccount>(accounts.values()));
    }

    public synchronized List<TestApplication> applications() {
        return copyApplications(new ArrayList<TestApplication>(applications.values()));
    }

    public synchronized TestApplication createApplication(TestApplicationRequest request) {
        requireText(request == null ? null : request.getValue(), "application value is required");
        requireText(request == null ? null : request.getLabel(), "application label is required");
        String id = "app_" + (++applicationCounter);
        TestApplication application = new TestApplication();
        application.setId(id);
        application.setValue(request.getValue().trim());
        application.setLabel(request.getLabel().trim());
        application.setOwner(defaultValue(request.getOwner(), "QA Lead"));
        application.setDescription(defaultValue(request.getDescription(), ""));
        application.setStatus(defaultValue(request.getStatus(), "enabled"));
        application.setStatusTone(statusTone(application.getStatus()));
        application.setUpdatedAt(now());
        putFirst(applications, id, application);
        return copyApplication(application);
    }

    public synchronized TestApplication updateApplication(String id, TestApplicationRequest request) {
        TestApplication application = application(id);
        requireText(request == null ? null : request.getValue(), "application value is required");
        requireText(request == null ? null : request.getLabel(), "application label is required");
        application.setValue(request.getValue().trim());
        application.setLabel(request.getLabel().trim());
        application.setOwner(defaultValue(request.getOwner(), "QA Lead"));
        application.setDescription(defaultValue(request.getDescription(), ""));
        application.setStatus(defaultValue(request.getStatus(), "enabled"));
        application.setStatusTone(statusTone(application.getStatus()));
        application.setUpdatedAt(now());
        return copyApplication(application);
    }

    public synchronized boolean deleteApplication(String id) {
        application(id);
        applications.remove(id);
        return true;
    }

    public synchronized List<ExecutionEnvironment> executionEnvironments() {
        return copyEnvironments(new ArrayList<ExecutionEnvironment>(executionEnvironments.values()));
    }

    public synchronized ExecutionEnvironment createExecutionEnvironment(ExecutionEnvironmentRequest request) {
        requireText(request == null ? null : request.getValue(), "environment value is required");
        requireText(request == null ? null : request.getLabel(), "environment label is required");
        String id = "env_" + (++environmentCounter);
        ExecutionEnvironment environment = new ExecutionEnvironment();
        environment.setId(id);
        environment.setValue(request.getValue().trim());
        environment.setLabel(request.getLabel().trim());
        environment.setBaseUrl(defaultValue(request.getBaseUrl(), ""));
        environment.setDescription(defaultValue(request.getDescription(), ""));
        environment.setStatus(defaultValue(request.getStatus(), "enabled"));
        environment.setStatusTone(statusTone(environment.getStatus()));
        environment.setUpdatedAt(now());
        putFirst(executionEnvironments, id, environment);
        return copyEnvironment(environment);
    }

    public synchronized ExecutionEnvironment updateExecutionEnvironment(String id, ExecutionEnvironmentRequest request) {
        ExecutionEnvironment environment = executionEnvironment(id);
        requireText(request == null ? null : request.getValue(), "environment value is required");
        requireText(request == null ? null : request.getLabel(), "environment label is required");
        environment.setValue(request.getValue().trim());
        environment.setLabel(request.getLabel().trim());
        environment.setBaseUrl(defaultValue(request.getBaseUrl(), ""));
        environment.setDescription(defaultValue(request.getDescription(), ""));
        environment.setStatus(defaultValue(request.getStatus(), "enabled"));
        environment.setStatusTone(statusTone(environment.getStatus()));
        environment.setUpdatedAt(now());
        return copyEnvironment(environment);
    }

    public synchronized boolean deleteExecutionEnvironment(String id) {
        executionEnvironment(id);
        executionEnvironments.remove(id);
        return true;
    }

    public synchronized String applicationLabel(String value) {
        for (TestApplication application : applications.values()) {
            if (application.getValue().equals(value)) {
                return application.getLabel();
            }
        }
        return value;
    }

    public synchronized String environmentLabel(String value) {
        for (ExecutionEnvironment environment : executionEnvironments.values()) {
            if (environment.getValue().equals(value)) {
                return environment.getLabel();
            }
        }
        return value;
    }

    public synchronized boolean isApplicationEnabled(String value) {
        for (TestApplication application : applications.values()) {
            if (application.getValue().equals(value)) {
                return "enabled".equals(application.getStatus());
            }
        }
        return false;
    }

    public synchronized boolean isEnvironmentEnabled(String value) {
        for (ExecutionEnvironment environment : executionEnvironments.values()) {
            if (environment.getValue().equals(value)) {
                return "enabled".equals(environment.getStatus());
            }
        }
        return false;
    }

    public synchronized TestAccount createAccount(TestAccountRequest request) {
        requireText(request == null ? null : request.getUsername(), "username is required");
        String id = "acc_" + (++accountCounter);
        TestAccount account = new TestAccount();
        account.setId(id);
        account.setUsername(request.getUsername().trim());
        account.setPasswordMasked("******");
        account.setRole(defaultValue(request.getRole(), "普通用户"));
        account.setTags(defaultValue(request.getTags(), "buyer"));
        account.setStatus(defaultValue(request.getStatus(), "enabled"));
        account.setStatusTone("enabled".equals(account.getStatus()) ? "ok" : "bad");
        account.setEncrypted(true);
        account.setUpdatedAt(now());
        accounts.put(id, account);
        accountSecrets.put(id, defaultValue(request.getPassword(), "******"));
        return copyAccount(account);
    }

    public synchronized SecretRevealResult revealAccount(String id, SecretRevealRequest request) {
        TestAccount account = account(id);
        String secret = accountSecrets.get(id);
        DataAuditLog auditLog = audit("secret_reveal", id, "test_account", reason(request), "QA Lead");
        return new SecretRevealResult(secret, auditLog.getId(), visibleUntil());
    }

    public synchronized List<EnvironmentVariable> environmentVariables(String envId) {
        return copyVariables(new ArrayList<EnvironmentVariable>(variables.values()));
    }

    public synchronized EnvironmentVariable createEnvironmentVariable(String envId, EnvironmentVariableRequest request) {
        requireText(request == null ? null : request.getKey(), "key is required");
        String id = "var_" + (++variableCounter);
        EnvironmentVariable variable = new EnvironmentVariable();
        variable.setId(id);
        variable.setEnvironmentId(envId);
        variable.setKey(request.getKey().trim());
        variable.setType(defaultValue(request.getType(), "string"));
        variable.setSecret(request.isSecret());
        variable.setValue(request.isSecret() ? "******" : defaultValue(request.getValue(), ""));
        variable.setStatus(defaultValue(request.getStatus(), "enabled"));
        variable.setStatusTone("enabled".equals(variable.getStatus()) ? "ok" : "warn");
        variable.setUpdatedAt(now());
        variables.put(id, variable);
        variableSecrets.put(id, defaultValue(request.getValue(), ""));
        return copyVariable(variable);
    }

    public synchronized SecretRevealResult revealEnvironmentVariable(String envId, String variableId,
                                                                    SecretRevealRequest request) {
        EnvironmentVariable variable = variable(variableId);
        if (!envId.equals(variable.getEnvironmentId()) && !"all".equals(variable.getEnvironmentId())) {
            throw new IllegalArgumentException("Variable " + variableId + " does not belong to " + envId);
        }
        DataAuditLog auditLog = audit("secret_reveal", variableId, "environment_variable", reason(request), "QA Lead");
        return new SecretRevealResult(variableSecrets.get(variableId), auditLog.getId(), visibleUntil());
    }

    public synchronized String resolveEnvironmentVariable(String envId, String key) {
        EnvironmentVariable fallback = null;
        for (EnvironmentVariable variable : variables.values()) {
            if (!variable.getKey().equals(key) || !"enabled".equals(variable.getStatus())) {
                continue;
            }
            if (envId.equals(variable.getEnvironmentId())) {
                return variableSecrets.get(variable.getId());
            }
            if ("all".equals(variable.getEnvironmentId())) {
                fallback = variable;
            }
        }
        if (fallback != null) {
            return variableSecrets.get(fallback.getId());
        }
        throw new IllegalArgumentException("Environment variable not found: " + key);
    }

    public synchronized String resolveTestAccount(String accountId, String field) {
        TestAccount account = account(accountId);
        if ("password".equals(field)) {
            return accountSecrets.get(accountId);
        }
        if ("role".equals(field)) {
            return account.getRole();
        }
        if ("tags".equals(field)) {
            return account.getTags();
        }
        return account.getUsername();
    }

    public synchronized String resolveDatasetValue(String datasetId, String field) {
        TestDataset dataset = dataset(datasetId);
        if (dataset.getPreviewRecords() == null || dataset.getPreviewRecords().isEmpty()) {
            throw new IllegalArgumentException("Dataset has no records: " + datasetId);
        }
        Object value = dataset.getPreviewRecords().get(0).get(field);
        if (value == null) {
            throw new IllegalArgumentException("Dataset field not found: " + field);
        }
        return String.valueOf(value);
    }

    public synchronized List<TestDataset> datasets() {
        return copyDatasets(new ArrayList<TestDataset>(datasets.values()));
    }

    public synchronized TestDataset createDataset(TestDatasetRequest request) {
        requireText(request == null ? null : request.getName(), "dataset name is required");
        String id = "ds_" + (++datasetCounter);
        TestDataset dataset = new TestDataset();
        dataset.setId(id);
        dataset.setName(request.getName().trim());
        dataset.setType(defaultValue(request.getType(), "用户数据"));
        dataset.setOwner(defaultValue(request.getOwner(), "QA Lead"));
        dataset.setStatus(defaultValue(request.getStatus(), "draft"));
        dataset.setStatusTone("enabled".equals(dataset.getStatus()) ? "ok" : "warn");
        dataset.setReference("0 个引用");
        dataset.setRecordCount(0);
        dataset.setUpdatedAt(now());
        dataset.setPreviewRecords(new ArrayList<Map<String, Object>>());
        datasets.put(id, dataset);
        return copyDataset(dataset);
    }

    public synchronized TestDataset importDatasetRecords(String id, DatasetImportRequest request) {
        TestDataset dataset = dataset(id);
        List<Map<String, Object>> records = request == null || request.getRecords() == null
                ? new ArrayList<Map<String, Object>>() : request.getRecords();
        dataset.getPreviewRecords().addAll(copyRecords(records));
        dataset.setRecordCount(dataset.getRecordCount() + records.size());
        dataset.setImportStatus("imported");
        dataset.setStatus("enabled");
        dataset.setStatusTone("ok");
        dataset.setUpdatedAt(now());
        return copyDataset(dataset);
    }

    public synchronized TestDataset generateAiDatasetRecords(String id, AiDataGenerationRequest request) {
        TestDataset dataset = dataset(id);
        int count = Math.max(1, request == null ? 10 : request.getGenerateCount());
        List<Map<String, Object>> generated = new ArrayList<Map<String, Object>>();
        for (int index = 1; index <= count; index++) {
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("username", "ai_user_" + String.format("%03d", index));
            row.put("password", "AiStrong" + index + "!");
            row.put("role", index % 3 == 0 ? "vip" : "buyer");
            row.put("caseType", request == null ? "normal_boundary" : defaultValue(request.getDataType(), "normal_boundary"));
            generated.add(row);
        }
        dataset.getPreviewRecords().addAll(generated);
        dataset.setRecordCount(dataset.getRecordCount() + count);
        dataset.setGeneratedCount(count);
        dataset.setAiStatus("generated");
        dataset.setImportStatus("ai_generated");
        dataset.setStatus("enabled");
        dataset.setStatusTone("ok");
        dataset.setUpdatedAt(now());
        return copyDataset(dataset);
    }

    public synchronized List<MockRule> mockRules() {
        return copyMockRules(new ArrayList<MockRule>(mockRules.values()));
    }

    public synchronized MockRule createMockRule(MockRuleRequest request) {
        requireText(request == null ? null : request.getPath(), "mock path is required");
        String id = "mock_" + (++mockRuleCounter);
        MockRule rule = new MockRule();
        rule.setId(id);
        rule.setMethod(defaultValue(request.getMethod(), "GET"));
        rule.setPath(request.getPath().trim());
        rule.setMatchRule(defaultValue(request.getMatchRule(), "always"));
        rule.setResponseCode(request.getResponseCode() == 0 ? 200 : request.getResponseCode());
        rule.setResponseBody(defaultValue(request.getResponseBody(), "{\"success\":true}"));
        rule.setDelayMs(request.getDelayMs());
        rule.setHitCount(0);
        rule.setStatus(defaultValue(request.getStatus(), "enabled"));
        rule.setStatusTone("enabled".equals(rule.getStatus()) ? "ok" : "warn");
        rule.setUpdatedAt(now());
        mockRules.put(id, rule);
        return copyMockRule(rule);
    }

    public synchronized List<DataAuditLog> auditLogs() {
        return new ArrayList<DataAuditLog>(auditLogs);
    }

    private void seed() {
        addApplication("app_001", "app_001", "电商系统", "核心交易链路", "enabled");
        addApplication("app_member", "app_member", "会员系统", "会员资料和权益链路", "enabled");
        addApplication("app_admin", "app_admin", "后台系统", "运营后台链路", "enabled");

        addExecutionEnvironment("env_test", "env_test", "test", "https://test.shop.com", "测试环境", "enabled");
        addExecutionEnvironment("env_staging", "env_staging", "staging", "https://staging.shop.com", "预发环境", "enabled");
        addExecutionEnvironment("env_prod", "env_prod", "prod", "https://shop.com", "生产只读巡检", "enabled");

        addAccount("acc_admin", "admin", "123456", "管理员", "admin", "enabled");
        addAccount("acc_test01", "test01", "abc123", "普通用户", "buyer", "enabled");
        addAccount("acc_test02", "test02", "abc123", "普通用户", "guest", "enabled");
        addAccount("acc_user01", "user01", "111111", "普通用户", "vip", "enabled");
        addAccount("acc_user02", "user02", "222222", "普通用户", "buyer", "disabled");

        addVariable("var_baseUrl", "env_test", "baseUrl", "http://test.shop.com", "url", false, "enabled");
        addVariable("var_apiUrl", "env_test", "apiUrl", "https://api.test.shop.com", "url", false, "enabled");
        addVariable("var_timeout", "all", "timeout", "30000", "number", false, "enabled");
        addVariable("var_token", "env_staging", "token", "staging-token-2026", "string", true, "rotation_due");

        addDataset("ds_login", "loginData", "用户数据", 120, "5 个 DSL", "enabled");
        addDataset("ds_order", "orderData", "订单数据", 80, "3 个场景", "enabled");
        addDataset("ds_edge", "edgeCaseData", "边界数据", 42, "2 个 DSL", "reviewing");

        addMockRule("mock_order_create", "POST", "/api/order/create", "body.sku exists", 200, "{\"orderId\":\"MOCK_ORDER\"}", 120, 89, "enabled");
        addMockRule("mock_pay_status", "GET", "/api/pay/status", "query.orderId exists", 500, "{\"message\":\"pay timeout\"}", 300, 12, "scenario");
    }

    private void addAccount(String id, String username, String secret, String role, String tags, String status) {
        TestAccount account = new TestAccount();
        account.setId(id);
        account.setUsername(username);
        account.setPasswordMasked("******");
        account.setRole(role);
        account.setTags(tags);
        account.setStatus(status);
        account.setStatusTone("enabled".equals(status) ? "ok" : "bad");
        account.setEncrypted(true);
        account.setUpdatedAt("2026-07-03 09:00:00");
        accounts.put(id, account);
        accountSecrets.put(id, secret);
    }

    private void addApplication(String id, String value, String label, String description, String status) {
        TestApplication application = new TestApplication();
        application.setId(id);
        application.setValue(value);
        application.setLabel(label);
        application.setOwner("QA Lead");
        application.setDescription(description);
        application.setStatus(status);
        application.setStatusTone(statusTone(status));
        application.setUpdatedAt("2026-07-03 09:00:00");
        applications.put(id, application);
    }

    private void addExecutionEnvironment(String id, String value, String label, String baseUrl,
                                         String description, String status) {
        ExecutionEnvironment environment = new ExecutionEnvironment();
        environment.setId(id);
        environment.setValue(value);
        environment.setLabel(label);
        environment.setBaseUrl(baseUrl);
        environment.setDescription(description);
        environment.setStatus(status);
        environment.setStatusTone(statusTone(status));
        environment.setUpdatedAt("2026-07-03 09:00:00");
        executionEnvironments.put(id, environment);
    }

    private void addVariable(String id, String envId, String key, String value, String type, boolean secret, String status) {
        EnvironmentVariable variable = new EnvironmentVariable();
        variable.setId(id);
        variable.setEnvironmentId(envId);
        variable.setKey(key);
        variable.setValue(secret ? "******" : value);
        variable.setType(type);
        variable.setSecret(secret);
        variable.setStatus(status);
        variable.setStatusTone("enabled".equals(status) ? "ok" : "warn");
        variable.setUpdatedAt("2026-07-03 09:00:00");
        variables.put(id, variable);
        variableSecrets.put(id, value);
    }

    private void addDataset(String id, String name, String type, int count, String reference, String status) {
        TestDataset dataset = new TestDataset();
        dataset.setId(id);
        dataset.setName(name);
        dataset.setType(type);
        dataset.setRecordCount(count);
        dataset.setReference(reference);
        dataset.setOwner("QA Lead");
        dataset.setStatus(status);
        dataset.setStatusTone("enabled".equals(status) ? "ok" : "warn");
        dataset.setUpdatedAt("2026-07-03 09:00:00");
        dataset.setPreviewRecords(seedRecords(name));
        datasets.put(id, dataset);
    }

    private void addMockRule(String id, String method, String path, String matchRule, int responseCode,
                             String responseBody, int delayMs, int hitCount, String status) {
        MockRule rule = new MockRule();
        rule.setId(id);
        rule.setMethod(method);
        rule.setPath(path);
        rule.setMatchRule(matchRule);
        rule.setResponseCode(responseCode);
        rule.setResponseBody(responseBody);
        rule.setDelayMs(delayMs);
        rule.setHitCount(hitCount);
        rule.setStatus(status);
        rule.setStatusTone("enabled".equals(status) ? "ok" : "warn");
        rule.setUpdatedAt("2026-07-03 09:00:00");
        mockRules.put(id, rule);
    }

    private List<DataTab> tabs() {
        return Arrays.asList(
                new DataTab("applications", "被测应用", "维护录制和执行可选择的应用"),
                new DataTab("environments", "执行环境", "维护 test、staging、prod 等执行环境"),
                new DataTab("accounts", "账号池", "集中维护测试账号"),
                new DataTab("variables", "环境变量", "按环境维护运行变量"),
                new DataTab("scriptVariables", "脚本变量", "按录制脚本维护变量定义、环境绑定和执行预检"),
                new DataTab("datasets", "数据集", "导入与生成测试数据"),
                new DataTab("mock", "Mock 数据", "接口模拟与异常场景"),
                new DataTab("ai", "AI 数据生成", "按字段描述生成数据")
        );
    }

    private List<DataMetric> metrics() {
        return Arrays.asList(
                new DataMetric("被测应用", String.valueOf(applications.size()), "录制和执行共用", "blue"),
                new DataMetric("执行环境", String.valueOf(executionEnvironments.size()), "环境变量归属", "green"),
                new DataMetric("账号数", String.valueOf(accounts.size()), "可分配给录制和执行", "blue"),
                new DataMetric("环境变量", String.valueOf(variables.size()), "含敏感变量", "green"),
                new DataMetric("数据集", String.valueOf(datasets.size()), "账号、订单、边界", "cyan"),
                new DataMetric("Mock 规则", String.valueOf(mockRules.size()), "正常与异常响应", "orange"),
                new DataMetric("审计记录", String.valueOf(auditLogs.size()), "敏感值查看", "red")
        );
    }

    private List<AiGenerationPreset> aiGenerationPresets() {
        return Arrays.asList(
                new AiGenerationPreset("ds_login", "电商用户账号", 50, "normal_boundary",
                        "username: 6-12 位字母数字；password: 强密码；role: buyer/vip/guest；phone: 中国手机号。"),
                new AiGenerationPreset("ds_order", "订单数据", 30, "normal",
                        "sku、quantity、coupon、address、paymentStatus 覆盖主链路。")
        );
    }

    private List<Map<String, Object>> seedRecords(String name) {
        List<Map<String, Object>> records = new ArrayList<Map<String, Object>>();
        Map<String, Object> first = new LinkedHashMap<String, Object>();
        first.put("name", name + "_sample_1");
        first.put("status", "enabled");
        first.put("role", "buyer");
        records.add(first);
        Map<String, Object> second = new LinkedHashMap<String, Object>();
        second.put("name", name + "_sample_2");
        second.put("status", "enabled");
        second.put("role", "vip");
        records.add(second);
        return records;
    }

    private DataAuditLog audit(String action, String targetId, String targetType, String reason, String operator) {
        DataAuditLog log = new DataAuditLog();
        log.setId("audit_" + (++auditCounter));
        log.setAction(action);
        log.setTargetId(targetId);
        log.setTargetType(targetType);
        log.setReason(reason);
        log.setOperator(operator);
        log.setCreatedAt(now());
        auditLogs.add(0, log);
        return log;
    }

    private TestAccount account(String id) {
        TestAccount account = accounts.get(id);
        if (account == null) {
            throw new IllegalArgumentException("Account " + id + " not found");
        }
        return account;
    }

    private TestApplication application(String id) {
        TestApplication application = applications.get(id);
        if (application == null) {
            throw new IllegalArgumentException("Application " + id + " not found");
        }
        return application;
    }

    private ExecutionEnvironment executionEnvironment(String id) {
        ExecutionEnvironment environment = executionEnvironments.get(id);
        if (environment == null) {
            throw new IllegalArgumentException("Environment " + id + " not found");
        }
        return environment;
    }

    private EnvironmentVariable variable(String id) {
        EnvironmentVariable variable = variables.get(id);
        if (variable == null) {
            throw new IllegalArgumentException("Variable " + id + " not found");
        }
        return variable;
    }

    private TestDataset dataset(String id) {
        TestDataset dataset = datasets.get(id);
        if (dataset == null) {
            throw new IllegalArgumentException("Dataset " + id + " not found");
        }
        return dataset;
    }

    private List<TestAccount> copyAccounts(List<TestAccount> source) {
        List<TestAccount> result = new ArrayList<TestAccount>();
        for (TestAccount account : source) {
            result.add(copyAccount(account));
        }
        return result;
    }

    private TestAccount copyAccount(TestAccount source) {
        TestAccount copy = new TestAccount();
        copy.setId(source.getId());
        copy.setUsername(source.getUsername());
        copy.setPasswordMasked(source.getPasswordMasked());
        copy.setRole(source.getRole());
        copy.setTags(source.getTags());
        copy.setStatus(source.getStatus());
        copy.setStatusTone(source.getStatusTone());
        copy.setEncrypted(source.isEncrypted());
        copy.setUpdatedAt(source.getUpdatedAt());
        return copy;
    }

    private List<TestApplication> copyApplications(List<TestApplication> source) {
        List<TestApplication> result = new ArrayList<TestApplication>();
        for (TestApplication application : source) {
            result.add(copyApplication(application));
        }
        return result;
    }

    private TestApplication copyApplication(TestApplication source) {
        TestApplication copy = new TestApplication();
        copy.setId(source.getId());
        copy.setValue(source.getValue());
        copy.setLabel(source.getLabel());
        copy.setOwner(source.getOwner());
        copy.setDescription(source.getDescription());
        copy.setStatus(source.getStatus());
        copy.setStatusTone(source.getStatusTone());
        copy.setUpdatedAt(source.getUpdatedAt());
        return copy;
    }

    private List<ExecutionEnvironment> copyEnvironments(List<ExecutionEnvironment> source) {
        List<ExecutionEnvironment> result = new ArrayList<ExecutionEnvironment>();
        for (ExecutionEnvironment environment : source) {
            result.add(copyEnvironment(environment));
        }
        return result;
    }

    private ExecutionEnvironment copyEnvironment(ExecutionEnvironment source) {
        ExecutionEnvironment copy = new ExecutionEnvironment();
        copy.setId(source.getId());
        copy.setValue(source.getValue());
        copy.setLabel(source.getLabel());
        copy.setBaseUrl(source.getBaseUrl());
        copy.setDescription(source.getDescription());
        copy.setStatus(source.getStatus());
        copy.setStatusTone(source.getStatusTone());
        copy.setUpdatedAt(source.getUpdatedAt());
        return copy;
    }

    private EnvironmentVariable copyVariable(EnvironmentVariable source) {
        EnvironmentVariable copy = new EnvironmentVariable();
        copy.setId(source.getId());
        copy.setEnvironmentId(source.getEnvironmentId());
        copy.setKey(source.getKey());
        copy.setValue(source.getValue());
        copy.setType(source.getType());
        copy.setSecret(source.isSecret());
        copy.setStatus(source.getStatus());
        copy.setStatusTone(source.getStatusTone());
        copy.setUpdatedAt(source.getUpdatedAt());
        return copy;
    }

    private List<EnvironmentVariable> copyVariables(List<EnvironmentVariable> source) {
        List<EnvironmentVariable> result = new ArrayList<EnvironmentVariable>();
        for (EnvironmentVariable variable : source) {
            result.add(copyVariable(variable));
        }
        return result;
    }

    private List<TestDataset> copyDatasets(List<TestDataset> source) {
        List<TestDataset> result = new ArrayList<TestDataset>();
        for (TestDataset dataset : source) {
            result.add(copyDataset(dataset));
        }
        return result;
    }

    private TestDataset copyDataset(TestDataset source) {
        TestDataset copy = new TestDataset();
        copy.setId(source.getId());
        copy.setName(source.getName());
        copy.setType(source.getType());
        copy.setRecordCount(source.getRecordCount());
        copy.setReference(source.getReference());
        copy.setOwner(source.getOwner());
        copy.setStatus(source.getStatus());
        copy.setStatusTone(source.getStatusTone());
        copy.setUpdatedAt(source.getUpdatedAt());
        copy.setImportStatus(source.getImportStatus());
        copy.setAiStatus(source.getAiStatus());
        copy.setGeneratedCount(source.getGeneratedCount());
        copy.setPreviewRecords(copyRecords(source.getPreviewRecords()));
        return copy;
    }

    private List<MockRule> copyMockRules(List<MockRule> source) {
        List<MockRule> result = new ArrayList<MockRule>();
        for (MockRule rule : source) {
            result.add(copyMockRule(rule));
        }
        return result;
    }

    private MockRule copyMockRule(MockRule source) {
        MockRule copy = new MockRule();
        copy.setId(source.getId());
        copy.setMethod(source.getMethod());
        copy.setPath(source.getPath());
        copy.setMatchRule(source.getMatchRule());
        copy.setResponseCode(source.getResponseCode());
        copy.setResponseBody(source.getResponseBody());
        copy.setDelayMs(source.getDelayMs());
        copy.setHitCount(source.getHitCount());
        copy.setStatus(source.getStatus());
        copy.setStatusTone(source.getStatusTone());
        copy.setUpdatedAt(source.getUpdatedAt());
        return copy;
    }

    private List<Map<String, Object>> copyRecords(List<Map<String, Object>> source) {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        if (source == null) {
            return result;
        }
        for (Map<String, Object> row : source) {
            result.add(new LinkedHashMap<String, Object>(row));
        }
        return result;
    }

    private void requireText(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
    }

    private String defaultValue(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    private String statusTone(String status) {
        if ("enabled".equals(status)) {
            return "ok";
        }
        if ("disabled".equals(status)) {
            return "bad";
        }
        return "warn";
    }

    private <T> void putFirst(Map<String, T> target, String id, T item) {
        Map<String, T> reordered = new LinkedHashMap<String, T>();
        reordered.put(id, item);
        reordered.putAll(target);
        target.clear();
        target.putAll(reordered);
    }

    private String reason(SecretRevealRequest request) {
        return defaultValue(request == null ? null : request.getReason(), "未填写原因");
    }

    private String visibleUntil() {
        return LocalDateTime.now().plusMinutes(5).format(FORMATTER);
    }

    private String now() {
        return LocalDateTime.now().format(FORMATTER);
    }
}
