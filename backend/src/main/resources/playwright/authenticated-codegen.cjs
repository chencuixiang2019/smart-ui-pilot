const fs = require('fs');

const [playwrightModule, browserName, channel, outputFile, storagePath, sessionPath, startUrl] = process.argv.slice(2);
const playwright = require(playwrightModule);

function loadSessionState() {
  if (!sessionPath || !fs.existsSync(sessionPath)) return { origins: [] };
  const parsed = JSON.parse(fs.readFileSync(sessionPath, 'utf8'));
  return parsed && Array.isArray(parsed.origins) ? parsed : { origins: [] };
}

(async () => {
  const browserType = playwright[browserName] || playwright.chromium;
  const launchOptions = { headless: false };
  if (channel && browserName === 'chromium') launchOptions.channel = channel;
  const contextOptions = { storageState: storagePath };
  const browser = await browserType.launch(launchOptions);
  const context = await browser.newContext(contextOptions);
  const sessionState = loadSessionState();
  await context.addInitScript((state) => {
    const origin = state.origins.find((item) => item.origin === window.location.origin);
    if (!origin || !Array.isArray(origin.sessionStorage)) return;
    for (const item of origin.sessionStorage) sessionStorage.setItem(item.name, item.value);
  }, sessionState);
  await context._enableRecorder({
    language: 'python-pytest',
    launchOptions,
    contextOptions,
    mode: 'recording',
    outputFile,
    handleSIGINT: false
  });
  const page = await context.newPage();
  await page.goto(startUrl);
  await new Promise((resolve) => browser.once('disconnected', resolve));
})().catch((error) => {
  process.stderr.write(String(error && error.stack || error));
  process.exitCode = 1;
});
