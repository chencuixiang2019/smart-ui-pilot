import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const currentDir = dirname(fileURLToPath(import.meta.url));
const cssPath = resolve(currentDir, '../src/assets/main.css');

test('all system tables use solid grid lines and a mist blue-gray header', async () => {
  const styles = await readFile(cssPath, 'utf8');

  assert.match(styles, /table\s*\{[\s\S]*border-collapse:\s*collapse;[\s\S]*border:\s*1px solid var\(--table-border\);[\s\S]*\}/);
  assert.match(styles, /th,\s*td\s*\{[\s\S]*border:\s*1px solid var\(--table-border\);[\s\S]*\}/);
  assert.match(styles, /th\s*\{[\s\S]*color:\s*#23344d;[\s\S]*background:\s*#e6edf5;[\s\S]*text-align:\s*center;[\s\S]*\}/);
  assert.match(styles, /tbody td\s*\{[\s\S]*background:\s*#fff;[\s\S]*\}/);
});
