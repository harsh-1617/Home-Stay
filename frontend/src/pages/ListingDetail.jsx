import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import PhotoGallery from '../components/PhotoGallery.jsx';
import RatingStars from '../components/RatingStars.jsx';
import ReviewList from '../components/ReviewList.jsx';
import { getListingById, getListingReviews } from '../services/listingService.js';
import {
  formatDate,
  formatGenderPolicy,
  formatINR,
  formatPropertyType,
  formatRoomType,
} from '../utils/formatters.js';

const REVIEW_PAGE_SIZE = 5;

export default function ListingDetail() {
  const { id } = useParams();
  const [listing, setListing] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notFound, setNotFound] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);

  const [reviewsPage, setReviewsPage] = useState(null);
  const [reviewPage, setReviewPage] = useState(0);
  const [reviewsLoading, setReviewsLoading] = useState(true);
  const [reviewsError, setReviewsError] = useState('');
  const [reviewsReloadKey, setReviewsReloadKey] = useState(0);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    setNotFound(false);
    setListing(null);
    setReviewPage(0);

    getListingById(id)
      .then((data) => {
        if (active) setListing(data);
      })
      .catch((err) => {
        if (!active) return;
        if (err?.response?.status === 404) {
          setNotFound(true);
        } else {
          setError('Could not load this home. Is the backend running?');
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [id, reloadKey]);

  useEffect(() => {
    if (notFound) {
      return undefined;
    }

    let active = true;
    setReviewsLoading(true);
    setReviewsError('');

    getListingReviews(id, reviewPage, REVIEW_PAGE_SIZE)
      .then((result) => {
        if (active) setReviewsPage(result);
      })
      .catch(() => {
        if (active) setReviewsError('Could not load reviews. Please try again.');
      })
      .finally(() => {
        if (active) setReviewsLoading(false);
      });

    return () => {
      active = false;
    };
  }, [id, reviewPage, reviewsReloadKey, notFound]);

  if (loading) {
    return (
      <main className="home listing-detail-page">
        <p className="loading" role="status">
          Loading home...
        </p>
      </main>
    );
  }

  if (notFound) {
    return (
      <main className="home listing-detail-page">
        <div className="empty-state">
          <p className="eyebrow">404</p>
          <h1>Home not found</h1>
          <p>This listing may have been removed or is not published.</p>
          <Link className="btn btn-secondary" to="/listings">
            Back to listings
          </Link>
        </div>
      </main>
    );
  }

  if (error || !listing) {
    return (
      <main className="home listing-detail-page">
        <div className="error-state">
          <p className="error" role="alert">
            {error || 'Could not load this home.'}
          </p>
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => setReloadKey((key) => key + 1)}
          >
            Try again
          </button>
        </div>
      </main>
    );
  }

  const rooms = Array.isArray(listing.rooms) ? listing.rooms : [];
  const amenities = Array.isArray(listing.amenities) ? listing.amenities : [];
  const reviewCount = Number(listing.reviewCount) || 0;

  return (
    <main className="home listing-detail-page">
      <p className="breadcrumb">
        <Link to="/listings">← Back to listings</Link>
      </p>

      <PhotoGallery key={listing.id} photos={listing.photos} />

      <div className="detail-layout">
        <div className="detail-main">
          <header className="detail-header">
            <h1>{listing.title}</h1>
            <p className="detail-location">
              {listing.addressLine}, {listing.localityName}
            </p>
            <div className="listing-tags">
              <span className="tag">{formatPropertyType(listing.propertyType)}</span>
              <span className="tag">{formatGenderPolicy(listing.genderPolicy)}</span>
            </div>
            <div className="detail-rating">
              <RatingStars rating={listing.avgRating} />
              <span>
                {reviewCount} {reviewCount === 1 ? 'review' : 'reviews'}
              </span>
            </div>
          </header>

          <section className="detail-section" aria-labelledby="about-heading">
            <h2 id="about-heading">About this home</h2>
            <p className="detail-description">{listing.description}</p>
          </section>

          {listing.rules && (
            <section className="detail-section" aria-labelledby="rules-heading">
              <h2 id="rules-heading">House rules</h2>
              <p className="detail-description">{listing.rules}</p>
            </section>
          )}

          <section className="detail-section" aria-labelledby="amenities-heading">
            <h2 id="amenities-heading">Amenities</h2>
            {amenities.length > 0 ? (
              <ul className="amenity-list">
                {amenities.map((amenity) => (
                  <li key={amenity.code || amenity.id} className="amenity-chip">
                    {amenity.label}
                  </li>
                ))}
              </ul>
            ) : (
              <p className="muted">No amenities listed.</p>
            )}
          </section>
        </div>

        <aside className="detail-side">
          <section className="owner-card" aria-label="Listing owner">
            <p className="eyebrow">Listed by</p>
            <p className="owner-name">{listing.ownerDisplayName || 'Home Stay owner'}</p>
          </section>
        </aside>
      </div>

      <section className="detail-section" aria-labelledby="rooms-heading">
        <h2 id="rooms-heading">Rooms</h2>
        {rooms.length > 0 ? (
          <ul className="room-grid">
            {rooms.map((room) => {
              const bedsAvailable = Number(room.bedsAvailable) || 0;
              const bedsTotal = Number(room.bedsTotal) || 0;
              const full = bedsAvailable <= 0;
              return (
                <li key={room.id}>
                  <article className="room-card">
                    <div className="room-card-head">
                      <h3>{room.name}</h3>
                      <span className={full ? 'tag tag-full' : 'tag'}>
                        {full
                          ? 'Full'
                          : `${bedsAvailable} ${bedsAvailable === 1 ? 'bed' : 'beds'} left`}
                      </span>
                    </div>
                    <p className="room-type">
                      {formatRoomType(room.roomType)} · {bedsAvailable} of {bedsTotal} beds
                      available
                    </p>
                    <p className="listing-rent">
                      {formatINR(room.monthlyRent)}
                      <span>/month</span>
                    </p>
                    <p className="room-deposit">Deposit {formatINR(room.deposit)}</p>
                    <ul className="room-features">
                      <li>{room.furnished ? 'Furnished' : 'Unfurnished'}</li>
                      <li>{room.attachedBath ? 'Attached bathroom' : 'Shared bathroom'}</li>
                      <li>{room.ac ? 'AC' : 'No AC'}</li>
                      <li>Available from {formatDate(room.availableFrom)}</li>
                      <li>
                        Minimum stay {room.minStayMonths}{' '}
                        {Number(room.minStayMonths) === 1 ? 'month' : 'months'}
                      </li>
                    </ul>
                  </article>
                </li>
              );
            })}
          </ul>
        ) : (
          <p className="muted">No rooms listed.</p>
        )}
      </section>

      <section className="detail-section" aria-labelledby="reviews-heading">
        <div className="section-heading">
          <p className="eyebrow">Reviews</p>
          <h2 id="reviews-heading">What students say</h2>
        </div>

        {reviewsLoading && (
          <p className="loading" role="status">
            Loading reviews...
          </p>
        )}

        {!reviewsLoading && reviewsError && (
          <div className="error-state">
            <p className="error" role="alert">
              {reviewsError}
            </p>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setReviewsReloadKey((key) => key + 1)}
            >
              Try again
            </button>
          </div>
        )}

        {!reviewsLoading && !reviewsError && reviewsPage && (
          <ReviewList
            reviews={reviewsPage.content}
            page={reviewsPage.page}
            totalPages={reviewsPage.totalPages}
            totalElements={reviewsPage.totalElements}
            onPageChange={setReviewPage}
          />
        )}
      </section>
    </main>
  );
}
