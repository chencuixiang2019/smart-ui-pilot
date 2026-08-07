package com.aitestpilot.workbench.recording;

import com.aitestpilot.workbench.settings.AiProviderConfigService;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ProcessAiVisionRecordingLauncher implements AiVisionRecordingLauncher {

    private final AiProviderConfigService configService;

    public ProcessAiVisionRecordingLauncher(AiProviderConfigService configService) {
        this.configService = configService;
    }

    @Override
    public AiVisionLaunch launch(RecordingSession session) {
        if (isBlank(session.getNaturalLanguageScriptYaml())) {
            return AiVisionLaunch.blocked("AI YAML script is required before starting the Playwright driver");
        }

        File scriptFile = resolveScriptFile(session.getId());
        File logFile = resolveLogFile(session.getId());
        writeScript(scriptFile, buildPythonDriverScript(session));

        List<String> command = buildCommand(scriptFile);
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(resolveProjectRoot());
        builder.environment().put("HTTP_PROXY", "");
        builder.environment().put("HTTPS_PROXY", "");
        builder.environment().put("ALL_PROXY", "");
        builder.environment().putAll(buildAiEnvironment(session));
        builder.redirectErrorStream(true);
        builder.redirectOutput(ProcessBuilder.Redirect.appendTo(logFile));

        try {
            builder.start();
            return AiVisionLaunch.started(
                    printableCommand(command),
                    "AI Playwright driver started",
                    scriptFile.getAbsolutePath(),
                    logFile.getAbsolutePath()
            );
        } catch (IOException error) {
            return AiVisionLaunch.blocked("Unable to launch AI Playwright driver: " + error.getMessage());
        }
    }

    String buildPythonDriverScript(RecordingSession session) {
        StringBuilder builder = new StringBuilder();
        builder.append("import json\n");
        builder.append("import os\n");
        builder.append("import re\n");
        builder.append("import sys\n");
        builder.append("import time\n");
        builder.append("import urllib.request\n");
        builder.append("import urllib.error\n");
        builder.append("from playwright.sync_api import sync_playwright, expect\n\n");
        builder.append("YAML_TEXT = ").append(pythonString(defaultText(session.getNaturalLanguageScriptYaml(), ""))).append("\n");
        builder.append("START_URL = ").append(pythonString(defaultText(session.getStartUrl(), ""))).append("\n");
        builder.append("BROWSER_TYPE = ").append(pythonString(defaultText(session.getBrowserType(), "chromium"))).append("\n\n");

        builder.append("def clean_text(value):\n");
        builder.append("    return (value or '').strip().strip('\\\"\\'')\n\n");

        builder.append("def remove_prefix(value, prefixes):\n");
        builder.append("    lowered = value.lower()\n");
        builder.append("    for prefix in prefixes:\n");
        builder.append("        if lowered.startswith(prefix):\n");
        builder.append("            return value[len(prefix):].strip(' :：')\n");
        builder.append("    return value\n\n");

        builder.append("def split_target_value(value):\n");
        builder.append("    separators = [':', '：']\n");
        builder.append("    indexes = [value.find(item) for item in separators if value.find(item) >= 0]\n");
        builder.append("    if not indexes:\n");
        builder.append("        return clean_text(value), ''\n");
        builder.append("    index = min(indexes)\n");
        builder.append("    return clean_text(value[:index]), clean_text(value[index + 1:])\n\n");

        builder.append("def clean_fill_target(value):\n");
        builder.append("    target = clean_text(value)\n");
        builder.append("    lowered = target.lower()\n");
        builder.append("    for suffix in [' field', ' input', ' textbox', ' 输入框', ' 字段']:\n");
        builder.append("        if lowered.endswith(suffix.lower()):\n");
        builder.append("            return target[:-len(suffix)].strip()\n");
        builder.append("    return target\n\n");

        builder.append("def clean_click_target(value):\n");
        builder.append("    target = clean_text(value)\n");
        builder.append("    lowered = target.lower()\n");
        builder.append("    for suffix in [' button', ' link', ' 按钮', ' 链接']:\n");
        builder.append("        if lowered.endswith(suffix.lower()):\n");
        builder.append("            return target[:-len(suffix)].strip()\n");
        builder.append("    return target\n\n");

        builder.append("def parse_action(text):\n");
        builder.append("    text = clean_text(text)\n");
        builder.append("    lowered = text.lower()\n");
        builder.append("    if lowered.startswith(('goto ', 'go to ', 'open ', 'navigate to ', '打开', '访问')):\n");
        builder.append("        target = remove_prefix(text, ['goto ', 'go to ', 'open ', 'navigate to ', '打开', '访问'])\n");
        builder.append("        return {'type': 'navigate', 'target': target, 'value': '', 'sourceText': text}\n");
        builder.append("    if lowered.startswith(('fill ', 'input ', 'enter ', 'type ', '输入', '填写', '录入')):\n");
        builder.append("        content = remove_prefix(text, ['fill ', 'input ', 'enter ', 'type ', '输入', '填写', '录入'])\n");
        builder.append("        target, value = split_target_value(content)\n");
        builder.append("        return {'type': 'fill', 'target': clean_fill_target(target), 'value': value, 'sourceText': text}\n");
        builder.append("    if lowered.startswith(('click ', 'press ', 'tap ', '点击', '单击')):\n");
        builder.append("        target = remove_prefix(text, ['click ', 'press ', 'tap ', '点击', '单击'])\n");
        builder.append("        return {'type': 'click', 'target': clean_click_target(target), 'value': '', 'sourceText': text}\n");
        builder.append("    if lowered.startswith(('assert ', 'expect ', 'verify ', '断言', '校验', '验证')):\n");
        builder.append("        target = remove_prefix(text, ['assert ', 'expect ', 'verify ', '断言', '校验', '验证'])\n");
        builder.append("        return {'type': 'assert', 'target': clean_text(target), 'value': '', 'sourceText': text}\n");
        builder.append("    return {'type': 'comment', 'target': text, 'value': '', 'sourceText': text}\n\n");

        builder.append("def parse_yaml_actions(yaml_text):\n");
        builder.append("    actions = []\n");
        builder.append("    for raw_line in yaml_text.splitlines():\n");
        builder.append("        line = raw_line.strip()\n");
        builder.append("        while line.startswith('-'):\n");
        builder.append("            line = line[1:].strip()\n");
        builder.append("        if line.lower().startswith('ai:'):\n");
        builder.append("            actions.append(parse_action(line[3:]))\n");
        builder.append("    return [item for item in actions if item.get('type') != 'comment']\n\n");

        builder.append("def strip_code_fence(value):\n");
        builder.append("    text = clean_text(value)\n");
        builder.append("    if text.startswith('```'):\n");
        builder.append("        text = re.sub(r'^```[a-zA-Z]*', '', text).strip()\n");
        builder.append("        text = re.sub(r'```$', '', text).strip()\n");
        builder.append("    return text\n\n");

        builder.append("def normalize_model_actions(payload):\n");
        builder.append("    if isinstance(payload, dict) and 'choices' in payload:\n");
        builder.append("        content = payload['choices'][0].get('message', {}).get('content', '')\n");
        builder.append("        return normalize_model_actions(json.loads(strip_code_fence(content)))\n");
        builder.append("    if isinstance(payload, dict) and 'actions' in payload:\n");
        builder.append("        payload = payload['actions']\n");
        builder.append("    if not isinstance(payload, list):\n");
        builder.append("        return []\n");
        builder.append("    actions = []\n");
        builder.append("    for item in payload:\n");
        builder.append("        if not isinstance(item, dict):\n");
        builder.append("            continue\n");
        builder.append("        action_type = clean_text(item.get('type') or item.get('action') or '').lower()\n");
        builder.append("        if action_type == 'input':\n");
        builder.append("            action_type = 'fill'\n");
        builder.append("        actions.append({\n");
        builder.append("            'type': action_type,\n");
        builder.append("            'target': clean_text(item.get('target') or item.get('selector') or item.get('label')),\n");
        builder.append("            'value': clean_text(item.get('value') or item.get('text')),\n");
        builder.append("            'sourceText': clean_text(item.get('sourceText') or item.get('description'))\n");
        builder.append("        })\n");
        builder.append("    return [item for item in actions if item.get('type') in ['navigate', 'fill', 'click', 'assert']]\n\n");

        builder.append("def request_model_actions(page):\n");
        builder.append("    endpoint = os.getenv('AI_TESTPILOT_AI_API_ENDPOINT', '').strip()\n");
        builder.append("    token = os.getenv('AI_TESTPILOT_AI_API_TOKEN', '').strip()\n");
        builder.append("    timeout_seconds = int(os.getenv('AI_TESTPILOT_AI_REQUEST_TIMEOUT_SECONDS', '60') or '60')\n");
        builder.append("    if not endpoint or not token:\n");
        builder.append("        print('AI model endpoint/token missing, using YAML fallback actions')\n");
        builder.append("        return []\n");
        builder.append("    try:\n");
        builder.append("        body_text = page.locator('body').inner_text(timeout=5000)[:6000]\n");
        builder.append("    except Exception:\n");
        builder.append("        body_text = ''\n");
        builder.append("    prompt = '\\n'.join([\n");
        builder.append("        'Convert this natural language YAML into Playwright browser actions.',\n");
        builder.append("        'Return only JSON: [{\"type\":\"navigate|fill|click|assert\",\"target\":\"visible label or css selector\",\"value\":\"\"}].',\n");
        builder.append("        'Prefer visible labels, roles, placeholders, and stable CSS selectors. Respect denied actions in YAML.',\n");
        builder.append("        'Current URL: ' + page.url,\n");
        builder.append("        'Page title: ' + page.title(),\n");
        builder.append("        'Visible page text: ' + body_text,\n");
        builder.append("        'YAML: ' + YAML_TEXT\n");
        builder.append("    ])\n");
        builder.append("    payload = {\n");
        builder.append("        'model': os.getenv('AI_TESTPILOT_AI_MODEL', 'gpt-4o-mini'),\n");
        builder.append("        'messages': [\n");
        builder.append("            {'role': 'system', 'content': 'You are an AI visual testing assistant that produces safe Playwright actions.'},\n");
        builder.append("            {'role': 'user', 'content': prompt}\n");
        builder.append("        ],\n");
        builder.append("        'temperature': 0.1\n");
        builder.append("    }\n");
        builder.append("    request = urllib.request.Request(\n");
        builder.append("        endpoint,\n");
        builder.append("        data=json.dumps(payload).encode('utf-8'),\n");
        builder.append("        headers={'Content-Type': 'application/json', 'Authorization': 'Bearer ' + token},\n");
        builder.append("        method='POST'\n");
        builder.append("    )\n");
        builder.append("    try:\n");
        builder.append("        with urllib.request.urlopen(request, timeout=timeout_seconds) as response:\n");
        builder.append("            response_payload = json.loads(response.read().decode('utf-8'))\n");
        builder.append("            actions = normalize_model_actions(response_payload)\n");
        builder.append("            print('AI model returned %s actions' % len(actions))\n");
        builder.append("            return actions\n");
        builder.append("    except Exception as error:\n");
        builder.append("        print('AI model request failed, using YAML fallback actions: %s' % error)\n");
        builder.append("        return []\n\n");

        builder.append("def looks_like_selector(target):\n");
        builder.append("    return target.startswith(('#', '.', '[', '//')) or ' >> ' in target\n\n");

        builder.append("def try_fill(page, target, value):\n");
        builder.append("    attempts = []\n");
        builder.append("    if looks_like_selector(target):\n");
        builder.append("        attempts.append(lambda: page.locator(target).fill(value, timeout=3000))\n");
        builder.append("    attempts.extend([\n");
        builder.append("        lambda: page.get_by_label(target).fill(value, timeout=3000),\n");
        builder.append("        lambda: page.get_by_placeholder(target).fill(value, timeout=3000),\n");
        builder.append("        lambda: page.get_by_role('textbox', name=target).fill(value, timeout=3000)\n");
        builder.append("    ])\n");
        builder.append("    last_error = None\n");
        builder.append("    for attempt in attempts:\n");
        builder.append("        try:\n");
        builder.append("            attempt()\n");
        builder.append("            return\n");
        builder.append("        except Exception as error:\n");
        builder.append("            last_error = error\n");
        builder.append("    raise last_error\n\n");

        builder.append("def try_click(page, target):\n");
        builder.append("    attempts = []\n");
        builder.append("    if looks_like_selector(target):\n");
        builder.append("        attempts.append(lambda: page.locator(target).click(timeout=3000))\n");
        builder.append("    attempts.extend([\n");
        builder.append("        lambda: page.get_by_role(\"button\", name=target).click(timeout=3000),\n");
        builder.append("        lambda: page.get_by_role('link', name=target).click(timeout=3000),\n");
        builder.append("        lambda: page.get_by_text(target, exact=False).click(timeout=3000)\n");
        builder.append("    ])\n");
        builder.append("    last_error = None\n");
        builder.append("    for attempt in attempts:\n");
        builder.append("        try:\n");
        builder.append("            attempt()\n");
        builder.append("            return\n");
        builder.append("        except Exception as error:\n");
        builder.append("            last_error = error\n");
        builder.append("    raise last_error\n\n");

        builder.append("def run_action(page, action):\n");
        builder.append("    action_type = action.get('type')\n");
        builder.append("    target = clean_text(action.get('target'))\n");
        builder.append("    value = clean_text(action.get('value'))\n");
        builder.append("    print('Running AI action: %s target=%s value=%s' % (action_type, target, '***' if 'password' in target.lower() else value))\n");
        builder.append("    if action_type == 'navigate':\n");
        builder.append("        page.goto(target or START_URL)\n");
        builder.append("    elif action_type == 'fill':\n");
        builder.append("        try_fill(page, target, value)\n");
        builder.append("    elif action_type == 'click':\n");
        builder.append("        try_click(page, target)\n");
        builder.append("    elif action_type == 'assert':\n");
        builder.append("        expect(page.get_by_text(target, exact=False)).to_be_visible(timeout=3000)\n");
        builder.append("    time.sleep(0.4)\n\n");

        builder.append("def main():\n");
        builder.append("    with sync_playwright() as playwright:\n");
        builder.append("        browser_type = getattr(playwright, BROWSER_TYPE if BROWSER_TYPE in ['chromium', 'firefox', 'webkit'] else 'chromium')\n");
        builder.append("        browser = browser_type.launch(headless=False, slow_mo=200)\n");
        builder.append("        page = browser.new_page()\n");
        builder.append("        page.goto(START_URL)\n");
        builder.append("        model_actions = request_model_actions(page)\n");
        builder.append("        actions = model_actions or parse_yaml_actions(YAML_TEXT)\n");
        builder.append("        print('Executing %s AI/YAML actions' % len(actions))\n");
        builder.append("        for action in actions:\n");
        builder.append("            run_action(page, action)\n");
        builder.append("        keep_open_seconds = int(os.getenv('AI_TESTPILOT_AI_KEEP_OPEN_SECONDS', '3'))\n");
        builder.append("        time.sleep(max(0, keep_open_seconds))\n");
        builder.append("        browser.close()\n\n");

        builder.append("if __name__ == '__main__':\n");
        builder.append("    try:\n");
        builder.append("        main()\n");
        builder.append("    except Exception as error:\n");
        builder.append("        print('AI Playwright driver failed: %s' % error)\n");
        builder.append("        sys.exit(1)\n");
        return builder.toString();
    }

    List<String> buildCommand(File scriptFile) {
        List<String> command = new ArrayList<String>();
        command.add(resolvePythonCommand());
        command.add("-u");
        command.add(scriptFile.getAbsolutePath());
        return command;
    }

    Map<String, String> buildAiEnvironment(RecordingSession session) {
        Map<String, String> environment = new LinkedHashMap<String, String>();
        environment.put("AI_TESTPILOT_AI_API_ENDPOINT", configService.resolveApiEndpoint(session.getAiApiEndpoint()));
        environment.put("AI_TESTPILOT_AI_API_TOKEN", configService.resolveRawApiToken(session.rawAiApiToken()));
        environment.put("AI_TESTPILOT_AI_MODEL", configService.resolveModelName());
        environment.put("AI_TESTPILOT_AI_REQUEST_TIMEOUT_SECONDS", String.valueOf(configService.resolveTimeoutSeconds()));
        return environment;
    }

    private void writeScript(File scriptFile, String content) {
        File parent = scriptFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("Unable to create AI driver directory: " + parent.getAbsolutePath());
        }
        try {
            Files.write(scriptFile.toPath(), content.getBytes(StandardCharsets.UTF_8));
        } catch (IOException error) {
            throw new IllegalStateException("Unable to write AI driver script: " + error.getMessage(), error);
        }
    }

    private File resolveScriptFile(String recordingId) {
        return new File(resolveLogsDir(), "ai-recording-" + recordingId + ".py");
    }

    private File resolveLogFile(String recordingId) {
        return new File(resolveLogsDir(), "ai-recording-" + recordingId + ".log");
    }

    private File resolveLogsDir() {
        File logsDir = new File(resolveProjectRoot(), "logs");
        if (!logsDir.exists() && !logsDir.mkdirs()) {
            throw new IllegalStateException("Unable to create logs directory: " + logsDir.getAbsolutePath());
        }
        return logsDir;
    }

    private File resolveProjectRoot() {
        File backendDir = new File(System.getProperty("user.dir"));
        File projectRoot = backendDir.getParentFile();
        return projectRoot == null ? backendDir : projectRoot;
    }

    private String resolvePythonCommand() {
        String configured = System.getProperty("aitestpilot.python");
        if (isBlank(configured)) {
            configured = System.getenv("AI_TESTPILOT_PYTHON");
        }
        if (!isBlank(configured)) {
            return configured;
        }
        return isWindows() ? "python.exe" : "python3";
    }

    private String printableCommand(List<String> command) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < command.size(); i++) {
            if (i > 0) {
                builder.append(" ");
            }
            builder.append(command.get(i));
        }
        return builder.toString();
    }

    private String pythonString(String value) {
        if (value == null) {
            return "\"\"";
        }
        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n") + "\"";
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String defaultText(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }
}
