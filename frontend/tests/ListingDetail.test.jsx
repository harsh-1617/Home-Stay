import { describe, it, expect, vi, beforeEach } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';
import ListingDetail from '../src/pages/ListingDetail.jsx';
import { useAuth } from '../src/context/AuthContext.jsx';
import {
  getFavorites,
  removeFavorite,
  saveFavorite,
} from '../src/services/favoriteService.js';
import { getListingById, getListingReviews } from '../src/services/listingService.js';

vi.mock('../src/services/listingService.js', () => ({
  getListingById: vi.fn(),
  getListingReviews: vi.fn(),
}));

vi.mock('../src/services/favoriteService.js', () => ({
  getFavorites: vi.fn(),
  saveFavorite: vi.fn(),
  removeFavorite: vi.fn(),
}));

vi.mock('../src/context/AuthContext.jsx', () => ({
  useAuth: vi.fn(),
}));

function LoginProbe() {
  const location = useLocation();
  const from = location.state?.from;
  return <div>Login from={from ? `${from.pathname}${from.search || ''}` : 'none'}</div>;
}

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

function renderPage(entry = '/listings/property-1') {
  return render(
    <MemoryRouter initialEntries={[entry]}>
      <Routes>
        <Route path="/listings/:id" element={<ListingDetail />} />
        <Route path="/login" element={<LoginProbe />} />
      </Routes>
    </MemoryRouter>,
  );
}

describe('ListingDetail', () => {
  beforeEach(() => {
    getListingById.mockReset();
    getListingReviews.mockReset();
    getFavorites.mockReset();
    saveFavorite.mockReset();
    removeFavorite.mockReset();
    useAuth.mockReset();
    getListingById.mockResolvedValue(detail);
    getListingReviews.mockResolvedValue(reviewsPage);
    getFavorites.mockResolvedValue([]);
    saveFavorite.mockResolvedValue();
    removeFavorite.mockResolvedValue();
    useAuth.mockReturnValue({ user: null, loading: false });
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

  it('redirects guests to login with the return path when clicking Save', async () => {
    renderPage();

    const saveButton = await screen.findByRole('button', { name: 'Save' });
    expect(saveButton).toHaveAttribute('aria-pressed', 'false');

    fireEvent.click(saveButton);

    expect(screen.getByText('Login from=/listings/property-1')).toBeInTheDocument();
    expect(saveFavorite).not.toHaveBeenCalled();
    expect(getFavorites).not.toHaveBeenCalled();
  });

  it('loads saved state for students and toggles save and unsave', async () => {
    useAuth.mockReturnValue({ user: { role: 'STUDENT', fullName: 'Aarav' }, loading: false });
    getFavorites.mockResolvedValue([{ id: 'property-1' }]);

    renderPage();

    const savedButton = await screen.findByRole('button', { name: 'Saved' });
    expect(savedButton).toHaveAttribute('aria-pressed', 'true');
    expect(getFavorites).toHaveBeenCalledTimes(1);

    fireEvent.click(savedButton);

    await waitFor(() =>
      expect(screen.getByRole('button', { name: 'Save' })).toBeEnabled(),
    );
    expect(removeFavorite).toHaveBeenCalledWith('property-1');

    fireEvent.click(screen.getByRole('button', { name: 'Save' }));

    await waitFor(() =>
      expect(screen.getByRole('button', { name: 'Saved' })).toBeEnabled(),
    );
    expect(saveFavorite).toHaveBeenCalledWith('property-1');
  });

  it('reverts the optimistic save and shows an error when the API fails', async () => {
    useAuth.mockReturnValue({ user: { role: 'STUDENT', fullName: 'Aarav' }, loading: false });
    saveFavorite.mockRejectedValue(new Error('network'));

    renderPage();

    fireEvent.click(await screen.findByRole('button', { name: 'Save' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Could not update saved homes. Please try again.',
    );
    expect(screen.getByRole('button', { name: 'Save' })).toBeEnabled();
  });

  it('hides the save button from owners and admins', async () => {
    useAuth.mockReturnValue({ user: { role: 'OWNER', fullName: 'Rakesh' }, loading: false });

    const { unmount } = renderPage();
    await screen.findByRole('heading', { level: 1, name: 'Cozy PG for girls in Akota' });

    expect(screen.queryByRole('button', { name: /Save/ })).not.toBeInTheDocument();
    expect(getFavorites).not.toHaveBeenCalled();

    unmount();
    useAuth.mockReturnValue({ user: { role: 'ADMIN', fullName: 'Admin' }, loading: false });
    renderPage();
    await screen.findByRole('heading', { level: 1, name: 'Cozy PG for girls in Akota' });
    expect(screen.queryByRole('button', { name: /Save/ })).not.toBeInTheDocument();
  });
});
