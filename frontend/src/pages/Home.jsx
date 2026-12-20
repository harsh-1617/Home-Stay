import { useEffect, useState } from 'react';
import ListingBrowser from '../components/ListingBrowser.jsx';
import { getConfig } from '../services/configService.js';

export default function Home() {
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
      <section className="hero">
        <p className="eyebrow">Student housing</p>
        <h1>Find your nest in {config.cityName}</h1>
        <p className="lead">
          Browse rooms and shared homes near your college in {config.cityName}. Compare
          verified reviews before you request a visit.
        </p>
        <div className="hero-meta">
          {config.mockData && <span className="demo-badge">Demo data</span>}
          <a className="btn btn-primary" href="#browse">
            Browse homes
          </a>
        </div>
      </section>

      <section id="browse" className="browse-section" aria-labelledby="browse-heading">
        <div className="section-heading">
          <p className="eyebrow">Browse</p>
          <h2 id="browse-heading">Homes in {config.cityName}</h2>
        </div>
        <ListingBrowser />
      </section>
    </main>
  );
}
