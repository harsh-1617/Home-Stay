import { describe, it, expect, vi, beforeEach } from 'vitest';
import client, { clearAccessToken, getAccessToken, setAccessToken } from '../src/api/client.js';

function headerValue(config, name) {
  const headers = config.headers;
  if (!headers) return undefined;
  if (typeof headers.get === 'function') {
    return headers.get(name) ?? undefined;
  }
  return headers[name];
}

function reply(config, status, data) {
  if (status >= 200 && status < 300) {
    return {
      data,
      status,
      statusText: 'OK',
      headers: {},
      config,
    };
  }
  const error = new Error(`Request failed with status code ${status}`);
  error.config = config;
  error.response = { data, status, statusText: 'Error', headers: {}, config };
  throw error;
}

describe('api client auth interceptors', () => {
  beforeEach(() => {
    clearAccessToken();
  });

  it('adds the in-memory bearer token to requests', async () => {
    const adapter = vi.fn(async (config) => reply(config, 200, { ok: true }));
    client.defaults.adapter = adapter;
    setAccessToken('token-1');

    const result = await client.get('/listings');

    expect(result.data).toEqual({ ok: true });
    expect(adapter).toHaveBeenCalledTimes(1);
    expect(headerValue(adapter.mock.calls[0][0], 'Authorization')).toBe('Bearer token-1');
  });

  it('refreshes once on 401 and retries the original request with the new token', async () => {
    const calls = [];
    const adapter = vi.fn(async (config) => {
      const auth = headerValue(config, 'Authorization');
      calls.push({ url: config.url, auth });
      if (config.url === '/auth/refresh') {
        return reply(config, 200, { accessToken: 'fresh-token' });
      }
      if (auth === 'Bearer fresh-token') {
        return reply(config, 200, { content: ['ok'] });
      }
      return reply(config, 401, { message: 'Unauthorized' });
    });
    client.defaults.adapter = adapter;
    setAccessToken('expired-token');

    const result = await client.get('/listings');

    expect(result.data).toEqual({ content: ['ok'] });
    expect(adapter).toHaveBeenCalledTimes(3);
    expect(calls[0]).toEqual({ url: '/listings', auth: 'Bearer expired-token' });
    expect(calls[1]).toEqual({ url: '/auth/refresh', auth: undefined });
    expect(calls[2]).toEqual({ url: '/listings', auth: 'Bearer fresh-token' });
    expect(getAccessToken()).toBe('fresh-token');
  });

  it('coalesces parallel 401 refresh attempts into one refresh request', async () => {
    let refreshCalls = 0;
    const adapter = vi.fn(async (config) => {
      const auth = headerValue(config, 'Authorization');
      if (config.url === '/auth/refresh') {
        refreshCalls += 1;
        return reply(config, 200, { accessToken: 'fresh-token' });
      }
      if (auth === 'Bearer fresh-token') {
        return reply(config, 200, { url: config.url });
      }
      return reply(config, 401, { message: 'Unauthorized' });
    });
    client.defaults.adapter = adapter;
    setAccessToken('expired-token');

    const [first, second] = await Promise.all([client.get('/a'), client.get('/b')]);

    expect(first.data).toEqual({ url: '/a' });
    expect(second.data).toEqual({ url: '/b' });
    expect(refreshCalls).toBe(1);
    expect(adapter).toHaveBeenCalledTimes(5);
  });

  it('does not try to refresh when login itself returns 401', async () => {
    const calls = [];
    const adapter = vi.fn(async (config) => {
      calls.push(config.url);
      return reply(config, 401, { message: 'Invalid email or password' });
    });
    client.defaults.adapter = adapter;

    await expect(
      client.post('/auth/login', { email: 'student@example.com', password: 'wrong' }),
    ).rejects.toMatchObject({ response: { status: 401 } });

    expect(calls).toEqual(['/auth/login']);
    expect(getAccessToken()).toBeNull();
  });
});
