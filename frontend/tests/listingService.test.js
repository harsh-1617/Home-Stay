import { describe, it, expect, vi, beforeEach } from 'vitest';
import client from '../src/api/client.js';
import {
  getAmenities,
  getColleges,
  getListingById,
  getListingReviews,
  getListings,
  getLocalities,
} from '../src/services/listingService.js';

vi.mock('../src/api/client.js', () => ({
  default: {
    get: vi.fn(),
  },
}));

describe('listingService', () => {
  beforeEach(() => {
    client.get.mockReset();
  });

  it('drops blank filters and keeps zero values when fetching listings', async () => {
    client.get.mockResolvedValue({ data: { content: [] } });

    await getListings({
      locality: '',
      minRent: '5000',
      maxRent: '   ',
      roomType: null,
      gender: undefined,
      sort: ' newest ',
      page: 0,
      size: 9,
    });

    expect(client.get).toHaveBeenCalledWith('/listings', {
      params: {
        minRent: '5000',
        sort: 'newest',
        page: 0,
        size: 9,
      },
    });
  });

  it('fetches reference data endpoints', async () => {
    client.get.mockResolvedValue({ data: [] });

    await getLocalities();
    await getColleges();
    await getAmenities();

    expect(client.get).toHaveBeenNthCalledWith(1, '/localities');
    expect(client.get).toHaveBeenNthCalledWith(2, '/colleges');
    expect(client.get).toHaveBeenNthCalledWith(3, '/amenities');
  });

  it('fetches listing detail and paged reviews', async () => {
    client.get.mockResolvedValue({ data: {} });

    await getListingById('property-1');
    await getListingReviews('property-1', 2, 5);

    expect(client.get).toHaveBeenNthCalledWith(1, '/listings/property-1');
    expect(client.get).toHaveBeenNthCalledWith(2, '/listings/property-1/reviews', {
      params: { page: 2, size: 5 },
    });
  });
});
