const STATUS_LABELS = {
  draft: '待开始',
  recording: '录制中',
  script_review: '待转 DSL',
  converted: '已转 DSL',
  failed: '转换失败'
};

const MODE_LABELS = {
  manual: '手动',
  ai: 'AI'
};

const STEP_STATUS_LABELS = {
  ok: '有效',
  warn: '待确认',
  bad: '失败'
};

const ACTION_LABELS = {
  start: '开始录制',
  stop: '停止录制',
  convert: '转 DSL',
  openDsl: '打开 DSL',
  viewRaw: '查看原稿',
  viewPytest: '查看 Pytest',
  retry: '重新录制',
  viewLog: '查看日志',
  view: '查看'
};

export function statusLabel(status) {
  return STATUS_LABELS[status] || status || '-';
}

export function modeLabel(mode) {
  return MODE_LABELS[mode] || mode || '-';
}

export function stepStatusLabel(status) {
  return STEP_STATUS_LABELS[status] || status || '-';
}

export function actionLabel(action) {
  return ACTION_LABELS[action] || action || '-';
}

export function availableRecordingActions(recording) {
  const status = recording?.status;
  if (status === 'draft') {
    return ['start', 'view'];
  }
  if (status === 'recording') {
    return ['stop', 'view'];
  }
  if (status === 'script_review') {
    return ['convert', 'viewRaw', 'viewPytest', 'view'];
  }
  if (status === 'converted') {
    return ['openDsl', 'viewRaw', 'viewPytest', 'view'];
  }
  if (status === 'failed') {
    return ['retry', 'viewLog', 'view'];
  }
  return ['view'];
}

export function buildCapturePolicy(selectedOptions = []) {
  const selections = new Set(selectedOptions);
  return {
    screenshots: selections.has('screenshots') ? 'key_only' : 'none',
    domSnapshots: selections.has('domSnapshots') ? 'key_only' : 'none',
    fullVideo: selections.has('fullVideo')
  };
}
