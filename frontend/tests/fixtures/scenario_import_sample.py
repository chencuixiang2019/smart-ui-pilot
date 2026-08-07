from playwright.sync_api import Page


def test_checkout(page: Page):
    page.goto("https://example.com/login")
    page.get_by_label("Username").fill("qa_user")
    page.get_by_role("button", name="Sign in").click()
