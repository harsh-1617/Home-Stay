import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import Home from '../src/pages/Home.jsx';
import { getConfig } from '../src/services/configService.js';
import { getListings, getLocalities } from '../src/services/listingService.js';

vi.mock('../src/services/configService.js', () => ({
  getConfig: vi.fn(),
}));

vi.mock('../src/services/listingService.js', () => ({
  getListings: vi.fn(),
  getLocalities: vi.fn(),
}));

const emptyPage = {
  content: [],
  page: 0,
  size: 9,
  totalElements: 0,
  totalPages: 0,
};

describe('Home', () => {
  beforeEach(() => {
    getConfig.mockReset();
    getListings.mockReset();
    getLocalities.mockReset();
    getListings.mockResolvedValue(emptyPage);
    getLocalities.mockResolvedValue([]);
  });

  it('shows the city name, demo badge and listing browser from /api/config', async () => {
    getConfig.mockResolvedValue({ cityName: 'Vadodara', mockData: true });

    render(
      <MemoryRouter>
        <Home />
      </MemoryRouter>,
    );

    expect(
      await screen.findByRole('heading', { level: 1, name: /Find your nest in Vadodara/ }),
    ).toBeInTheDocument();
    expect(screen.getByText('Demo data')).toBeInTheDocument();
    expect(await screen.findByText('No homes match these filters')).toBeInTheDocument();
  });

  it('hides the demo badge when mockData is false', async () => {
    getConfig.mockResolvedValue({ cityName: 'Vadodara', mockData: false });

    render(
      <MemoryRouter>
        <Home />
      </MemoryRouter>,
    );

    expect(
      await screen.findByRole('heading', { level: 1, name: /Find your nest in Vadodara/ }),
    ).toBeInTheDocument();
    expect(screen.queryByText('Demo data')).not.toBeInTheDocument();
    expect(await screen.findByText('No homes match these filters')).toBeInTheDocument();
  });

  it('shows an error message when config fails to load', async () => {
    getConfig.mockRejectedValue(new Error('network'));

    render(
      <MemoryRouter>
        <Home />
      </MemoryRouter>,
    );

    expect(await screen.findByRole('alert')).toHaveTextContent(/Could not load app config/);
  });
});
