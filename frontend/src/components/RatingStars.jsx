import { formatRating } from '../utils/formatters.js';

export default function RatingStars({ rating, showValue = true }) {
  const numeric = Number(rating) || 0;
  const filled = Math.round(numeric);
  const label = numeric > 0 ? `Rated ${formatRating(numeric)} out of 5` : 'No reviews yet';

  return (
    <span className="rating-stars" role="img" aria-label={label}>
      <span className="rating-stars-icons" aria-hidden="true">
        {[1, 2, 3, 4, 5].map((star) => (
          <span key={star} className={star <= filled ? 'star star-filled' : 'star'}>
            ★
          </span>
        ))}
      </span>
      {showValue && (
        <span className="rating-stars-value">{numeric > 0 ? formatRating(numeric) : 'New'}</span>
      )}
    </span>
  );
}
