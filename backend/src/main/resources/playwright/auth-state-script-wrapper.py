import ast
import json
import os
import runpy
import sys
from pathlib import Path

from playwright.sync_api import Browser, BrowserContext


SCRIPT_PATH = Path(sys.argv[1]).resolve()
STORAGE_STATE_PATH = os.environ["AITP_STORAGE_STATE_PATH"]
SESSION_STATE_PATH = os.environ.get("AITP_SESSION_STATE_PATH", "")

_contexts = []
_saved_contexts = set()
_session_origins = {}
_original_new_context = Browser.new_context
_original_context_close = BrowserContext.close
_original_browser_close = Browser.close


def _is_pytest_script():
    source = SCRIPT_PATH.read_text(encoding="utf-8")
    tree = ast.parse(source, filename=str(SCRIPT_PATH))
    playwright_fixtures = {"page", "context", "browser"}
    for node in tree.body:
        if not isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef)):
            continue
        if not node.name.startswith("test_"):
            continue
        parameters = {argument.arg for argument in node.args.args}
        if parameters.intersection(playwright_fixtures):
            return True
    return False


def _run_script():
    if _is_pytest_script():
        import pytest

        return int(pytest.main([
            str(SCRIPT_PATH),
            "--browser=chromium",
            "--maxfail=1",
            "--disable-warnings",
            "-q",
        ]))
    runpy.run_path(str(SCRIPT_PATH), run_name="__main__")
    return 0


def _capture_session_storage(context):
    for page in list(context.pages):
        if page.is_closed() or not page.url.startswith(("http://", "https://")):
            continue
        try:
            state = page.evaluate(
                """() => ({
                    origin: location.origin,
                    sessionStorage: Object.keys(sessionStorage).map((name) => ({
                        name,
                        value: sessionStorage.getItem(name)
                    }))
                })"""
            )
            _session_origins[state["origin"]] = state
        except Exception:
            continue


def _write_session_state():
    if not SESSION_STATE_PATH:
        return
    Path(SESSION_STATE_PATH).write_text(
        json.dumps({"origins": list(_session_origins.values())}, ensure_ascii=False),
        encoding="utf-8",
    )


def _save_context(context):
    identity = id(context)
    if identity in _saved_contexts:
        return
    _capture_session_storage(context)
    context.storage_state(path=STORAGE_STATE_PATH)
    _write_session_state()
    _saved_contexts.add(identity)


def _new_context(self, *args, **kwargs):
    context = _original_new_context(self, *args, **kwargs)
    _contexts.append(context)
    return context


def _close_context(self, *args, **kwargs):
    _save_context(self)
    return _original_context_close(self, *args, **kwargs)


def _close_browser(self, *args, **kwargs):
    for context in list(_contexts):
        try:
            _save_context(context)
        except Exception:
            continue
    return _original_browser_close(self, *args, **kwargs)


Browser.new_context = _new_context
BrowserContext.close = _close_context
Browser.close = _close_browser
sys.path.insert(0, str(SCRIPT_PATH.parent))

exit_code = 0
try:
    exit_code = _run_script()
finally:
    for active_context in list(_contexts):
        try:
            _save_context(active_context)
        except Exception:
            continue
    Browser.new_context = _original_new_context
    BrowserContext.close = _original_context_close
    Browser.close = _original_browser_close

if exit_code != 0:
    raise SystemExit(exit_code)
