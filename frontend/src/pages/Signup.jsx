import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';

function returnDestination(from) {
  if (!from) return '/';
  if (typeof from === 'string') return from;
  return `${from.pathname || '/'}${from.search || ''}${from.hash || ''}`;
}

export default function Signup() {
  const { signup } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [role, setRole] = useState('STUDENT');
  const [collegeName, setCollegeName] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await signup({
        fullName: fullName.trim(),
        email: email.trim(),
        phone: phone.trim(),
        role,
        collegeName: collegeName.trim() || null,
        password,
      });
      navigate(returnDestination(location.state?.from), { replace: true });
    } catch (err) {
      const data = err?.response?.data;
      const fieldMessage = data?.fieldErrors ? Object.values(data.fieldErrors)[0] : null;
      setError(fieldMessage || data?.message || 'Could not create your account. Please try again.');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="home auth-page">
      <section className="auth-card" aria-labelledby="signup-heading">
        <p className="eyebrow">Join Home Stay</p>
        <h1 id="signup-heading">Create an account</h1>
        <p className="lead">Sign up as a student looking for a room or an owner listing a home.</p>

        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}

        <form className="auth-form" onSubmit={handleSubmit}>
          <div className="form-field">
            <label htmlFor="signup-full-name">Full name</label>
            <input
              id="signup-full-name"
              name="fullName"
              type="text"
              autoComplete="name"
              required
              value={fullName}
              onChange={(event) => setFullName(event.target.value)}
            />
          </div>

          <div className="form-field">
            <label htmlFor="signup-email">Email</label>
            <input
              id="signup-email"
              name="email"
              type="email"
              autoComplete="email"
              required
              value={email}
              onChange={(event) => setEmail(event.target.value)}
            />
          </div>

          <div className="form-field">
            <label htmlFor="signup-phone">Phone</label>
            <input
              id="signup-phone"
              name="phone"
              type="tel"
              autoComplete="tel"
              required
              value={phone}
              onChange={(event) => setPhone(event.target.value)}
            />
          </div>

          <div className="form-field">
            <label htmlFor="signup-role">I am signing up as</label>
            <select
              id="signup-role"
              name="role"
              value={role}
              onChange={(event) => setRole(event.target.value)}
            >
              <option value="STUDENT">Student</option>
              <option value="OWNER">Owner</option>
            </select>
          </div>

          <div className="form-field">
            <label htmlFor="signup-college">College name (optional)</label>
            <input
              id="signup-college"
              name="collegeName"
              type="text"
              value={collegeName}
              onChange={(event) => setCollegeName(event.target.value)}
            />
          </div>

          <div className="form-field">
            <label htmlFor="signup-password">Password</label>
            <input
              id="signup-password"
              name="password"
              type="password"
              autoComplete="new-password"
              minLength={8}
              aria-describedby="signup-password-hint"
              required
              value={password}
              onChange={(event) => setPassword(event.target.value)}
            />
            <p className="form-hint" id="signup-password-hint">
              At least 8 characters.
            </p>
          </div>

          <button className="btn btn-primary auth-submit" type="submit" disabled={submitting}>
            {submitting ? 'Creating account...' : 'Sign up'}
          </button>
        </form>

        <p className="auth-switch">
          Already have an account?{' '}
          <Link to="/login" state={location.state}>
            Log in
          </Link>
        </p>
      </section>
    </main>
  );
}
