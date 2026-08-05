import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const currentDir = dirname(fileURLToPath(import.meta.url));
const loginPagePath = resolve(currentDir, '../src/components/auth/LoginPage.vue');

async function loginPageSource() {
  return readFile(loginPagePath, 'utf8').catch(() => '');
}

test('LoginPage provides Chinese credential labels and client-side required validation', async () => {
  const source = await loginPageSource();

  assert.match(source, /用户名/);
  assert.match(source, /密码/);
  assert.match(source, /v-model\.trim="username"/);
  assert.match(source, /v-model="password"/);
  assert.match(source, /if \(!username\.value\)/);
  assert.match(source, /if \(!password\.value\)/);
});

test('LoginPage disables duplicate submits, displays errors, and emits the authenticated user', async () => {
  const source = await loginPageSource();

  assert.match(source, /const isSubmitting = ref\(false\)/);
  assert.match(source, /:disabled="isSubmitting"/);
  assert.match(source, /v-if="errorMessage"/);
  assert.match(source, /emit\('authenticated', user\)/);
  assert.match(source, /await login\(\{ username: username\.value, password: password\.value \}\)/);
  assert.match(source, /authenticationErrorMessage\(error, '登录失败，请稍后重试'\)/);
  assert.doesNotMatch(source, /error\?\.message \|\|/);
});
