import { useAuth } from '../context/AuthContext.jsx';

export default function Account() {
  const { user } = useAuth();

  if (!user) return null;

  return (
    <main className="home auth-page">
      <section className="auth-card" aria-labelledby="account-heading">
        <p className="eyebrow">Account</p>
        <h1 id="account-heading">Welcome, {user.fullName}</h1>
        <p className="lead">You are signed in to Home Stay.</p>

        <dl className="account-details">
          <div>
            <dt>Email</dt>
            <dd>{user.email}</dd>
          </div>
          <div>
            <dt>Phone</dt>
            <dd>{user.phone}</dd>
          </div>
          <div>
            <dt>Role</dt>
            <dd>
              {user.role === 'OWNER' ? 'Owner' : user.role === 'STUDENT' ? 'Student' : user.role}
            </dd>
          </div>
          {user.collegeName && (
            <div>
              <dt>College</dt>
              <dd>{user.collegeName}</dd>
            </div>
          )}
          {user.role === 'OWNER' && (
            <div>
              <dt>Owner verification</dt>
              <dd>{user.ownerVerified ? 'Verified' : 'Pending review'}</dd>
            </div>
          )}
        </dl>
      </section>
    </main>
  );
}
