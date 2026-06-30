import test from 'node:test';
import assert from 'node:assert/strict';
import {
  convertRecordingToDsl,
  createAndStartManualRecording,
  fetchRecordingCenter,
  startRecording,
  stopRecording
} from '../src/services/recordingApi.js';

test('fetchRecordingCenter unwraps API summary', async () => {
  const result = await fetchRecordingCenter(async () => ({
    ok: true,
    json: async () => ({
      success: true,
      data: {
        metrics: [{ label: '总录制数', value: '90' }],
        recordings: [{ id: 'rec_1', recordingName: '登录流程录制' }],
        selectedRecording: null
      }
    })
  }));

  assert.equal(result.fromFallback, false);
  assert.equal(result.metrics[0].value, '90');
  assert.equal(result.recordings[0].recordingName, '登录流程录制');
});

test('fetchRecordingCenter returns fallback data when API fails', async () => {
  const result = await fetchRecordingCenter(async () => {
    throw new Error('backend unavailable');
  });

  assert.equal(result.fromFallback, true);
  assert.ok(result.recordings.length >= 1);
  assert.equal(result.selectedRecording.steps[0].actionType, 'navigate');
});

test('createAndStartManualRecording posts create then start', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, method: options.method || 'GET', body: options.body });
    if (url === '/api/recordings') {
      return {
        ok: true,
        json: async () => ({ success: true, data: { id: 'rec_100', status: 'draft' } })
      };
    }
    return {
      ok: true,
      json: async () => ({ success: true, data: { id: 'rec_100', status: 'recording' } })
    };
  };

  const result = await createAndStartManualRecording({
    appId: 'app_001',
    envId: 'env_test',
    recordingName: '手动操作录制',
    startUrl: 'https://test.shop.com/login',
    browserType: 'chromium',
    capturePolicy: { screenshots: 'key_only', domSnapshots: 'key_only', fullVideo: false }
  }, fetcher);

  assert.equal(result.status, 'recording');
  assert.deepEqual(calls.map((call) => `${call.method} ${call.url}`), [
    'POST /api/recordings',
    'POST /api/recordings/rec_100/start'
  ]);
});

test('stopRecording and convertRecordingToDsl call lifecycle endpoints', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push(`${options.method || 'GET'} ${url}`);
    const converted = url.endsWith('/convert-dsl');
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'rec_100',
          status: converted ? 'converted' : 'script_review',
          dslScriptId: converted ? 'dsl_rec_100' : null
        }
      })
    };
  };

  const stopped = await stopRecording('rec_100', fetcher);
  const converted = await convertRecordingToDsl('rec_100', fetcher);

  assert.equal(stopped.status, 'script_review');
  assert.equal(converted.dslScriptId, 'dsl_rec_100');
  assert.deepEqual(calls, [
    'POST /api/recordings/rec_100/stop',
    'POST /api/recordings/rec_100/convert-dsl'
  ]);
});

test('startRecording calls the existing lifecycle start endpoint', async () => {
  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push(`${options.method || 'GET'} ${url}`);
    return {
      ok: true,
      json: async () => ({
        success: true,
        data: {
          id: 'rec_100',
          status: 'recording',
          codegenLaunchStatus: 'started'
        }
      })
    };
  };

  const started = await startRecording('rec_100', fetcher);

  assert.equal(started.status, 'recording');
  assert.equal(started.codegenLaunchStatus, 'started');
  assert.deepEqual(calls, ['POST /api/recordings/rec_100/start']);
});
