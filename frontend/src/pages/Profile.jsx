import { useState } from 'react';
import { useAuth } from '../context/AuthContext.jsx';

function roleLabel(role) {
  if (role === 'OWNER') return 'Owner';
  if (role === 'STUDENT') return 'Student';
  if (role === 'ADMIN') return 'Admin';
  return role;
}

export default function Profile() {
  const { user, updateProfile } = useAuth();
  const [editing, setEditing] = useState(false);
  const [fullName, setFullName] = useState(user?.fullName || '');
  const [phone, setPhone] = useState(user?.phone || '');
  const [collegeName, setCollegeName] = useState(user?.collegeName || '');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (!user) return null;

  function startEditing() {
    setFullName(user.fullName || '');
    setPhone(user.phone || '');
    setCollegeName(user.collegeName || '');
    setError('');
    setNotice('');
    setEditing(true);
  }

  function cancelEditing() {
    setEditing(false);
    setError('');
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await updateProfile({
        fullName: fullName.trim(),
        phone: phone.trim(),
        collegeName: collegeName.trim() || null,
      });
      setEditing(false);
      setNotice('Profile updated.');
    } catch (err) {
      const data = err?.response?.data;
      const fieldMessage = data?.fieldErrors ? Object.values(data.fieldErrors)[0] : null;
      setError(fieldMessage || data?.message || 'Could not update your profile. Please try again.');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="home auth-page">
      <section className="auth-card" aria-labelledby="profile-heading">
        <p className="eyebrow">Profile</p>
        <h1 id="profile-heading">{user.fullName}</h1>
        <p className="lead">Your Home Stay account details.</p>

        {notice && (
          <p className="form-success" role="status">
            {notice}
          </p>
        )}

        {error && !editing && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}

        {!editing && (
          <>
            <dl className="account-details">
              <div>
                <dt>Name</dt>
                <dd>{user.fullName}</dd>
              </div>
              <div>
                <dt>Email</dt>
                <dd>{user.email}</dd>
              </div>
              <div>
                <dt>Role</dt>
                <dd>{roleLabel(user.role)}</dd>
              </div>
              <div>
                <dt>Phone</dt>
                <dd>{user.phone}</dd>
              </div>
              <div>
                <dt>College</dt>
                <dd>{user.collegeName || 'Not set'}</dd>
              </div>
              {user.role === 'OWNER' && (
                <div>
                  <dt>Owner verification</dt>
                  <dd>
                    <span
                      className={
                        user.ownerVerified
                          ? 'status-badge status-badge-ok'
                          : 'status-badge status-badge-pending'
                      }
                    >
                      {user.ownerVerified ? 'Verified owner' : 'Verification pending'}
                    </span>
                  </dd>
                </div>
              )}
            </dl>

            <div className="profile-actions">
              <button type="button" className="btn btn-primary" onClick={startEditing}>
                Edit profile
              </button>
            </div>
          </>
        )}

        {editing && (
          <form className="auth-form" onSubmit={handleSubmit}>
            {error && (
              <p className="form-error" role="alert">
                {error}
              </p>
            )}

            <div className="form-field">
              <label htmlFor="profile-full-name">Full name</label>
              <input
                id="profile-full-name"
                name="fullName"
                type="text"
                autoComplete="name"
                required
                value={fullName}
                onChange={(event) => setFullName(event.target.value)}
              />
            </div>

            <div className="form-field">
              <label htmlFor="profile-phone">Phone</label>
              <input
                id="profile-phone"
                name="phone"
                type="tel"
                autoComplete="tel"
                required
                value={phone}
                onChange={(event) => setPhone(event.target.value)}
              />
            </div>

            <div className="form-field">
              <label htmlFor="profile-college">College name (optional)</label>
              <input
                id="profile-college"
                name="collegeName"
                type="text"
                value={collegeName}
                onChange={(event) => setCollegeName(event.target.value)}
              />
            </div>

            <div className="profile-actions">
              <button className="btn btn-primary" type="submit" disabled={submitting}>
                {submitting ? 'Saving...' : 'Save changes'}
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={cancelEditing}
                disabled={submitting}
              >
                Cancel
              </button>
            </div>
          </form>
        )}
      </section>
    </main>
  );
}
