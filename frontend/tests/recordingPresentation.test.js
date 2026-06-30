import test from 'node:test';
import assert from 'node:assert/strict';
import {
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
  assert.deepEqual(availableRecordingActions({ status: 'recording' }), ['view', 'stop']);
  assert.deepEqual(availableRecordingActions({ status: 'script_review' }), ['view', 'convert']);
  assert.deepEqual(availableRecordingActions({ status: 'converted' }), ['view', 'openDsl']);
  assert.deepEqual(availableRecordingActions({ status: 'failed' }), ['view']);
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
