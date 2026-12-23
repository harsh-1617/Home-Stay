import { describe, it, expect, vi, beforeEach } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import ListingBrowser from '../src/components/ListingBrowser.jsx';
import { getListings, getLocalities } from '../src/services/listingService.js';

vi.mock('../src/services/listingService.js', () => ({
  getListings: vi.fn(),
  getLocalities: vi.fn(),
}));

const localities = [{ id: 'loc-1', name: 'Akota' }];

const baseListing = {
  id: 'property-1',
  title: 'Cozy PG for girls in Akota',
  localityName: 'Akota',
  propertyType: 'PG',
  genderPolicy: 'FEMALE_ONLY',
  rentFrom: 6500,
  avgRating: 4.5,
  reviewCount: 3,
  bedsLeft: 2,
  coverPhotoUrl: 'https://example.test/cover.jpg',
};

const firstPage = {
  content: [baseListing],
  page: 0,
  size: 9,
  totalElements: 12,
  totalPages: 2,
};

const secondPage = {
  content: [
    {
      ...baseListing,
      id: 'property-2',
      title: 'Budget PG in Karelibaug',
      localityName: 'Karelibaug',
      rentFrom: 5500,
    },
  ],
  page: 1,
  size: 9,
  totalElements: 12,
  totalPages: 2,
};

const emptyPage = {
  content: [],
  page: 0,
  size: 9,
  totalElements: 0,
  totalPages: 0,
};

describe('ListingBrowser', () => {
  beforeEach(() => {
    getListings.mockReset();
    getLocalities.mockReset();
    getListings.mockResolvedValue(firstPage);
    getLocalities.mockResolvedValue(localities);
  });

  it('loads listings and shows the result count', async () => {
    render(
      <MemoryRouter>
        <ListingBrowser />
      </MemoryRouter>,
    );

    expect(
      await screen.findByRole('heading', { name: 'Cozy PG for girls in Akota' }),
    ).toBeInTheDocument();
    expect(screen.getByText(/Showing 1–1 of 12 homes/)).toBeInTheDocument();
    expect(screen.getByText('Page 1 of 2')).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Previous' }),
    ).toBeDisabled();
    expect(getListings).toHaveBeenCalledWith(
      expect.objectContaining({ sort: 'newest', page: 0, size: 9 }),
    );
  });

  it('applies filters and resets them', async () => {
    render(
      <MemoryRouter>
        <ListingBrowser />
      </MemoryRouter>,
    );
    await screen.findByRole('heading', { name: 'Cozy PG for girls in Akota' });

    fireEvent.change(screen.getByLabelText('Locality'), { target: { value: 'loc-1' } });
    fireEvent.change(screen.getByLabelText('Min rent'), { target: { value: '5000' } });
    fireEvent.change(screen.getByLabelText('Max rent'), { target: { value: '8000' } });
    fireEvent.change(screen.getByLabelText('Room type'), { target: { value: 'PRIVATE' } });
    fireEvent.change(screen.getByLabelText('Gender policy'), {
      target: { value: 'FEMALE_ONLY' },
    });
    fireEvent.change(screen.getByLabelText('Sort by'), { target: { value: 'cheapest' } });
    fireEvent.click(screen.getByRole('button', { name: 'Apply filters' }));

    await waitFor(() =>
      expect(getListings).toHaveBeenLastCalledWith({
        locality: 'loc-1',
        minRent: '5000',
        maxRent: '8000',
        roomType: 'PRIVATE',
        gender: 'FEMALE_ONLY',
        sort: 'cheapest',
        page: 0,
        size: 9,
      }),
    );

    fireEvent.click(screen.getByRole('button', { name: 'Reset' }));

    await waitFor(() =>
      expect(getListings).toHaveBeenLastCalledWith({
        locality: '',
        minRent: '',
        maxRent: '',
        roomType: '',
        gender: '',
        sort: 'newest',
        page: 0,
        size: 9,
      }),
    );
  });

  it('moves to the next page', async () => {
    getListings.mockReset();
    getListings.mockResolvedValueOnce(firstPage).mockResolvedValueOnce(secondPage);

    render(
      <MemoryRouter>
        <ListingBrowser />
      </MemoryRouter>,
    );
    await screen.findByRole('heading', { name: 'Cozy PG for girls in Akota' });

    fireEvent.click(screen.getByRole('button', { name: 'Next' }));

    expect(
      await screen.findByRole('heading', { name: 'Budget PG in Karelibaug' }),
    ).toBeInTheDocument();
    expect(getListings).toHaveBeenLastCalledWith(
      expect.objectContaining({ page: 1, size: 9 }),
    );
    expect(screen.getByText('Page 2 of 2')).toBeInTheDocument();
  });

  it('shows an error state and retries', async () => {
    getListings.mockReset();
    getListings.mockRejectedValueOnce(new Error('network')).mockResolvedValueOnce(firstPage);

    render(
      <MemoryRouter>
        <ListingBrowser />
      </MemoryRouter>,
    );

    expect(await screen.findByRole('alert')).toHaveTextContent(/Could not load listings/);

    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    expect(
      await screen.findByRole('heading', { name: 'Cozy PG for girls in Akota' }),
    ).toBeInTheDocument();
  });

  it('shows the empty state and clears filters', async () => {
    getListings.mockReset();
    getListings.mockResolvedValueOnce(firstPage).mockResolvedValue(emptyPage);

    render(
      <MemoryRouter>
        <ListingBrowser />
      </MemoryRouter>,
    );
    await screen.findByRole('heading', { name: 'Cozy PG for girls in Akota' });

    fireEvent.change(screen.getByLabelText('Min rent'), { target: { value: '50000' } });
    fireEvent.click(screen.getByRole('button', { name: 'Apply filters' }));

    expect(await screen.findByText('No homes match these filters')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Clear filters' }));
    await waitFor(() =>
      expect(getListings).toHaveBeenLastCalledWith(
        expect.objectContaining({ minRent: '', sort: 'newest', page: 0 }),
      ),
    );
  });
});
