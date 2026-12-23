import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import Listings from '../src/pages/Listings.jsx';
import { getConfig } from '../src/services/configService.js';
import { getListings, getLocalities } from '../src/services/listingService.js';

vi.mock('../src/services/configService.js', () => ({
  getConfig: vi.fn(),
}));

vi.mock('../src/services/listingService.js', () => ({
  getListings: vi.fn(),
  getLocalities: vi.fn(),
}));

describe('Listings', () => {
  beforeEach(() => {
    getConfig.mockReset();
    getListings.mockReset();
    getLocalities.mockReset();
  });

  it('shows the city, demo badge and listing browser', async () => {
    getConfig.mockResolvedValue({ cityName: 'Vadodara', mockData: true });
    getLocalities.mockResolvedValue([{ id: 'loc-1', name: 'Akota' }]);
    getListings.mockResolvedValue({
      content: [],
      page: 0,
      size: 9,
      totalElements: 0,
      totalPages: 0,
    });

    render(
      <MemoryRouter>
        <Listings />
      </MemoryRouter>,
    );

    expect(
      await screen.findByRole('heading', { level: 1, name: /Browse homes in Vadodara/ }),
    ).toBeInTheDocument();
    expect(screen.getByText('Demo data')).toBeInTheDocument();
    expect(await screen.findByText('No homes match these filters')).toBeInTheDocument();
  });
});
