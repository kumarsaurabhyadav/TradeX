import { apiClient } from '../../services/api/apiClient';

import { ENDPOINTS } from '../../constants/endpoints';

export const authApi = {
  async login(credentials) {
    const response = await apiClient.post(
      ENDPOINTS.AUTH.LOGIN,
      credentials
    );

    return response.data;
  },

  async register(userData) {
    const response = await apiClient.post(
      ENDPOINTS.AUTH.REGISTER,
      userData
    );

    return response.data;
  },

  async getCurrentUser() {
    const response = await apiClient.get(
      ENDPOINTS.USER.ME
    );

    return response.data;
  },
};