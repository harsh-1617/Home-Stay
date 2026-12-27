import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';
import ProtectedRoute from '../src/components/ProtectedRoute.jsx';
import { useAuth } from '../src/context/AuthContext.jsx';

vi.mock('../src/context/AuthContext.jsx', () => ({
  useAuth: vi.fn(),
}));

function LoginProbe() {
  const location = useLocation();
  const from = location.state?.from;
  return (
    <div>
      Login page from={from ? `${from.pathname}${from.search || ''}` : 'none'}
    </div>
  );
}

function renderProtected({ roles, initialEntry = '/protected' } = {}) {
  return render(
    <MemoryRouter initialEntries={[initialEntry]}>
      <Routes>
        <Route path="/" element={<div>Home page</div>} />
        <Route path="/login" element={<LoginProbe />} />
        <Route element={<ProtectedRoute roles={roles} />}>
          <Route path="/protected" element={<div>Protected content</div>} />
        </Route>
      </Routes>
    </MemoryRouter>,
  );
}

describe('ProtectedRoute', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('shows a loading status while the session is being restored', () => {
    useAuth.mockReturnValue({ user: null, loading: true });

    renderProtected();

    expect(screen.getByRole('status')).toHaveTextContent('Checking session...');
    expect(screen.queryByText('Protected content')).not.toBeInTheDocument();
  });

  it('redirects guests to login and preserves the attempted path', () => {
    useAuth.mockReturnValue({ user: null, loading: false });

    renderProtected({ initialEntry: '/protected?x=1' });

    expect(screen.getByText('Login page from=/protected?x=1')).toBeInTheDocument();
    expect(screen.queryByText('Protected content')).not.toBeInTheDocument();
  });

  it('renders the route for any logged-in user when no roles are required', () => {
    useAuth.mockReturnValue({ user: { role: 'STUDENT' }, loading: false });

    renderProtected();

    expect(screen.getByText('Protected content')).toBeInTheDocument();
  });

  it('redirects logged-in users without an allowed role', () => {
    useAuth.mockReturnValue({ user: { role: 'STUDENT' }, loading: false });

    renderProtected({ roles: ['OWNER'] });

    expect(screen.getByText('Home page')).toBeInTheDocument();
    expect(screen.queryByText('Protected content')).not.toBeInTheDocument();
  });

  it('allows logged-in users with an allowed role', () => {
    useAuth.mockReturnValue({ user: { role: 'OWNER' }, loading: false });

    renderProtected({ roles: ['OWNER'] });

    expect(screen.getByText('Protected content')).toBeInTheDocument();
  });
});
