import test from 'node:test';
import assert from 'node:assert/strict';
import {
  exportReport,
  fallbackReportCenter,
  fetchReportDetail,
  fetchReportFailures,
  fetchReportList,
  fetchReportOverview,
  fetchReportTrends
} from '../src/services/reportApi.js';

test('fetchReportOverview unwraps report center summary', async () => {
  const result = await fetchReportOverview({ dateRange: 'last7days' }, async () => ({
    ok: true,
    json: async () => ({
      success: true,
      data: {
        tabs: [{ key: 'overview', label: '测试总览' }],
        metrics: [{ label: '执行任务', value: '35', tone: 'blue' }],
        resultDistribution: [{ label: '通过', value: 398, percentage: 87.28 }],
        failureTop5: [{ id: 'fail_login', name: '输入用户名', executionTaskId: 'exec_login' }],
        filterOptions: { appOptions: [{ value: 'app_shop', label: '电商系统' }] }
      }
    })
  }));

  assert.equal(result.fromFallback, false);
  assert.equal(result.metrics[0].value, '35');
  assert.equal(result.failureTop5[0].executionTaskId, 'exec_login');
});

test('fetchReportOverview returns seeded fallback when API fails', async () => {
  const result = await fetchReportOverview({}, async () => {
    throw new Error('backend unavailable');
  });

  assert.equal(result.fromFallback, true);
  assert.equal(result.metrics[0].value, fallbackReportCenter.metrics[0].value);
  assert.ok(result.failureTop5.length >= 5);
});

test('report API actions call detailed design endpoints', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method || 'GET', body: options.body && JSON.parse(options.body) });
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          points: [{ date: '06-12', passRate: 84.2 }],
          items: [{ id: 'fail_login' }],
          exportId: 'export_pdf_001',
          status: 'ready'
        }
      })
    };
  };

  await fetchReportOverview({ dateRange: 'last7days', appId: 'app_shop' }, fetcher);
  await fetchReportTrends({ dateRange: 'last7days' }, fetcher);
  await fetchReportFailures({ status: 'failed' }, fetcher);
  await fetchReportList({ appId: 'app_001', status: 'success' }, fetcher);
  await fetchReportDetail('report_order_checkout', fetcher);
  await exportReport({ format: 'pdf', dateRange: 'last7days' }, fetcher);

  assert.deepEqual(calls.map((call) => `${call.method} ${call.url}`), [
    'GET /api/reports/overview?dateRange=last7days&appId=app_shop',
    'GET /api/reports/trends?dateRange=last7days',
    'GET /api/reports/failures?status=failed',
    'GET /api/reports/list?appId=app_001&status=success',
    'GET /api/reports/report_order_checkout',
    'POST /api/reports/export'
  ]);
  assert.equal(calls[5].body.format, 'pdf');
});
