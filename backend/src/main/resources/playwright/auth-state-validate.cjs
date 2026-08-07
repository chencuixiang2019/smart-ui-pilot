const fs = require('fs');

function routeText(url) {
  const parsed = new URL(url);
  return `${parsed.pathname}${parsed.hash}`.toLowerCase();
}

function isGenericLoginUrl(url) {
  return /(^|[\/#])(login|signin|sign-in)([\/?#]|$)/i.test(routeText(url));
}

function isLoginRedirect(loginUrl, finalUrl) {
  const login = new URL(loginUrl);
  const current = new URL(finalUrl);
  if (login.origin !== current.origin) return false;
  if (isGenericLoginUrl(finalUrl)) return true;

  const loginPath = login.pathname.replace(/\/+$/, '') || '/';
  if (loginPath !== '/' && current.pathname.startsWith(loginPath)) return true;
  const loginHash = login.hash.replace(/^#/, '').replace(/\/+$/, '');
  return Boolean(loginHash && loginHash !== '/' && current.hash.replace(/^#/, '').startsWith(loginHash));
}

async function hasVisibleLoginForm(page) {
  return await page.locator('input[type="password"]:visible').count() > 0;
}

async function waitForAuthenticationDecision(page, timeout) {
  const networkIdleTimeout = Math.min(5000, Math.max(1000, timeout));
  try {
    await page.waitForLoadState('networkidle', { timeout: networkIdleTimeout });
  } catch (error) {
    // Long-polling applications may never become idle; the final delay still lets SPA redirects finish.
  }
  await page.waitForTimeout(1000);
}

async function run() {
  const [playwrightModule, storagePath, sessionPath, channel, loginUrl, validateUrl,
    successSelector, timeoutText, resultPath] = process.argv.slice(2);
  const { chromium } = require(playwrightModule);
  const timeout = Math.max(10000, Number(timeoutText || 60) * 1000);
  const writeResult = (result) => fs.writeFileSync(resultPath, JSON.stringify(result), 'utf8');
  const loadSessionState = () => {
    if (!sessionPath || !fs.existsSync(sessionPath)) return { origins: [] };
    const parsed = JSON.parse(fs.readFileSync(sessionPath, 'utf8'));
    return parsed && Array.isArray(parsed.origins) ? parsed : { origins: [] };
  };
  let browser;
  try {
    browser = await chromium.launch({ headless: true, channel: channel || undefined });
    const context = await browser.newContext({ storageState: storagePath });
    const sessionState = loadSessionState();
    await context.addInitScript((state) => {
      const origin = state.origins.find((item) => item.origin === window.location.origin);
      if (!origin || !Array.isArray(origin.sessionStorage)) return;
      for (const item of origin.sessionStorage) sessionStorage.setItem(item.name, item.value);
    }, sessionState);
    const page = await context.newPage();
    const response = await page.goto(validateUrl, { waitUntil: 'domcontentloaded', timeout });
    await waitForAuthenticationDecision(page, timeout);
    const finalUrl = page.url();
    if (response && response.status() >= 400) {
      writeResult({ valid: false, stage: 'http', message: `验证页面返回 HTTP ${response.status()}`, finalUrl });
    } else if (isLoginRedirect(loginUrl, finalUrl) || await hasVisibleLoginForm(page)) {
      writeResult({ valid: false, stage: 'redirect', message: '登录态已跳回登录页', finalUrl });
    } else if (successSelector) {
      try {
        await page.locator(successSelector).first().waitFor({ state: 'visible', timeout });
        writeResult({ valid: true, stage: 'complete', message: '登录态验证通过', finalUrl });
      } catch (error) {
        writeResult({ valid: false, stage: 'selector', message: '未找到登录成功元素', finalUrl });
      }
    } else {
      writeResult({ valid: true, stage: 'complete', message: '登录态验证通过', finalUrl });
    }
    await context.close();
  } catch (error) {
    writeResult({ valid: false, stage: 'runtime', message: String(error && error.message || error), finalUrl: '' });
  } finally {
    if (browser) await browser.close().catch(() => {});
  }
}

if (require.main === module) {
  run();
}

module.exports = { isGenericLoginUrl, isLoginRedirect, waitForAuthenticationDecision };
