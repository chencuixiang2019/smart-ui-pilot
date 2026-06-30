import test from 'node:test';
import assert from 'node:assert/strict';
import {
  actionLabel,
  availableRecordingActions,
  buildCapturePolicy,
  modeLabel,
  statusLabel,
  stepStatusLabel
} from '../src/services/recordingPresentation.js';

test('statusLabel maps recording lifecycle states to Chinese UI labels', () => {
  assert.equal(statusLabel('draft'), '待开始');
  assert.equal(statusLabel('recording'), '录制中');
  assert.equal(statusLabel('script_review'), '待转 DSL');
  assert.equal(statusLabel('converted'), '已转 DSL');
  assert.equal(statusLabel('failed'), '转换失败');
  assert.equal(statusLabel('unknown'), 'unknown');
});

test('availableRecordingActions exposes only valid manual lifecycle actions', () => {
  assert.deepEqual(availableRecordingActions({ status: 'draft' }), ['start', 'view']);
  assert.deepEqual(availableRecordingActions({ status: 'recording' }), ['stop', 'view']);
  assert.deepEqual(availableRecordingActions({ status: 'script_review' }), ['convert', 'viewRaw', 'viewPytest', 'view']);
  assert.deepEqual(availableRecordingActions({ status: 'converted' }), ['openDsl', 'viewRaw', 'viewPytest', 'view']);
  assert.deepEqual(availableRecordingActions({ status: 'failed' }), ['retry', 'viewLog', 'view']);
});

test('actionLabel keeps view read-only and names side-effect actions explicitly', () => {
  assert.equal(actionLabel('view'), '查看');
  assert.equal(actionLabel('start'), '开始录制');
  assert.equal(actionLabel('stop'), '停止录制');
  assert.equal(actionLabel('convert'), '转 DSL');
  assert.equal(actionLabel('openDsl'), '打开 DSL');
  assert.equal(actionLabel('viewRaw'), '查看原稿');
  assert.equal(actionLabel('viewPytest'), '查看 Pytest');
  assert.equal(actionLabel('retry'), '重新录制');
});

test('labels and capture policy normalize modal selections', () => {
  assert.equal(modeLabel('manual'), '手动');
  assert.equal(modeLabel('ai'), 'AI');
  assert.equal(stepStatusLabel('warn'), '待确认');
  assert.deepEqual(buildCapturePolicy(['screenshots', 'domSnapshots']), {
    screenshots: 'key_only',
    domSnapshots: 'key_only',
    fullVideo: false
  });
  assert.deepEqual(buildCapturePolicy(['screenshots', 'fullVideo']), {
    screenshots: 'key_only',
    domSnapshots: 'none',
    fullVideo: true
  });
});
