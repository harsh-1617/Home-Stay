import axios from 'axios';

// One Axios instance for the whole app. Components never call it directly;
// they go through src/services/*.js.
const client = axios.create({
  baseURL: '/api',
});

export default client;
