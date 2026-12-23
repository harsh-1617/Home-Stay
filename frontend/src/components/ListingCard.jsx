import { Link } from 'react-router-dom';
import {
  formatBedsLeft,
  formatGenderPolicy,
  formatINR,
  formatPropertyType,
  formatRating,
} from '../utils/formatters.js';

export default function ListingCard({ listing }) {
  const hasRating = Number(listing.avgRating) > 0;
  const bedsFull = Number(listing.bedsLeft) <= 0;

  return (
    <article className="listing-card">
      <Link
        className="listing-card-link"
        to={`/listings/${listing.id}`}
        aria-label={`View details for ${listing.title}`}
      >
        <div className="listing-media">
          {listing.coverPhotoUrl ? (
            <img
              src={listing.coverPhotoUrl}
              alt={`${listing.title} in ${listing.localityName}`}
              loading="lazy"
            />
          ) : (
            <div className="listing-no-photo" aria-hidden="true">
              No photo
            </div>
          )}
          <span className="listing-type">{formatPropertyType(listing.propertyType)}</span>
        </div>

        <div className="listing-body">
          <h3>{listing.title}</h3>
          <p className="listing-locality">{listing.localityName}</p>

          <div className="listing-tags">
            <span className="tag">{formatGenderPolicy(listing.genderPolicy)}</span>
            <span className={bedsFull ? 'tag tag-full' : 'tag'}>
              {formatBedsLeft(listing.bedsLeft)}
            </span>
          </div>

          <div className="listing-footer">
            <p className="listing-rent">
              {formatINR(listing.rentFrom)}
              <span>/month</span>
            </p>
            <p
              className="listing-rating"
              aria-label={
                hasRating
                  ? `Rated ${formatRating(listing.avgRating)} out of 5 from ${listing.reviewCount} reviews`
                  : 'No reviews yet'
              }
            >
              <span aria-hidden="true">★</span>{' '}
              {hasRating ? `${formatRating(listing.avgRating)} (${listing.reviewCount})` : 'New'}
            </p>
          </div>
        </div>
      </Link>
    </article>
  );
}
