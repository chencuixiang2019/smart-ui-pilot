import test from 'node:test';
import assert from 'node:assert/strict';
import {
  actionLabel,
  availableRecordingActions,
  availableRecordingMoreActions,
  buildPaginationPages,
  buildCapturePolicy,
  isNativeCodegenLaunchUrl,
  modeLabel,
  paginateItems,
  recordingStatusLabel,
  statusLabel,
  stepStatusLabel,
  versionArtifactUrl
} from '../src/services/recordingPresentation.js';

test('statusLabel maps recording lifecycle states to Chinese UI labels', () => {
  assert.equal(statusLabel('draft'), '待开始');
  assert.equal(statusLabel('recording'), '探索中');
  assert.equal(statusLabel('script_review'), '待人工确认');
  assert.equal(statusLabel('converted'), '已转 DSL');
  assert.equal(statusLabel('failed'), '转换失败');
  assert.equal(statusLabel('unknown'), 'unknown');
});

test('recordingStatusLabel reflects script confirmation without changing lifecycle status', () => {
  assert.equal(recordingStatusLabel({ status: 'script_review', scriptConfirmed: true }), '已确认');
  assert.equal(recordingStatusLabel({ status: 'script_review', scriptConfirmed: false }), '待人工确认');
  assert.equal(recordingStatusLabel({ status: 'converted', scriptConfirmed: true }), '已转 DSL');
  assert.equal(recordingStatusLabel(null), '-');
});

test('availableRecordingActions exposes primary actions by lifecycle status', () => {
  assert.deepEqual(availableRecordingActions({ status: 'draft' }), ['start', 'view']);
  assert.deepEqual(availableRecordingActions({ status: 'recording' }), ['view', 'stop']);
  assert.deepEqual(availableRecordingActions({ status: 'script_review' }), ['review']);
  assert.deepEqual(availableRecordingActions({ status: 'converted' }), ['view', 'more']);
  assert.deepEqual(availableRecordingActions({ status: 'failed' }), ['diagnose', 'retry']);
  assert.deepEqual(availableRecordingActions({ status: 'unknown' }), ['view']);
  assert.deepEqual(availableRecordingActions(null), []);
});

test('availableRecordingMoreActions keeps asset management actions under more', () => {
  assert.deepEqual(availableRecordingMoreActions({ status: 'converted' }), ['edit', 'copy', 'delete']);
  assert.deepEqual(availableRecordingMoreActions(null), []);
});

test('actionLabel names recording list lifecycle actions explicitly', () => {
  assert.equal(actionLabel('view'), '查看');
  assert.equal(actionLabel('start'), '开始');
  assert.equal(actionLabel('stop'), '停止');
  assert.equal(actionLabel('review'), '审核');
  assert.equal(actionLabel('convert'), '转 DSL');
  assert.equal(actionLabel('diagnose'), '诊断');
  assert.equal(actionLabel('retry'), '重试');
  assert.equal(actionLabel('more'), '更多');
  assert.equal(actionLabel('edit'), '编辑');
  assert.equal(actionLabel('copy'), '复制');
  assert.equal(actionLabel('delete'), '删除');
});

test('labels and capture policy normalize modal selections', () => {
  assert.equal(modeLabel('manual'), '手动');
  assert.equal(modeLabel('ai'), 'AI');
  assert.equal(stepStatusLabel('warn'), '待确认');
  assert.deepEqual(buildCapturePolicy(), {
    screenshots: 'none',
    domSnapshots: 'none',
    fullVideo: true
  });
  assert.deepEqual(buildCapturePolicy(['fullVideo']), {
    screenshots: 'none',
    domSnapshots: 'none',
    fullVideo: true
  });
  assert.deepEqual(buildCapturePolicy(['screenshots', 'domSnapshots']), {
    screenshots: 'none',
    domSnapshots: 'none',
    fullVideo: true
  });
});

test('isNativeCodegenLaunchUrl only accepts the AI TestPilot local protocol', () => {
  assert.equal(isNativeCodegenLaunchUrl('aitestpilot-codegen://launch?script=codegen.cmd'), true);
  assert.equal(isNativeCodegenLaunchUrl('playwright-codegen://record/rec_1001'), false);
  assert.equal(isNativeCodegenLaunchUrl('https://example.com'), false);
  assert.equal(isNativeCodegenLaunchUrl(null), false);
});

test('versionArtifactUrl forces validation video reload after each execution', () => {
  assert.equal(
    versionArtifactUrl('/artifacts/videos/rec_1002/validation.webm', '2026-07-23 08:40:00'),
    '/artifacts/videos/rec_1002/validation.webm?v=2026-07-23%2008%3A40%3A00'
  );
  assert.equal(versionArtifactUrl('/artifacts/video.webm?download=1', 'run-2'), '/artifacts/video.webm?download=1&v=run-2');
  assert.equal(versionArtifactUrl('', 'run-2'), '');
});

test('paginateItems slices recording rows and clamps invalid pages', () => {
  const rows = Array.from({ length: 12 }, (_, index) => ({ id: `rec_${index + 1}` }));

  const thirdPage = paginateItems(rows, 3, 5);
  assert.deepEqual(thirdPage.items.map((row) => row.id), ['rec_11', 'rec_12']);
  assert.equal(thirdPage.currentPage, 3);
  assert.equal(thirdPage.totalPages, 3);
  assert.equal(thirdPage.total, 12);

  const firstPage = paginateItems(rows, 0, 5);
  assert.equal(firstPage.currentPage, 1);
  assert.deepEqual(firstPage.items.map((row) => row.id), ['rec_1', 'rec_2', 'rec_3', 'rec_4', 'rec_5']);

  const lastPage = paginateItems(rows, 99, 5);
  assert.equal(lastPage.currentPage, 3);
  assert.deepEqual(lastPage.items.map((row) => row.id), ['rec_11', 'rec_12']);
});

test('buildPaginationPages keeps a compact numeric window', () => {
  assert.deepEqual(buildPaginationPages(1, 1), [1]);
  assert.deepEqual(buildPaginationPages(1, 8), [1, 2, 3, 4, 5]);
  assert.deepEqual(buildPaginationPages(4, 8), [2, 3, 4, 5, 6]);
  assert.deepEqual(buildPaginationPages(8, 8), [4, 5, 6, 7, 8]);
});
