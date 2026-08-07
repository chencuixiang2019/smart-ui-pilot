import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const currentDir = dirname(fileURLToPath(import.meta.url));
const appPath = resolve(currentDir, '../src/App.vue');

test('workbench hides the DSL metric and keeps four evenly sized metric cards', async () => {
  const source = await readFile(appPath, 'utf8');

  assert.match(source, /const dashboardMetrics = computed/);
  assert.match(source, /metric\.label !== '有效 DSL'/);
  assert.match(source, /<div class="grid cols-4">\s*<article v-for="metric in dashboardMetrics"/s);
});
