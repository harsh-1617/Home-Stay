import { describe, it, expect, vi, beforeEach } from 'vitest';
import client from '../src/api/client.js';
import { getFavorites, removeFavorite, saveFavorite } from '../src/services/favoriteService.js';

vi.mock('../src/api/client.js', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    delete: vi.fn(),
  },
}));

describe('favoriteService', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('getFavorites fetches the saved homes list', async () => {
    client.get.mockResolvedValue({ data: [{ id: 'property-1' }] });

    const result = await getFavorites();

    expect(client.get).toHaveBeenCalledWith('/favorites');
    expect(result).toEqual([{ id: 'property-1' }]);
  });

  it('saveFavorite posts to the property favorite endpoint', async () => {
    client.post.mockResolvedValue({ data: '' });

    await saveFavorite('property-1');

    expect(client.post).toHaveBeenCalledWith('/favorites/property-1');
  });

  it('removeFavorite deletes the property favorite', async () => {
    client.delete.mockResolvedValue({ data: '' });

    await removeFavorite('property-1');

    expect(client.delete).toHaveBeenCalledWith('/favorites/property-1');
  });
});
