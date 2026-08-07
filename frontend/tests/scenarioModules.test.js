import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildImportedScenarioPayload,
  buildRecordingScenarioPayload,
  buildScenarioModules,
  defaultScenarioModules,
  groupConfirmedRecordings
} from '../src/services/scenarioModules.js';

test('groupConfirmedRecordings keeps confirmed scripts and groups them by application', () => {
  const groups = groupConfirmedRecordings([
    { id: 'rec_1', name: '登录流程', appName: '商城系统', envName: 'test', scriptConfirmed: true, validationStatus: 'passed' },
    { id: 'rec_2', name: '退款流程', appName: '商城系统', envName: 'staging', scriptConfirmed: true, validationStatus: 'failed' },
    { id: 'rec_3', name: '会员注册', appName: '会员系统', envName: 'test', scriptConfirmed: true, validationStatus: 'passed' },
    { id: 'rec_4', name: '待审核流程', appName: '商城系统', envName: 'test', scriptConfirmed: false, validationStatus: 'passed' },
    { id: 'rec_demo', name: '演示录制', appName: '商城系统', envName: 'test', scriptConfirmed: true, demoData: true }
  ]);

  assert.deepEqual(groups.map((group) => group.name), ['会员系统', '商城系统']);
  assert.deepEqual(groups[1].recordings.map((recording) => recording.id), ['rec_1', 'rec_2']);
  assert.equal(groups.flatMap((group) => group.recordings).some((recording) => recording.id === 'rec_4'), false);
  assert.equal(groups.flatMap((group) => group.recordings).some((recording) => recording.id === 'rec_demo'), false);

  const filtered = groupConfirmedRecordings(groups.flatMap((group) => group.recordings), 'staging');
  assert.deepEqual(filtered.map((group) => group.name), ['商城系统']);
  assert.deepEqual(filtered[0].recordings.map((recording) => recording.id), ['rec_2']);
});

test('buildRecordingScenarioPayload binds the selected recording into a runnable scene', () => {
  const payload = buildRecordingScenarioPayload({
    id: 'rec_901',
    name: '登录流程录制',
    appId: 'app_shop',
    envId: 'env_staging',
    version: '2026-07-24 10:00',
    scriptConfirmed: true,
    validationStatus: 'passed'
  }, 'checkout');

  assert.equal(payload.name, '登录流程录制场景');
  assert.equal(payload.moduleId, 'checkout');
  assert.equal(payload.appId, 'app_shop');
  assert.equal(payload.envId, 'env_staging');
  assert.deepEqual(payload.nodes.map((node) => node.type), ['start', 'recording', 'end']);
  assert.equal(payload.nodes[1].config.recordingId, 'rec_901');
  assert.equal(payload.edges.length, 2);
});

test('buildRecordingScenarioPayload accepts a confirmed recording without a passed validation', () => {
  const payload = buildRecordingScenarioPayload({
    id: 'rec_confirmed',
    name: 'Confirmed recording',
    appId: 'app_shop',
    envId: 'env_test',
    scriptConfirmed: true,
    validationStatus: 'failed'
  }, 'automation');

  assert.equal(payload.nodes[1].config.recordingId, 'rec_confirmed');
});

test('buildScenarioModules keeps empty modules and groups scenarios by moduleId', () => {
  const scenarios = [
    { id: 'scn_1', name: '登录场景', moduleId: 'user_login_checkout' },
    { id: 'scn_2', name: '基础回归', moduleId: 'automation' },
    { id: 'scn_3', name: '未归类场景' }
  ];

  const modules = buildScenarioModules(scenarios);
  const automation = modules.find((module) => module.id === 'automation');
  const checkout = modules.find((module) => module.id === 'user_login_checkout');

  assert.equal(modules.length, defaultScenarioModules.length);
  assert.deepEqual(automation.scenarios.map((scenario) => scenario.id), ['scn_2', 'scn_3']);
  assert.equal(automation.scenarioCount, 2);
  assert.deepEqual(checkout.scenarios.map((scenario) => scenario.id), ['scn_1']);
  assert.equal(checkout.scenarioCount, 1);
});

test('buildScenarioModules appends a readable module for unknown module ids', () => {
  const modules = buildScenarioModules([
    { id: 'scn_custom', name: '自定义业务场景', moduleId: 'custom_business' }
  ]);

  const custom = modules.find((module) => module.id === 'custom_business');
  assert.equal(custom.label, 'custom_business');
  assert.equal(custom.scenarioCount, 1);
  assert.equal(custom.scenarios[0].id, 'scn_custom');
});

test('buildImportedScenarioPayload creates a runnable script scenario from a Python file', () => {
  const payload = buildImportedScenarioPayload({
    fileName: 'checkout_flow.py',
    content: 'from playwright.sync_api import Page\n\ndef test_checkout(page: Page):\n    page.goto("https://example.com")',
    moduleId: 'checkout'
  });

  assert.equal(payload.name, 'checkout_flow');
  assert.equal(payload.moduleId, 'checkout');
  assert.deepEqual(payload.nodes.map((node) => node.type), ['start', 'script', 'end']);
  assert.equal(payload.nodes[1].config.language, 'python');
  assert.equal(payload.nodes[1].config.sourceFileName, 'checkout_flow.py');
  assert.match(payload.nodes[1].config.script, /test_checkout/);
  assert.equal(payload.edges.length, 2);
});

test('buildImportedScenarioPayload rejects unsupported script files', () => {
  assert.throws(() => buildImportedScenarioPayload({
    fileName: 'notes.txt',
    content: 'not a script',
    moduleId: 'automation'
  }), /不支持/);
});
