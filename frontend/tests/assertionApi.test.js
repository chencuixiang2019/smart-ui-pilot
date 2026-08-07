import test from 'node:test';
import assert from 'node:assert/strict';
import {
  createAssertionRule,
  deleteAssertionRule,
  fallbackAssertionCenter,
  fetchAssertionCenter,
  fetchAssertionReferences,
  fetchAssertionRule,
  updateAssertionRule,
  validateAssertionExpression
} from '../src/services/assertionApi.js';

test('fetchAssertionCenter unwraps assertion center summary', async () => {
  const result = await fetchAssertionCenter(async () => ({
    ok: true,
    json: async () => ({
      success: true,
      data: {
        tabs: [{ key: 'all', label: '全部断言' }],
        metrics: [{ label: '断言总数', value: '34' }],
        rules: [{ id: 'assert_page_title', name: '页面标题断言', type: 'page_title' }],
        selectedRule: { id: 'assert_page_title', expression: 'page.title == "首页"' },
        typeOptions: [{ value: 'page_title', label: '页面标题' }]
      }
    })
  }));

  assert.equal(result.fromFallback, false);
  assert.equal(result.rules[0].name, '页面标题断言');
  assert.equal(result.selectedRule.id, 'assert_page_title');
  assert.equal(result.typeOptions[0].value, 'page_title');
});

test('fetchAssertionCenter returns seeded fallback when API fails', async () => {
  const result = await fetchAssertionCenter(async () => {
    throw new Error('backend unavailable');
  });

  assert.equal(result.fromFallback, true);
  assert.equal(result.rules.length, fallbackAssertionCenter.rules.length);
  assert.equal(result.selectedRule.id, fallbackAssertionCenter.selectedRule.id);
});

test('assertion API actions call detailed design endpoints', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method || 'GET', body: options.body && JSON.parse(options.body) });
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'assert_created',
          valid: true,
          validationStatus: 'passed',
          totalReferences: 0,
          deleted: true
        }
      })
    };
  };

  await fetchAssertionCenter(fetcher);
  await fetchAssertionRule('assert_page_title', fetcher);
  await createAssertionRule({ name: '页面标题断言' }, fetcher);
  await updateAssertionRule('assert_page_title', { expression: 'page.title == "首页"' }, fetcher);
  await validateAssertionExpression({ type: 'page_title', expression: 'page.title == "首页"' }, fetcher);
  await fetchAssertionReferences('assert_page_title', fetcher);
  await deleteAssertionRule('assert_page_title', fetcher);

  assert.deepEqual(calls.map((call) => `${call.method} ${call.url}`), [
    'GET /api/assertions',
    'GET /api/assertions/assert_page_title',
    'POST /api/assertions',
    'PUT /api/assertions/assert_page_title',
    'POST /api/assertions/validate',
    'GET /api/assertions/assert_page_title/references',
    'DELETE /api/assertions/assert_page_title'
  ]);
});
