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

export function statusLabel(status) {
  return STATUS_LABELS[status] || status || '-';
}

export function modeLabel(mode) {
  return MODE_LABELS[mode] || mode || '-';
}

export function stepStatusLabel(status) {
  return STEP_STATUS_LABELS[status] || status || '-';
}

export function availableRecordingActions(recording) {
  const status = recording?.status;
  if (status === 'recording') {
    return ['view', 'stop'];
  }
  if (status === 'script_review') {
    return ['view', 'convert'];
  }
  if (status === 'converted') {
    return ['view', 'openDsl'];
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
