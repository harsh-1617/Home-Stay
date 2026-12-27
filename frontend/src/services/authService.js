import client, {
  clearAccessToken,
  refreshAccessToken,
  setAccessToken,
} from '../api/client.js';

export async function signup(payload) {
  const { data } = await client.post('/auth/signup', payload);
  return data;
}

export async function login(credentials) {
  const { data } = await client.post('/auth/login', credentials);
  setAccessToken(data.accessToken);
  return data;
}

export async function refresh() {
  return refreshAccessToken();
}

export async function logout() {
  try {
    await client.post('/auth/logout');
  } finally {
    clearAccessToken();
  }
}

export async function me() {
  const { data } = await client.get('/auth/me');
  return data;
}

export async function updateProfile(payload) {
  const { data } = await client.patch('/auth/me', payload);
  return data;
}
