import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';

export default function Navbar() {
  const { user, loading, logout } = useAuth();
  const navigate = useNavigate();

  async function handleLogout() {
    await logout();
    navigate('/');
  }

  return (
    <header className="site-header">
      <div className="site-header-inner">
        <Link className="brand" to="/">
          Home Stay
        </Link>
        <nav className="site-nav" aria-label="Main navigation">
          <Link to="/">Home</Link>
          <Link to="/listings">Browse homes</Link>
          {!loading && user && (
            <>
              {user.role === 'STUDENT' && <Link to="/saved">Saved</Link>}
              <Link to="/profile">Profile</Link>
              <span className="nav-user">{user.fullName}</span>
              <button type="button" className="btn btn-secondary btn-small" onClick={handleLogout}>
                Log out
              </button>
            </>
          )}
          {!loading && !user && (
            <>
              <Link to="/login">Log in</Link>
              <Link to="/signup">Sign up</Link>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
