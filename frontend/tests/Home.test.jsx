import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import Home from '../src/pages/Home.jsx';
import { getConfig } from '../src/services/configService.js';

vi.mock('../src/services/configService.js', () => ({
  getConfig: vi.fn(),
}));

describe('Home', () => {
  beforeEach(() => {
    getConfig.mockReset();
  });

  it('shows the city name and demo badge from /api/config', async () => {
    getConfig.mockResolvedValue({ cityName: 'Vadodara', mockData: true });

    render(<Home />);

    expect(await screen.findByRole('heading', { name: /Vadodara/ })).toBeInTheDocument();
    expect(screen.getByText('Demo data')).toBeInTheDocument();
  });

  it('hides the demo badge when mockData is false', async () => {
    getConfig.mockResolvedValue({ cityName: 'Vadodara', mockData: false });

    render(<Home />);

    expect(await screen.findByRole('heading', { name: /Vadodara/ })).toBeInTheDocument();
    expect(screen.queryByText('Demo data')).not.toBeInTheDocument();
  });

  it('shows an error message when config fails to load', async () => {
    getConfig.mockRejectedValue(new Error('network'));

    render(<Home />);

    expect(await screen.findByRole('alert')).toHaveTextContent(/Could not load app config/);
  });
});
