import client from '../api/client.js';

function cleanParams(params = {}) {
  return Object.fromEntries(
    Object.entries(params)
      .map(([key, value]) => [key, typeof value === 'string' ? value.trim() : value])
      .filter(([, value]) => value !== '' && value !== null && value !== undefined),
  );
}

export async function getListings(params = {}) {
  const { data } = await client.get('/listings', { params: cleanParams(params) });
  return data;
}

export async function getListingById(id) {
  const { data } = await client.get(`/listings/${encodeURIComponent(id)}`);
  return data;
}

export async function getListingReviews(id, page = 0, size = 10) {
  const { data } = await client.get(`/listings/${encodeURIComponent(id)}/reviews`, {
    params: { page, size },
  });
  return data;
}

export async function getLocalities() {
  const { data } = await client.get('/localities');
  return data;
}

export async function getColleges() {
  const { data } = await client.get('/colleges');
  return data;
}

export async function getAmenities() {
  const { data } = await client.get('/amenities');
  return data;
}
