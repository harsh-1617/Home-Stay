import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import ListingCard from '../components/ListingCard.jsx';
import { getFavorites } from '../services/favoriteService.js';

export default function Saved() {
  const [favorites, setFavorites] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');

    getFavorites()
      .then((data) => {
        if (active) setFavorites(Array.isArray(data) ? data : []);
      })
      .catch(() => {
        if (active) setError('Could not load saved homes. Please try again.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [reloadKey]);

  return (
    <main className="home">
      <section className="hero hero-compact">
        <p className="eyebrow">Saved homes</p>
        <h1>Your saved homes</h1>
        <p className="lead">Homes you saved while browsing. Open a home to see its rooms and details.</p>
      </section>

      <section className="browse-section" aria-label="Saved homes">
        {loading && (
          <p className="loading" role="status">
            Loading saved homes...
          </p>
        )}

        {!loading && error && (
          <div className="error-state">
            <p className="error" role="alert">
              {error}
            </p>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setReloadKey((key) => key + 1)}
            >
              Try again
            </button>
          </div>
        )}

        {!loading && !error && favorites.length === 0 && (
          <div className="empty-state">
            <h2>No saved homes yet</h2>
            <p>Save homes you like while browsing and they will appear here.</p>
            <Link className="btn btn-primary" to="/listings">
              Browse homes
            </Link>
          </div>
        )}

        {!loading && !error && favorites.length > 0 && (
          <ul className="listing-grid">
            {favorites.map((listing) => (
              <li key={listing.id}>
                <ListingCard listing={listing} />
              </li>
            ))}
          </ul>
        )}
      </section>
    </main>
  );
}
