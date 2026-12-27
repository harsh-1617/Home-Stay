import { describe, it, expect, vi, beforeEach } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import Saved from '../src/pages/Saved.jsx';
import { getFavorites } from '../src/services/favoriteService.js';

vi.mock('../src/services/favoriteService.js', () => ({
  getFavorites: vi.fn(),
  saveFavorite: vi.fn(),
  removeFavorite: vi.fn(),
}));

const card = {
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

function renderPage() {
  return render(
    <MemoryRouter initialEntries={['/saved']}>
      <Routes>
        <Route path="/saved" element={<Saved />} />
      </Routes>
    </MemoryRouter>,
  );
}

describe('Saved page', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('shows loading then renders saved homes as listing cards', async () => {
    getFavorites.mockResolvedValue([card]);

    renderPage();

    expect(screen.getByRole('status')).toHaveTextContent('Loading saved homes...');
    expect(
      await screen.findByRole('heading', { level: 3, name: 'Cozy PG for girls in Akota' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /View details for Cozy PG/ })).toHaveAttribute(
      'href',
      '/listings/property-1',
    );
  });

  it('shows an empty state when there are no saved homes', async () => {
    getFavorites.mockResolvedValue([]);

    renderPage();

    expect(await screen.findByRole('heading', { name: 'No saved homes yet' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Browse homes' })).toHaveAttribute('href', '/listings');
  });

  it('shows an error state and retries loading', async () => {
    getFavorites
      .mockRejectedValueOnce(new Error('network'))
      .mockResolvedValueOnce([card]);

    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent(/Could not load saved homes/);
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    expect(
      await screen.findByRole('heading', { level: 3, name: 'Cozy PG for girls in Akota' }),
    ).toBeInTheDocument();
    expect(getFavorites).toHaveBeenCalledTimes(2);
  });
});
