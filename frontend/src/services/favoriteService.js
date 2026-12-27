import client from '../api/client.js';

export async function getFavorites() {
  const { data } = await client.get('/favorites');
  return data;
}

export async function saveFavorite(propertyId) {
  await client.post(`/favorites/${encodeURIComponent(propertyId)}`);
}

export async function removeFavorite(propertyId) {
  await client.delete(`/favorites/${encodeURIComponent(propertyId)}`);
}
