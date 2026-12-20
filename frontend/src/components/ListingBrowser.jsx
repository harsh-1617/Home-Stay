import { useEffect, useState } from 'react';
import FilterBar from './FilterBar.jsx';
import ListingCard from './ListingCard.jsx';
import { getListings, getLocalities } from '../services/listingService.js';

const PAGE_SIZE = 9;

const DEFAULT_FILTERS = {
  locality: '',
  minRent: '',
  maxRent: '',
  roomType: '',
  gender: '',
  sort: 'newest',
};

function freshFilters() {
  return { ...DEFAULT_FILTERS };
}

export default function ListingBrowser() {
  const [filters, setFilters] = useState(freshFilters);
  const [appliedFilters, setAppliedFilters] = useState(freshFilters);
  const [localities, setLocalities] = useState([]);
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;
    getLocalities()
      .then((list) => {
        if (active) setLocalities(Array.isArray(list) ? list : []);
      })
      .catch(() => {
        if (active) setLocalities([]);
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');

    getListings({ ...appliedFilters, page, size: PAGE_SIZE })
      .then((result) => {
        if (active) setData(result);
      })
      .catch(() => {
        if (active) setError('Could not load listings. Is the backend running?');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [appliedFilters, page, reloadKey]);

  function handleApply() {
    setPage(0);
    setAppliedFilters({ ...filters });
  }

  function handleReset() {
    setFilters(freshFilters());
    setAppliedFilters(freshFilters());
    setPage(0);
  }

  const total = data?.totalElements ?? 0;
  const start = total > 0 ? data.page * data.size + 1 : 0;
  const end = total > 0 ? data.page * data.size + data.content.length : 0;

  return (
    <div className="listing-browser">
      <FilterBar
        filters={filters}
        localities={localities}
        onChange={setFilters}
        onSubmit={handleApply}
        onReset={handleReset}
      />

      {loading && (
        <p className="loading" role="status">
          Loading homes...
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

      {!loading && !error && total === 0 && (
        <div className="empty-state">
          <h2>No homes match these filters</h2>
          <p>Try widening your rent range or clearing a filter.</p>
          <button type="button" className="btn btn-secondary" onClick={handleReset}>
            Clear filters
          </button>
        </div>
      )}

      {!loading && !error && total > 0 && (
        <>
          <p className="results-count">
            Showing {start}–{end} of {total} homes
          </p>

          <ul className="listing-grid">
            {data.content.map((listing) => (
              <li key={listing.id}>
                <ListingCard listing={listing} />
              </li>
            ))}
          </ul>

          {data.totalPages > 1 && (
            <nav className="pagination" aria-label="Listing pages">
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setPage((current) => Math.max(0, current - 1))}
                disabled={data.page === 0}
              >
                Previous
              </button>
              <span>
                Page {data.page + 1} of {data.totalPages}
              </span>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setPage((current) => current + 1)}
                disabled={data.page + 1 >= data.totalPages}
              >
                Next
              </button>
            </nav>
          )}
        </>
      )}
    </div>
  );
}
