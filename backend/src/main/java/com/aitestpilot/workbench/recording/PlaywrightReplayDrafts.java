package com.aitestpilot.workbench.recording;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class PlaywrightReplayDrafts {

    private static final Pattern ROLE_BUTTON_NAME_CLICK = Pattern.compile(
            "^(\\s*)page\\.get_by_role\\((['\"])button\\2,\\s*name\\s*=\\s*(['\"])(.*?)\\3\\)\\.click\\([^)]*\\)\\s*$");

    private PlaywrightReplayDrafts() {
    }

    static String prepareForReplay(String rawDraft) {
        StringBuilder builder = new StringBuilder();
        String[] lines = defaultText(rawDraft, "").split("\\r?\\n", -1);
        for (int index = 0; index < lines.length; index++) {
            if (index > 0) {
                builder.append("\n");
            }
            builder.append(rewriteLineForReplay(lines[index]));
        }
        return builder.toString();
    }

    static String replayActionType(String line) {
        String text = defaultText(line, "").trim();
        if (isProfileMenuClickAssertion(text)
                || text.startsWith("aitestpilot_assert_visible(")
                || text.startsWith("aitestpilot_soft_assert(")
                || text.startsWith("assert ")) {
            return "assert";
        }
        if (text.contains("page.goto(")) {
            return "navigate";
        }
        if (text.contains(".fill(")) {
            return "input";
        }
        if (text.contains(".click(")) {
            return "click";
        }
        if (text.startsWith("expect(") || text.contains("expect(")) {
            return "assert";
        }
        return null;
    }

    static String softAssertionLabel(String line) {
        Matcher matcher = ROLE_BUTTON_NAME_CLICK.matcher(defaultText(line, "").trim());
        if (matcher.matches() && isProfileMenuLabel(matcher.group(4))) {
            return cleanAccessibleName(matcher.group(4));
        }
        return "";
    }

    private static String rewriteLineForReplay(String line) {
        if (isPlaywrightTeardownClose(line)) {
            return leadingWhitespace(line)
                    + "# AITestPilot replay keeps the browser open until the final screenshot is captured.";
        }
        Matcher matcher = ROLE_BUTTON_NAME_CLICK.matcher(defaultText(line, ""));
        if (matcher.matches() && isProfileMenuLabel(matcher.group(4))) {
            String indent = matcher.group(1);
            String label = cleanAccessibleName(matcher.group(4));
            return indent + "aitestpilot_assert_visible(lambda: page.get_by_role(\"button\", name=re.compile(re.escape(\""
                    + pyString(label) + "\"))), \"" + pyString(label) + "\")";
        }
        String indent = leadingWhitespace(line);
        String trimmed = defaultText(line, "").trim();
        if (isExpectAssertion(trimmed) && !trimmed.startsWith("return ")) {
            return indent + "aitestpilot_soft_assert(lambda: " + trimmed + ", \"" + pyString(trimmed) + "\")";
        }
        if (isPythonAssert(trimmed)) {
            AssertionParts assertion = parseAssertionParts(trimmed);
            if (!assertion.condition.isEmpty()) {
                String label = "assert " + assertion.condition;
                if (assertion.message.isEmpty()) {
                    return indent + "aitestpilot_assert_condition(lambda: " + assertion.condition + ", \""
                            + pyString(label) + "\")";
                }
                return indent + "aitestpilot_assert_condition(lambda: " + assertion.condition + ", \""
                        + pyString(label) + "\", lambda: " + assertion.message + ")";
            }
        }
        return line;
    }

    private static boolean isPlaywrightTeardownClose(String line) {
        String trimmed = defaultText(line, "").trim();
        if (trimmed.startsWith("await ")) {
            trimmed = trimmed.substring("await ".length()).trim();
        }
        return trimmed.matches("(page|context|browser|page\\.context|page\\.context\\.browser)\\.close\\s*\\([^)]*\\)\\s*");
    }

    private static boolean isProfileMenuClickAssertion(String line) {
        Matcher matcher = ROLE_BUTTON_NAME_CLICK.matcher(defaultText(line, "").trim());
        return matcher.matches() && isProfileMenuLabel(matcher.group(4));
    }

    private static boolean isProfileMenuLabel(String name) {
        String text = defaultText(name, "");
        return containsPrivateUseChar(text) && !cleanAccessibleName(text).isEmpty();
    }

    private static boolean isExpectAssertion(String line) {
        return line.startsWith("expect(") || line.contains(" expect(");
    }

    private static boolean isPythonAssert(String line) {
        return line.startsWith("assert ");
    }

    private static AssertionParts parseAssertionParts(String line) {
        String body = line.substring("assert ".length()).trim();
        int comma = topLevelComma(body);
        if (comma < 0) {
            return new AssertionParts(body, "");
        }
        return new AssertionParts(body.substring(0, comma).trim(), body.substring(comma + 1).trim());
    }

    private static int topLevelComma(String text) {
        int depth = 0;
        char quote = 0;
        boolean escaped = false;
        for (int index = 0; index < defaultText(text, "").length(); index++) {
            char ch = text.charAt(index);
            if (quote != 0) {
                if (escaped) {
                    escaped = false;
                } else if (ch == '\\') {
                    escaped = true;
                } else if (ch == quote) {
                    quote = 0;
                }
                continue;
            }
            if (ch == '\'' || ch == '"') {
                quote = ch;
            } else if (ch == '(' || ch == '[' || ch == '{') {
                depth++;
            } else if ((ch == ')' || ch == ']' || ch == '}') && depth > 0) {
                depth--;
            } else if (ch == ',' && depth == 0) {
                return index;
            }
        }
        return -1;
    }

    private static boolean containsPrivateUseChar(String value) {
        for (int index = 0; index < defaultText(value, "").length(); index++) {
            char ch = value.charAt(index);
            if (ch >= '\uE000' && ch <= '\uF8FF') {
                return true;
            }
        }
        return false;
    }

    private static String cleanAccessibleName(String value) {
        StringBuilder builder = new StringBuilder();
        String text = defaultText(value, "");
        for (int index = 0; index < text.length(); index++) {
            char ch = text.charAt(index);
            if (ch >= '\uE000' && ch <= '\uF8FF') {
                continue;
            }
            builder.append(ch);
        }
        return builder.toString().trim().replaceAll("\\s+", " ");
    }

    private static String leadingWhitespace(String value) {
        String text = defaultText(value, "");
        int index = 0;
        while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
            index++;
        }
        return text.substring(0, index);
    }

    private static String pyString(String value) {
        return defaultText(value, "").replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String defaultText(String value, String fallback) {
        return value == null ? fallback : value;
    }

    private static class AssertionParts {
        private final String condition;
        private final String message;

        private AssertionParts(String condition, String message) {
            this.condition = defaultText(condition, "");
            this.message = defaultText(message, "");
        }
    }
}
