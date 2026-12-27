import { describe, it, expect, vi, beforeEach } from 'vitest';
import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import Signup from '../src/pages/Signup.jsx';
import { useAuth } from '../src/context/AuthContext.jsx';

vi.mock('../src/context/AuthContext.jsx', () => ({
  useAuth: vi.fn(),
}));

function renderSignup(state) {
  return render(
    <MemoryRouter initialEntries={[{ pathname: '/signup', state }]}>
      <Routes>
        <Route path="/signup" element={<Signup />} />
        <Route path="/account" element={<div>Account page</div>} />
        <Route path="/" element={<div>Home page</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

describe('Signup page', () => {
  let signup;

  beforeEach(() => {
    signup = vi.fn();
    useAuth.mockReturnValue({ signup, user: null, loading: false });
  });

  it('only offers STUDENT and OWNER roles and enforces 8+ character passwords', () => {
    renderSignup(undefined);

    const options = within(screen.getByLabelText('I am signing up as')).getAllByRole('option');
    expect(options.map((option) => option.value)).toEqual(['STUDENT', 'OWNER']);
    expect(screen.getByLabelText('Password')).toHaveAttribute('minlength', '8');
  });

  it('submits trimmed values with the selected role and returns to the previous page', async () => {
    signup.mockResolvedValue({ id: 'user-1' });
    renderSignup({ from: { pathname: '/account', search: '', hash: '' } });

    fireEvent.change(screen.getByLabelText('Full name'), {
      target: { value: '  Aarav Shah  ' },
    });
    fireEvent.change(screen.getByLabelText('Email'), {
      target: { value: '  Aarav@Example.com  ' },
    });
    fireEvent.change(screen.getByLabelText('Phone'), {
      target: { value: ' 9876543210 ' },
    });
    fireEvent.change(screen.getByLabelText('I am signing up as'), {
      target: { value: 'OWNER' },
    });
    fireEvent.change(screen.getByLabelText('College name (optional)'), {
      target: { value: ' Navrachana University ' },
    });
    fireEvent.change(screen.getByLabelText('Password'), {
      target: { value: 'password123' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Sign up' }));

    expect(signup).toHaveBeenCalledWith({
      fullName: 'Aarav Shah',
      email: 'Aarav@Example.com',
      phone: '9876543210',
      role: 'OWNER',
      collegeName: 'Navrachana University',
      password: 'password123',
    });
    expect(await screen.findByText('Account page')).toBeInTheDocument();
  });

  it('sends null for an empty optional college name and shows backend errors', async () => {
    signup.mockRejectedValue({
      response: {
        data: {
          status: 400,
          message: 'Validation failed',
          fieldErrors: { password: 'size must be at least 8' },
        },
      },
    });
    renderSignup(undefined);

    fireEvent.change(screen.getByLabelText('Full name'), { target: { value: 'Student' } });
    fireEvent.change(screen.getByLabelText('Email'), {
      target: { value: 'student@example.com' },
    });
    fireEvent.change(screen.getByLabelText('Phone'), { target: { value: '9876543210' } });
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'short' } });
    fireEvent.click(screen.getByRole('button', { name: 'Sign up' }));

    expect(signup).toHaveBeenCalledWith({
      fullName: 'Student',
      email: 'student@example.com',
      phone: '9876543210',
      role: 'STUDENT',
      collegeName: null,
      password: 'short',
    });
    expect(await screen.findByRole('alert')).toHaveTextContent('size must be at least 8');
    expect(screen.getByRole('button', { name: 'Sign up' })).toBeEnabled();
  });
});
