import RatingStars from './RatingStars.jsx';
import { formatDate } from '../utils/formatters.js';

export default function ReviewList({
  reviews = [],
  page = 0,
  totalPages = 0,
  totalElements = 0,
  onPageChange,
}) {
  const items = Array.isArray(reviews) ? reviews : [];

  if (items.length === 0) {
    return (
      <div className="empty-state review-empty">
        <h3>{totalElements > 0 ? 'No reviews on this page' : 'No reviews yet'}</h3>
        <p>
          {totalElements > 0
            ? 'Go back to the first page to see reviews.'
            : 'This home has not been reviewed yet.'}
        </p>
      </div>
    );
  }

  return (
    <div className="review-list">
      <p className="results-count">
        {totalElements} {totalElements === 1 ? 'review' : 'reviews'}
      </p>

      <ul className="review-items">
        {items.map((review) => (
          <li key={review.id}>
            <article className="review-card">
              <header className="review-header">
                <div>
                  <p className="review-author">{review.studentName || 'Student'}</p>
                  {review.createdAt && (
                    <time className="review-date" dateTime={review.createdAt}>
                      {formatDate(review.createdAt)}
                    </time>
                  )}
                </div>
                <RatingStars rating={review.ratingOverall} />
              </header>

              {review.title && <h3>{review.title}</h3>}
              <p className="review-body">{review.body}</p>

              <dl className="review-ratings">
                <div>
                  <dt>Cleanliness</dt>
                  <dd>{review.ratingCleanliness}/5</dd>
                </div>
                <div>
                  <dt>Safety</dt>
                  <dd>{review.ratingSafety}/5</dd>
                </div>
                <div>
                  <dt>Value</dt>
                  <dd>{review.ratingValue}/5</dd>
                </div>
              </dl>

              {review.ownerReply && (
                <div className="owner-reply">
                  <p className="owner-reply-label">
                    Owner reply
                    {review.repliedAt ? ` · ${formatDate(review.repliedAt)}` : ''}
                  </p>
                  <p>{review.ownerReply}</p>
                </div>
              )}
            </article>
          </li>
        ))}
      </ul>

      {totalPages > 1 && onPageChange && (
        <nav className="pagination" aria-label="Review pages">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => onPageChange(page - 1)}
            disabled={page <= 0}
          >
            Previous
          </button>
          <span>
            Page {page + 1} of {totalPages}
          </span>
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => onPageChange(page + 1)}
            disabled={page + 1 >= totalPages}
          >
            Next
          </button>
        </nav>
      )}
    </div>
  );
}
