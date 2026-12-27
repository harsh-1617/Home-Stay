import { describe, it, expect, vi, beforeEach } from 'vitest';
import client, {
  clearAccessToken,
  refreshAccessToken,
  setAccessToken,
} from '../src/api/client.js';
import { login, logout, me, refresh, signup, updateProfile } from '../src/services/authService.js';

vi.mock('../src/api/client.js', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    patch: vi.fn(),
  },
  clearAccessToken: vi.fn(),
  refreshAccessToken: vi.fn(),
  setAccessToken: vi.fn(),
}));

describe('authService', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('signup posts the payload and returns the created user', async () => {
    const payload = {
      fullName: 'Aarav Shah',
      email: 'aarav@example.com',
      phone: '9876543210',
      role: 'STUDENT',
      collegeName: null,
      password: 'password123',
    };
    client.post.mockResolvedValue({ data: { id: 'user-1', email: 'aarav@example.com' } });

    const result = await signup(payload);

    expect(client.post).toHaveBeenCalledWith('/auth/signup', payload);
    expect(result).toEqual({ id: 'user-1', email: 'aarav@example.com' });
    expect(setAccessToken).not.toHaveBeenCalled();
  });

  it('login stores the access token in memory and returns the response', async () => {
    client.post.mockResolvedValue({ data: { accessToken: 'access-1' } });

    const result = await login({ email: 'student@example.com', password: 'password123' });

    expect(client.post).toHaveBeenCalledWith('/auth/login', {
      email: 'student@example.com',
      password: 'password123',
    });
    expect(setAccessToken).toHaveBeenCalledWith('access-1');
    expect(result).toEqual({ accessToken: 'access-1' });
  });

  it('refresh delegates to the shared refresh helper', async () => {
    refreshAccessToken.mockResolvedValue({ accessToken: 'access-2' });

    const result = await refresh();

    expect(refreshAccessToken).toHaveBeenCalledTimes(1);
    expect(result).toEqual({ accessToken: 'access-2' });
  });

  it('me fetches the current user from /auth/me', async () => {
    client.get.mockResolvedValue({ data: { email: 'student@example.com' } });

    const result = await me();

    expect(client.get).toHaveBeenCalledWith('/auth/me');
    expect(result).toEqual({ email: 'student@example.com' });
  });

  it('updateProfile patches the allowed fields on /auth/me', async () => {
    const payload = { fullName: 'Aarav Shah', phone: '9000000000', collegeName: null };
    client.patch.mockResolvedValue({ data: { email: 'student@example.com', ...payload } });

    const result = await updateProfile(payload);

    expect(client.patch).toHaveBeenCalledWith('/auth/me', payload);
    expect(result).toEqual({ email: 'student@example.com', ...payload });
  });

  it('logout posts to /auth/logout and clears the token even on failure', async () => {
    client.post.mockResolvedValue({ data: '' });

    await logout();
    expect(client.post).toHaveBeenCalledWith('/auth/logout');
    expect(clearAccessToken).toHaveBeenCalledTimes(1);

    client.post.mockRejectedValueOnce(new Error('network'));
    await expect(logout()).rejects.toThrow('network');
    expect(clearAccessToken).toHaveBeenCalledTimes(2);
  });
});
