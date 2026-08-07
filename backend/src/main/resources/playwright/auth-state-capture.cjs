const fs = require('fs');

const [playwrightModule, storagePath, sessionPath, channel, parentPidValue, loginUrl] = process.argv.slice(2);
const { chromium } = require(playwrightModule);
let snapshotRunning = false;
let snapshotTimer;
let heartbeatTimer;
let parentTimer;
let previousStorageState = '';
let previousSessionState = '';
const parentPid = Number(parentPidValue);

function replaceFile(path, value, previous) {
  const serialized = JSON.stringify(value);
  if (serialized === previous) return previous;
  const temporary = `${path}.tmp`;
  fs.writeFileSync(temporary, serialized, 'utf8');
  fs.renameSync(temporary, path);
  return serialized;
}

(async () => {
  const browser = await chromium.launch({ headless: false, channel: channel || undefined });
  const context = await browser.newContext();

  async function snapshot() {
    if (snapshotRunning || !browser.isConnected()) return;
    snapshotRunning = true;
    try {
      const storageState = await context.storageState();
      const byOrigin = new Map();
      for (const page of context.pages()) {
        if (page.isClosed() || !/^https?:/.test(page.url())) continue;
        try {
          const item = await page.evaluate(() => ({
            origin: location.origin,
            sessionStorage: Object.keys(sessionStorage).map((name) => ({ name, value: sessionStorage.getItem(name) }))
          }));
          byOrigin.set(item.origin, item);
        } catch (_) {
          // Navigating or closing pages are captured by the next interval.
        }
      }
      previousStorageState = replaceFile(storagePath, storageState, previousStorageState);
      previousSessionState = replaceFile(
        sessionPath,
        { origins: Array.from(byOrigin.values()) },
        previousSessionState
      );
    } finally {
      snapshotRunning = false;
    }
  }

  function scheduleSnapshot(delay = 250) {
    clearTimeout(snapshotTimer);
    snapshotTimer = setTimeout(() => snapshot().catch(() => {}), delay);
  }

  function observe(page) {
    page.on('framenavigated', () => scheduleSnapshot(150));
    page.on('load', () => scheduleSnapshot());
    page.on('requestfinished', () => scheduleSnapshot(500));
  }

  context.on('page', observe);
  const page = await context.newPage();
  heartbeatTimer = setInterval(() => scheduleSnapshot(0), 2000);
  parentTimer = setInterval(() => {
    if (!parentPid) return;
    try {
      process.kill(parentPid, 0);
    } catch (_) {
      browser.close().catch(() => {});
    }
  }, 1000);
  await page.goto(loginUrl);
  await snapshot();
  await new Promise((resolve) => browser.once('disconnected', resolve));
})().catch((error) => {
  process.stderr.write(String(error && error.stack || error));
  process.exitCode = 1;
}).finally(() => {
  clearTimeout(snapshotTimer);
  clearInterval(heartbeatTimer);
  clearInterval(parentTimer);
});
