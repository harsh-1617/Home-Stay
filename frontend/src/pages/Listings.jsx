import { useEffect, useState } from 'react';
import ListingBrowser from '../components/ListingBrowser.jsx';
import { getConfig } from '../services/configService.js';

export default function Listings() {
  const [config, setConfig] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;

    getConfig()
      .then((data) => {
        if (active) setConfig(data);
      })
      .catch(() => {
        if (active) setError('Could not load app config. Is the backend running?');
      });

    return () => {
      active = false;
    };
  }, []);

  if (error) {
    return (
      <main className="home">
        <p className="error" role="alert">
          {error}
        </p>
      </main>
    );
  }

  if (!config) {
    return (
      <main className="home">
        <p className="loading">Loading...</p>
      </main>
    );
  }

  return (
    <main className="home">
      <section className="hero hero-compact">
        <p className="eyebrow">Listings</p>
        <h1>Browse homes in {config.cityName}</h1>
        <p className="lead">
          Filter by locality, monthly rent, room type and gender policy. Results update
          from the live listings API.
        </p>
        {config.mockData && (
          <div className="hero-meta">
            <span className="demo-badge">Demo data</span>
          </div>
        )}
      </section>

      <section id="browse" className="browse-section" aria-label="Browse homes">
        <ListingBrowser />
      </section>
    </main>
  );
}
