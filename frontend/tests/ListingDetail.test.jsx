import { describe, it, expect, vi, beforeEach } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import ListingDetail from '../src/pages/ListingDetail.jsx';
import { getListingById, getListingReviews } from '../src/services/listingService.js';

vi.mock('../src/services/listingService.js', () => ({
  getListingById: vi.fn(),
  getListingReviews: vi.fn(),
}));

const detail = {
  id: 'property-1',
  title: 'Cozy PG for girls in Akota',
  description: 'A quiet home near the college.',
  addressLine: '12, Akota Road, Vadodara',
  localityName: 'Akota',
  propertyType: 'PG',
  genderPolicy: 'FEMALE_ONLY',
  rules: 'No smoking',
  avgRating: 4.5,
  reviewCount: 3,
  ownerDisplayName: 'Rakesh Patel',
  photos: [
    {
      id: 'photo-1',
      url: 'https://example.test/full.jpg',
      thumbUrl: 'https://example.test/thumb.jpg',
      caption: 'Front view',
      cover: true,
    },
  ],
  rooms: [
    {
      id: 'room-1',
      name: 'Room A',
      roomType: 'PRIVATE',
      bedsTotal: 2,
      bedsAvailable: 1,
      monthlyRent: 6500,
      deposit: 13000,
      furnished: true,
      attachedBath: true,
      ac: false,
      availableFrom: '2026-01-15',
      minStayMonths: 6,
    },
    {
      id: 'room-2',
      name: 'Room B',
      roomType: 'SHARED',
      bedsTotal: 2,
      bedsAvailable: 0,
      monthlyRent: 4000,
      deposit: 8000,
      furnished: false,
      attachedBath: false,
      ac: true,
      availableFrom: '2026-02-01',
      minStayMonths: 3,
    },
  ],
  amenities: [{ id: 'amenity-1', code: 'wifi', label: 'WiFi' }],
};

const review = {
  id: 'review-1',
  studentName: 'Aarav Shah',
  ratingOverall: 4,
  ratingCleanliness: 5,
  ratingSafety: 4,
  ratingValue: 4,
  title: 'Great stay',
  body: 'Clean room and helpful owner.',
  ownerReply: 'Thanks for staying with us!',
  repliedAt: '2026-01-05T10:00:00Z',
  createdAt: '2026-01-04T10:00:00Z',
};

const reviewsPage = {
  content: [review],
  page: 0,
  size: 5,
  totalElements: 1,
  totalPages: 1,
};

const secondReviewsPage = {
  content: [{ ...review, id: 'review-2', title: 'Second page review' }],
  page: 1,
  size: 5,
  totalElements: 6,
  totalPages: 2,
};

const firstReviewsPage = {
  ...reviewsPage,
  totalElements: 6,
  totalPages: 2,
};

function renderPage() {
  return render(
    <MemoryRouter initialEntries={['/listings/property-1']}>
      <Routes>
        <Route path="/listings/:id" element={<ListingDetail />} />
      </Routes>
    </MemoryRouter>,
  );
}

describe('ListingDetail', () => {
  beforeEach(() => {
    getListingById.mockReset();
    getListingReviews.mockReset();
    getListingById.mockResolvedValue(detail);
    getListingReviews.mockResolvedValue(reviewsPage);
  });

  it('loads and renders the listing detail, rooms, amenities and reviews', async () => {
    renderPage();

    expect(
      await screen.findByRole('heading', { level: 1, name: 'Cozy PG for girls in Akota' }),
    ).toBeInTheDocument();
    expect(screen.getByText('12, Akota Road, Vadodara, Akota')).toBeInTheDocument();
    expect(screen.getByText('Rakesh Patel')).toBeInTheDocument();
    expect(screen.getByText('A quiet home near the college.')).toBeInTheDocument();
    expect(screen.getByText('No smoking')).toBeInTheDocument();
    expect(screen.getByText('WiFi')).toBeInTheDocument();
    expect(screen.getByRole('img', { name: 'Front view' })).toHaveAttribute(
      'src',
      'https://example.test/full.jpg',
    );

    expect(screen.getByText('Room A')).toBeInTheDocument();
    expect(screen.getByText(/Private room/)).toBeInTheDocument();
    expect(screen.getByText('Full')).toBeInTheDocument();
    expect(screen.getByText(/6,500/)).toBeInTheDocument();
    expect(screen.getByText(/Deposit.*13,000/)).toBeInTheDocument();

    expect(await screen.findByRole('heading', { name: 'Great stay' })).toBeInTheDocument();
    expect(screen.getByText('Aarav Shah')).toBeInTheDocument();
    expect(screen.getByText('Thanks for staying with us!')).toBeInTheDocument();

    expect(getListingById).toHaveBeenCalledWith('property-1');
    expect(getListingReviews).toHaveBeenCalledWith('property-1', 0, 5);
  });

  it('shows a clear not found state for an unpublished or unknown home', async () => {
    getListingById.mockRejectedValue({ response: { status: 404 } });

    renderPage();

    expect(await screen.findByRole('heading', { name: 'Home not found' })).toBeInTheDocument();
    expect(screen.getByText(/removed or is not published/)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Back to listings' })).toHaveAttribute(
      'href',
      '/listings',
    );
  });

  it('shows an empty reviews state', async () => {
    getListingReviews.mockResolvedValue({
      content: [],
      page: 0,
      size: 5,
      totalElements: 0,
      totalPages: 0,
    });

    renderPage();

    expect(
      await screen.findByRole('heading', { level: 1, name: 'Cozy PG for girls in Akota' }),
    ).toBeInTheDocument();
    expect(await screen.findByRole('heading', { name: 'No reviews yet' })).toBeInTheDocument();
  });

  it('shows a reviews error and retries', async () => {
    getListingReviews
      .mockRejectedValueOnce(new Error('network'))
      .mockResolvedValueOnce(reviewsPage);

    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent(/Could not load reviews/);
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    expect(await screen.findByRole('heading', { name: 'Great stay' })).toBeInTheDocument();
  });

  it('loads the next page of reviews', async () => {
    getListingReviews
      .mockResolvedValueOnce(firstReviewsPage)
      .mockResolvedValueOnce(secondReviewsPage);

    renderPage();

    expect(await screen.findByRole('heading', { name: 'Great stay' })).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Next' }));

    expect(
      await screen.findByRole('heading', { name: 'Second page review' }),
    ).toBeInTheDocument();
    expect(getListingReviews).toHaveBeenLastCalledWith('property-1', 1, 5);
  });
});
