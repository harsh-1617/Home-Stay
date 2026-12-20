export default function FilterBar({
  filters,
  localities = [],
  onChange,
  onSubmit,
  onReset,
}) {
  const update = (field) => (event) => {
    onChange({ ...filters, [field]: event.target.value });
  };

  function handleSubmit(event) {
    event.preventDefault();
    onSubmit();
  }

  return (
    <form className="filter-bar" aria-label="Filter homes" onSubmit={handleSubmit}>
      <div className="filter-grid">
        <div className="filter-field">
          <label htmlFor="filter-locality">Locality</label>
          <select id="filter-locality" value={filters.locality} onChange={update('locality')}>
            <option value="">All localities</option>
            {localities.map((locality) => (
              <option key={locality.id} value={locality.id}>
                {locality.name}
              </option>
            ))}
          </select>
        </div>

        <div className="filter-field">
          <label htmlFor="filter-room-type">Room type</label>
          <select id="filter-room-type" value={filters.roomType} onChange={update('roomType')}>
            <option value="">Any room type</option>
            <option value="PRIVATE">Private room</option>
            <option value="SHARED">Shared room</option>
          </select>
        </div>

        <div className="filter-field">
          <label htmlFor="filter-gender">Gender policy</label>
          <select id="filter-gender" value={filters.gender} onChange={update('gender')}>
            <option value="">Any policy</option>
            <option value="ANY">Co-ed (any gender)</option>
            <option value="FEMALE_ONLY">Girls only</option>
            <option value="MALE_ONLY">Boys only</option>
          </select>
        </div>

        <div className="filter-field">
          <label htmlFor="filter-min-rent">Min rent</label>
          <input
            id="filter-min-rent"
            type="number"
            min="0"
            step="500"
            inputMode="numeric"
            placeholder="e.g. 5000"
            value={filters.minRent}
            onChange={update('minRent')}
          />
        </div>

        <div className="filter-field">
          <label htmlFor="filter-max-rent">Max rent</label>
          <input
            id="filter-max-rent"
            type="number"
            min="0"
            step="500"
            inputMode="numeric"
            placeholder="e.g. 12000"
            value={filters.maxRent}
            onChange={update('maxRent')}
          />
        </div>

        <div className="filter-field">
          <label htmlFor="filter-sort">Sort by</label>
          <select id="filter-sort" value={filters.sort} onChange={update('sort')}>
            <option value="newest">Newest first</option>
            <option value="cheapest">Cheapest first</option>
            <option value="best_rated">Best rated</option>
          </select>
        </div>
      </div>

      <div className="filter-actions">
        <button type="submit" className="btn btn-primary">
          Apply filters
        </button>
        <button type="button" className="btn btn-secondary" onClick={onReset}>
          Reset
        </button>
      </div>
    </form>
  );
}
