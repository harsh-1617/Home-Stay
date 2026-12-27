import { describe, it, expect, vi, beforeEach } from 'vitest';
import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { AuthProvider, useAuth } from '../src/context/AuthContext.jsx';
import * as authService from '../src/services/authService.js';

vi.mock('../src/services/authService.js', () => ({
  refresh: vi.fn(),
  me: vi.fn(),
  login: vi.fn(),
  signup: vi.fn(),
  logout: vi.fn(),
  updateProfile: vi.fn(),
}));

function Consumer() {
  const { user, accessToken, loading, login, signup, logout, updateProfile } = useAuth();

  return (
    <div>
      <span data-testid="loading">{String(loading)}</span>
      <span data-testid="user">{user ? user.email : 'guest'}</span>
      <span data-testid="token">{accessToken || 'none'}</span>
      <button type="button" onClick={() => login({ email: 'student@example.com', password: 'pw' })}>
        login
      </button>
      <button
        type="button"
        onClick={() =>
          signup({
            email: 'new@example.com',
            password: 'password123',
            fullName: 'New User',
          }).catch(() => {})
        }
      >
        signup
      </button>
      <button type="button" onClick={() => logout()}>
        logout
      </button>
      <button
        type="button"
        onClick={() =>
          updateProfile({ fullName: 'Updated Name', phone: '9000000000', collegeName: null })
        }
      >
        update-profile
      </button>
    </div>
  );
}

function renderProvider() {
  return render(
    <AuthProvider>
      <Consumer />
    </AuthProvider>,
  );
}

describe('AuthContext', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('restores the session on load using refresh then /me', async () => {
    authService.refresh.mockResolvedValue({ accessToken: 'token-1' });
    authService.me.mockResolvedValue({ email: 'student@example.com' });

    renderProvider();

    expect(await screen.findByText('student@example.com')).toBeInTheDocument();
    expect(screen.getByTestId('token')).toHaveTextContent('token-1');
    expect(screen.getByTestId('loading')).toHaveTextContent('false');
    expect(authService.refresh).toHaveBeenCalledTimes(1);
    expect(authService.me).toHaveBeenCalledTimes(1);
  });

  it('finishes loading as guest when refresh fails', async () => {
    authService.refresh.mockRejectedValue(new Error('no cookie'));

    renderProvider();

    await waitFor(() => expect(screen.getByTestId('loading')).toHaveTextContent('false'));
    expect(screen.getByTestId('user')).toHaveTextContent('guest');
    expect(screen.getByTestId('token')).toHaveTextContent('none');
    expect(authService.me).not.toHaveBeenCalled();
  });

  it('logs in, stores the token in state and loads the current user', async () => {
    authService.refresh.mockRejectedValue(new Error('no cookie'));
    authService.login.mockResolvedValue({ accessToken: 'token-2' });
    authService.me.mockResolvedValue({ email: 'student@example.com' });

    renderProvider();
    await waitFor(() => expect(screen.getByTestId('loading')).toHaveTextContent('false'));

    fireEvent.click(screen.getByRole('button', { name: 'login' }));

    expect(await screen.findByText('student@example.com')).toBeInTheDocument();
    expect(screen.getByTestId('token')).toHaveTextContent('token-2');
    expect(authService.login).toHaveBeenCalledWith({
      email: 'student@example.com',
      password: 'pw',
    });
  });

  it('signs up and then logs in with the new credentials', async () => {
    authService.refresh.mockRejectedValue(new Error('no cookie'));
    authService.signup.mockResolvedValue({ id: 'user-1' });
    authService.login.mockResolvedValue({ accessToken: 'token-3' });
    authService.me.mockResolvedValue({ email: 'new@example.com' });

    renderProvider();
    await waitFor(() => expect(screen.getByTestId('loading')).toHaveTextContent('false'));

    fireEvent.click(screen.getByRole('button', { name: 'signup' }));

    expect(await screen.findByText('new@example.com')).toBeInTheDocument();
    expect(screen.getByTestId('token')).toHaveTextContent('token-3');
    expect(authService.signup).toHaveBeenCalledWith({
      email: 'new@example.com',
      password: 'password123',
      fullName: 'New User',
    });
    expect(authService.login).toHaveBeenCalledWith({
      email: 'new@example.com',
      password: 'password123',
    });
  });

  it('clears the user on logout and on auth:expired events', async () => {
    authService.refresh.mockResolvedValue({ accessToken: 'token-1' });
    authService.me.mockResolvedValue({ email: 'student@example.com' });
    authService.logout.mockResolvedValue();

    renderProvider();
    expect(await screen.findByText('student@example.com')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'logout' }));

    await waitFor(() => expect(screen.getByTestId('user')).toHaveTextContent('guest'));
    expect(screen.getByTestId('token')).toHaveTextContent('none');
    expect(authService.logout).toHaveBeenCalledTimes(1);

    act(() => {
      window.dispatchEvent(new Event('auth:expired'));
    });
    expect(screen.getByTestId('user')).toHaveTextContent('guest');
  });

  it('updates the stored user after a profile change', async () => {
    authService.refresh.mockResolvedValue({ accessToken: 'token-1' });
    authService.me.mockResolvedValue({ email: 'student@example.com' });
    authService.updateProfile.mockResolvedValue({ email: 'new@example.com' });

    renderProvider();
    expect(await screen.findByText('student@example.com')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'update-profile' }));

    expect(await screen.findByText('new@example.com')).toBeInTheDocument();
    expect(authService.updateProfile).toHaveBeenCalledWith({
      fullName: 'Updated Name',
      phone: '9000000000',
      collegeName: null,
    });
  });
});
