import test from 'node:test';
import assert from 'node:assert/strict';

const authApiUrl = new URL('../src/services/authApi.js', import.meta.url);
const apiClientUrl = new URL('../src/services/apiClient.js', import.meta.url);

async function loadAuthApi() {
  return import(authApiUrl.href).catch(() => ({}));
}

async function resetCsrfToken() {
  const { setCsrfToken } = await import(apiClientUrl.href).catch(() => ({}));
  setCsrfToken?.(null);
}

function loginFetcher(loginResponse) {
  return async (url) => {
    if (url === '/api/auth/csrf') {
      return {
        ok: true,
        status: 200,
        json: async () => ({ success: true, data: { headerName: 'X-CSRF-TOKEN', token: 'test-csrf-token' } })
      };
    }
    return loginResponse;
  };
}

test('bootstrapAuthentication gets CSRF before requesting the current user', async () => {
  const { bootstrapAuthentication } = await loadAuthApi();
  assert.equal(typeof bootstrapAuthentication, 'function');
  await resetCsrfToken();

  const calls = [];
  const currentUser = { id: 'user_1', username: 'qa-user', name: 'QA User' };
  const fetcher = async (url, options = {}) => {
    calls.push({ url, options });
    if (url === '/api/auth/csrf') {
      return {
        ok: true,
        status: 200,
        json: async () => ({ success: true, data: { headerName: 'X-CSRF-TOKEN', token: 'test-csrf-token' } })
      };
    }
    return { ok: true, status: 200, json: async () => ({ success: true, data: currentUser }) };
  };

  assert.deepEqual(await bootstrapAuthentication(fetcher), currentUser);
  assert.deepEqual(calls.map((call) => call.url), ['/api/auth/csrf', '/api/auth/me']);
});

test('login posts credentials through the credentialed API client and returns the current user', async () => {
  const { login } = await loadAuthApi();
  assert.equal(typeof login, 'function');
  await resetCsrfToken();

  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, options });
    if (url === '/api/auth/csrf') {
      return {
        ok: true,
        status: 200,
        json: async () => ({ success: true, data: { headerName: 'X-CSRF-TOKEN', token: 'test-csrf-token' } })
      };
    }
    return {
      ok: true,
      status: 200,
      json: async () => ({ success: true, data: { id: 'user_1', username: 'qa-user' } })
    };
  };

  const user = await login({ username: 'qa-user', password: 'test-password' }, fetcher);

  assert.equal(user.username, 'qa-user');
  assert.deepEqual(calls.map((call) => call.url), ['/api/auth/csrf', '/api/auth/login']);
  assert.equal(calls[1].options.method, 'POST');
  assert.equal(calls[1].options.credentials, 'include');
  assert.equal(JSON.parse(calls[1].options.body).username, 'qa-user');
  assert.equal(typeof JSON.parse(calls[1].options.body).password, 'string');
});

test('logout posts through the API client with the in-memory CSRF header', async () => {
  const { logout } = await loadAuthApi();
  assert.equal(typeof logout, 'function');
  await resetCsrfToken();

  const calls = [];
  const fetcher = async (url, options = {}) => {
    calls.push({ url, options });
    if (url === '/api/auth/csrf') {
      return {
        ok: true,
        status: 200,
        json: async () => ({ success: true, data: { headerName: 'X-CSRF-TOKEN', token: 'test-csrf-token' } })
      };
    }
    return { ok: true, status: 200, json: async () => ({ success: true, data: null }) };
  };

  await logout(fetcher);

  assert.deepEqual(calls.map((call) => call.url), ['/api/auth/csrf', '/api/auth/logout']);
  assert.equal(calls[1].options.method, 'POST');
  assert.equal(calls[1].options.credentials, 'include');
});

test('login rejects malformed authentication JSON with a Chinese protocol error', async () => {
  const { login } = await loadAuthApi();
  await resetCsrfToken();
  const fetcher = loginFetcher({
    ok: true,
    status: 200,
    json: async () => { throw new SyntaxError('Unexpected token'); }
  });

  await assert.rejects(
    login({ username: 'qa-user', password: 'test-password' }, fetcher),
    /认证服务返回异常，请稍后重试/
  );
});

test('login does not trust Chinese text from a JSON parser failure', async () => {
  const { login } = await loadAuthApi();
  await resetCsrfToken();
  const rawParserMessage = 'SyntaxError: Unexpected token < in <html>中文登录失败</html>';
  const fetcher = loginFetcher({
    ok: true,
    status: 200,
    json: async () => { throw new SyntaxError(rawParserMessage); }
  });

  await assert.rejects(
    login({ username: 'qa-user', password: 'test-password' }, fetcher),
    (error) => {
      assert.equal(error.message, '认证服务返回异常，请稍后重试');
      assert.doesNotMatch(error.message, /SyntaxError|<html>|中文登录失败/);
      return true;
    }
  );
});

test('login normalizes an HTTP failure without a Chinese message', async () => {
  const { login } = await loadAuthApi();
  await resetCsrfToken();
  const fetcher = loginFetcher({
    ok: false,
    status: 500,
    json: async () => ({ success: false, message: 'Internal Server Error' })
  });

  await assert.rejects(
    login({ username: 'qa-user', password: 'test-password' }, fetcher),
    /认证请求失败，请稍后重试/
  );
});

test('login preserves a Chinese backend business message', async () => {
  const { login } = await loadAuthApi();
  await resetCsrfToken();
  const fetcher = loginFetcher({
    ok: false,
    status: 401,
    json: async () => ({ success: false, message: '用户名或密码错误' })
  });

  await assert.rejects(
    login({ username: 'qa-user', password: 'test-password' }, fetcher),
    (error) => error.message === '用户名或密码错误'
  );
});

test('login normalizes transport failures instead of exposing raw English errors', async () => {
  const { login } = await loadAuthApi();
  await resetCsrfToken();

  await assert.rejects(
    login({ username: 'qa-user', password: 'test-password' }, async () => {
      throw new TypeError('Failed to fetch');
    }),
    /认证请求失败，请稍后重试/
  );
});
