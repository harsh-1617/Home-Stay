import client from '../api/client.js';

export async function getConfig() {
  const { data } = await client.get('/config');
  return data;
}
