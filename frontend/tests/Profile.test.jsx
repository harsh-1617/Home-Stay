import { describe, it, expect, vi, beforeEach } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import Profile from '../src/pages/Profile.jsx';
import { useAuth } from '../src/context/AuthContext.jsx';

vi.mock('../src/context/AuthContext.jsx', () => ({
  useAuth: vi.fn(),
}));

const student = {
  id: 'user-1',
  email: 'aarav@example.com',
  fullName: 'Aarav Shah',
  role: 'STUDENT',
  phone: '9876543210',
  collegeName: 'Navrachana University',
  ownerVerified: false,
};

const owner = {
  ...student,
  id: 'user-2',
  email: 'owner@example.com',
  fullName: 'Rakesh Patel',
  role: 'OWNER',
  collegeName: null,
  ownerVerified: true,
};

describe('Profile page', () => {
  let updateProfile;

  beforeEach(() => {
    vi.clearAllMocks();
    updateProfile = vi.fn();
  });

  it('shows the student account details without the owner badge', () => {
    useAuth.mockReturnValue({ user: student, updateProfile });

    render(<Profile />);

    expect(screen.getByRole('heading', { level: 1, name: 'Aarav Shah' })).toBeInTheDocument();
    expect(screen.getByText('aarav@example.com')).toBeInTheDocument();
    expect(screen.getByText('Student')).toBeInTheDocument();
    expect(screen.getByText('9876543210')).toBeInTheDocument();
    expect(screen.getByText('Navrachana University')).toBeInTheDocument();
    expect(screen.queryByText('Owner verification')).not.toBeInTheDocument();
  });

  it('shows the owner verification badge for owners', () => {
    useAuth.mockReturnValue({ user: owner, updateProfile });

    const { unmount } = render(<Profile />);

    expect(screen.getByText('Owner')).toBeInTheDocument();
    expect(screen.getByText('Owner verification')).toBeInTheDocument();
    expect(screen.getByText('Verified owner')).toHaveClass('status-badge-ok');

    unmount();
    useAuth.mockReturnValue({
      user: { ...owner, ownerVerified: false },
      updateProfile,
    });
    render(<Profile />);
    expect(screen.getByText('Verification pending')).toHaveClass('status-badge-pending');
  });

  it('edits only the allowed profile fields and shows a success notice', async () => {
    useAuth.mockReturnValue({ user: student, updateProfile });
    updateProfile.mockResolvedValue({ ...student, fullName: 'Aarav S. Shah' });

    render(<Profile />);
    fireEvent.click(screen.getByRole('button', { name: 'Edit profile' }));

    fireEvent.change(screen.getByLabelText('Full name'), { target: { value: '  Aarav S. Shah  ' } });
    fireEvent.change(screen.getByLabelText('Phone'), { target: { value: ' 9000000000 ' } });
    fireEvent.change(screen.getByLabelText('College name (optional)'), { target: { value: '' } });
    fireEvent.click(screen.getByRole('button', { name: 'Save changes' }));

    expect(await screen.findByText('Profile updated.')).toBeInTheDocument();
    expect(updateProfile).toHaveBeenCalledWith({
      fullName: 'Aarav S. Shah',
      phone: '9000000000',
      collegeName: null,
    });
    expect(screen.queryByRole('button', { name: 'Save changes' })).not.toBeInTheDocument();
  });

  it('shows a validation error from the backend and stays in edit mode', async () => {
    useAuth.mockReturnValue({ user: student, updateProfile });
    updateProfile.mockRejectedValue({
      response: {
        data: {
          status: 400,
          message: 'Validation failed',
          fieldErrors: { phone: 'size must be between 0 and 20' },
        },
      },
    });

    render(<Profile />);
    fireEvent.click(screen.getByRole('button', { name: 'Edit profile' }));
    fireEvent.click(screen.getByRole('button', { name: 'Save changes' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('size must be between 0 and 20');
    expect(screen.getByRole('button', { name: 'Save changes' })).toBeEnabled();
  });
});
