import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const currentDir = dirname(fileURLToPath(import.meta.url));
const appVuePath = resolve(currentDir, '../src/App.vue');

test('DSL designer page exposes editor panels and toolbar workflows', async () => {
  const source = await readFile(appVuePath, 'utf8');

  assert.match(source, /activePage === 'dsl'/);
  assert.match(source, /const dslDesigner = ref/);
  assert.match(source, /const selectedDslScript = ref/);
  assert.match(source, /const dslEditorDraft = ref/);
  assert.match(source, /async function loadDslDesigner/);
  assert.match(source, /function appendDslSnippet/);
  assert.match(source, /async function formatSelectedDsl/);
  assert.match(source, /async function validateSelectedDsl/);
  assert.match(source, /async function debugSelectedDsl/);
  assert.match(source, /async function saveSelectedDsl/);
  assert.match(source, /async function publishSelectedDsl/);
  assert.match(source, /async function openDslVersions/);
  assert.match(source, /fetchDslDesigner/);
  assert.match(source, /formatDslScript/);
  assert.match(source, /validateDslScript/);
  assert.match(source, /debugDslScript/);
  assert.match(source, /saveDslScript/);
  assert.match(source, /publishDslScript/);
  assert.match(source, /fetchDslVersions/);
  assert.match(source, /class="dsl-designer-page"/);
  assert.match(source, /class="dsl-script-list"/);
  assert.match(source, /class="dsl-component-library"/);
  assert.match(source, /class="dsl-editor"/);
  assert.match(source, /class="dsl-side-panel"/);
  assert.match(source, /@click="formatSelectedDsl"/);
  assert.match(source, /@click="validateSelectedDsl"/);
  assert.match(source, /@click="debugSelectedDsl"/);
  assert.match(source, /@click="saveSelectedDsl"/);
  assert.match(source, /@click="publishSelectedDsl"/);
  assert.match(source, /@click="openDslVersions"/);
});
