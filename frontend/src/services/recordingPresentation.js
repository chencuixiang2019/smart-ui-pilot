const STATUS_LABELS = {
  draft: '待开始',
  recording: '探索中',
  script_review: '待人工确认',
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
  start: '开始',
  stop: '停止',
  review: '审核',
  convert: '转 DSL',
  diagnose: '诊断',
  retry: '重试',
  view: '查看',
  more: '更多',
  edit: '编辑',
  copy: '复制',
  delete: '删除'
};

export function statusLabel(status) {
  return STATUS_LABELS[status] || status || '-';
}

export function recordingStatusLabel(recording) {
  if (recording?.status === 'script_review' && recording.scriptConfirmed) {
    return '已确认';
  }
  return statusLabel(recording?.status);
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
  if (!recording) {
    return [];
  }

  const status = recording.status;
  if (status === 'draft') {
    return ['start', 'view'];
  }
  if (status === 'recording') {
    return ['view', 'stop'];
  }
  if (status === 'script_review') {
    return ['review'];
  }
  if (status === 'converted') {
    return ['view', 'more'];
  }
  if (status === 'failed') {
    return ['diagnose', 'retry'];
  }

  return ['view'];
}

export function availableRecordingMoreActions(recording) {
  return recording ? ['edit', 'copy', 'delete'] : [];
}

export function buildCapturePolicy() {
  return {
    screenshots: 'none',
    domSnapshots: 'none',
    fullVideo: true
  };
}

export function isNativeCodegenLaunchUrl(value) {
  return typeof value === 'string' && value.startsWith('aitestpilot-codegen://');
}

export function versionArtifactUrl(url, version) {
  if (!url) {
    return '';
  }
  const separator = url.includes('?') ? '&' : '?';
  return `${url}${separator}v=${encodeURIComponent(String(version || Date.now()))}`;
}

export function paginateItems(items = [], page = 1, pageSize = 5) {
  const source = Array.isArray(items) ? items : [];
  const safePageSize = Math.max(1, Number(pageSize) || 5);
  const total = source.length;
  const totalPages = Math.max(1, Math.ceil(total / safePageSize));
  const requestedPage = Number(page) || 1;
  const currentPage = Math.min(Math.max(1, requestedPage), totalPages);
  const startIndex = (currentPage - 1) * safePageSize;
  const endIndex = Math.min(startIndex + safePageSize, total);

  return {
    items: source.slice(startIndex, endIndex),
    currentPage,
    pageSize: safePageSize,
    total,
    totalPages,
    startIndex,
    endIndex
  };
}

export function buildPaginationPages(currentPage, totalPages, maxVisible = 5) {
  const safeTotal = Math.max(1, Number(totalPages) || 1);
  const visibleCount = Math.max(1, Math.min(Number(maxVisible) || 5, safeTotal));
  const safeCurrent = Math.min(Math.max(1, Number(currentPage) || 1), safeTotal);
  let start = safeCurrent - Math.floor(visibleCount / 2);
  start = Math.max(1, Math.min(start, safeTotal - visibleCount + 1));

  return Array.from({ length: visibleCount }, (_, index) => start + index);
}
