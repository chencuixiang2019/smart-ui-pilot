package com.aitestpilot.workbench.recording;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PlaywrightReplayDraftsTest {

    @Test
    void rewritesProfileMenuClickToNonBlockingVisibilityAssertion() {
        String rawDraft = "from playwright.sync_api import Page\n\n"
                + "def test_example(page: Page) -> None:\n"
                + "    page.goto(\"https://tktest.laiu8.cn/#/login\")\n"
                + "    page.get_by_role(\"button\", name=\"陈萃祥 \uE6DF\").click()\n"
                + "    page.get_by_role(\"button\", name=\"订单管理\").click()\n";

        String replayDraft = PlaywrightReplayDrafts.prepareForReplay(rawDraft);

        assertThat(replayDraft)
                .contains("aitestpilot_assert_visible(lambda: page.get_by_role(\"button\", name=re.compile(re.escape(\"陈萃祥\"))), \"陈萃祥\")")
                .doesNotContain("name=\"陈萃祥 \uE6DF\").click()");
        assertThat(replayDraft).contains("page.get_by_role(\"button\", name=\"订单管理\").click()");
        assertThat(PlaywrightReplayDrafts.replayActionType(
                "page.get_by_role(\"button\", name=\"陈萃祥 \uE6DF\").click()"))
                .isEqualTo("assert");
    }

    @Test
    void wrapsPlaywrightExpectAsSoftAssertion() {
        String rawDraft = "def test_example(page):\n"
                + "    expect(page.get_by_text(\"支付成功\")).to_be_visible()\n"
                + "    page.get_by_role(\"button\", name=\"继续\").click()\n";

        String replayDraft = PlaywrightReplayDrafts.prepareForReplay(rawDraft);

        assertThat(replayDraft)
                .contains("aitestpilot_soft_assert(lambda: expect(page.get_by_text(\"支付成功\")).to_be_visible(), \"expect(page.get_by_text(\\\"支付成功\\\")).to_be_visible()\")")
                .contains("page.get_by_role(\"button\", name=\"继续\").click()");
    }

    @Test
    void wrapsPythonAssertAsSoftAssertion() {
        String rawDraft = "def test_example(page):\n"
                + "    assert page.get_by_text(\"陈萃祥\").is_visible(), \"用户菜单不可见\"\n"
                + "    page.get_by_role(\"button\", name=\"订单管理\").click()\n";

        String replayDraft = PlaywrightReplayDrafts.prepareForReplay(rawDraft);

        assertThat(replayDraft)
                .contains("aitestpilot_assert_condition(lambda: page.get_by_text(\"陈萃祥\").is_visible(), \"assert page.get_by_text(\\\"陈萃祥\\\").is_visible()\", lambda: \"用户菜单不可见\")")
                .contains("page.get_by_role(\"button\", name=\"订单管理\").click()");
        assertThat(PlaywrightReplayDrafts.replayActionType("assert page.get_by_text(\"陈萃祥\").is_visible()"))
                .isEqualTo("assert");
    }

    @Test
    void removesImportedScriptTeardownSoFinalScreenshotCanStillBeCaptured() {
        String rawDraft = "def test_example(page):\n"
                + "    page.goto(\"https://test.shop.com/login\")\n"
                + "    page.get_by_role(\"button\", name=\"登录\").click()\n"
                + "    page.close()\n"
                + "    context.close()\n"
                + "    browser.close()\n";

        String replayDraft = PlaywrightReplayDrafts.prepareForReplay(rawDraft);

        assertThat(replayDraft)
                .contains("page.get_by_role(\"button\", name=\"登录\").click()")
                .doesNotContain("page.close()")
                .doesNotContain("context.close()")
                .doesNotContain("browser.close()")
                .contains("# AITestPilot replay keeps the browser open until the final screenshot is captured.");
    }
}
