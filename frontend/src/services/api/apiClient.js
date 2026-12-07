import axios from 'axios';

import { toast } from 'sonner';

import { env } from '../../config/env';

import { store } from '../../app/store/store';

import { clearSession } from '../../features/auth/sessionService';

import { isTokenExpired } from '../../features/auth/authSession';

import { ENDPOINTS } from '../../constants/endpoints';

export const apiClient = axios.create({
  baseURL: env.API_BASE_URL,

  timeout: 15000,

  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
});

apiClient.interceptors.request.use(
  (config) => {
    const isAuthRequest =
      config.url === ENDPOINTS.AUTH.LOGIN ||
      config.url === ENDPOINTS.AUTH.REGISTER;

    if (isAuthRequest) {
      return config;
    }

    const token =
      store.getState().auth.accessToken;

    if (token) {
      if (isTokenExpired(token)) {
        clearSession();

        toast.error('Session expired');

        return Promise.reject(
          new Error('Your session has expired')
        );
      }

      config.headers.Authorization =
        `Bearer ${token}`;
    }

    return config;
  },

  (error) => Promise.reject(error)
);

apiClient.interceptors.response.use(
  (response) => response,

  (error) => {
    const requestToken =
      error.config?.headers?.Authorization;

    const currentToken =
      store.getState().auth.accessToken;

    if (
      error.response?.status === 401 &&
      currentToken &&
      requestToken === `Bearer ${currentToken}`
    ) {
      clearSession();

      toast.error(
        'Session expired. Please log in again.'
      );
    }

    return Promise.reject(error);
  }
);