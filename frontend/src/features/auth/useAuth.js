import { useMutation } from '@tanstack/react-query';

import { toast } from 'sonner';

import { useAppDispatch } from '../../hooks/useAppDispatch';

import { useAppSelector } from '../../hooks/useAppSelector';

import { queryClient } from '../../app/providers/queryClient';

import { authApi } from './authApi';

import { setCredentials } from './authSlice';

import {
  resetNotifications,
} from '../notifications/notificationSlice';

import { clearSession } from './sessionService';

import { isTokenExpired } from './authSession';

import { ROLES } from '../../constants/roles';

import { getApiErrorMessage } from '../../services/api/apiError';

function validateAuthResponse(response) {
  if (
    !response?.accessToken ||
    !response?.userId ||
    !response?.email ||
    !Object.values(ROLES).includes(response.role) ||
    isTokenExpired(response.accessToken)
  ) {
    throw new Error(
      'Invalid authentication response'
    );
  }

  return response;
}

export function useAuth() {
  const dispatch = useAppDispatch();

  const auth = useAppSelector(
    (state) => state.auth
  );

  function handleSuccess(response) {
    queryClient.clear();

    dispatch(resetNotifications());

    dispatch(setCredentials(response));
  }

  const loginMutation = useMutation({
    mutationFn: async (credentials) => {
      const response = await authApi.login(
        credentials
      );

      return validateAuthResponse(response);
    },

    onSuccess: (response) => {
      handleSuccess(response);

      toast.success(
        `Welcome back, ${response.fullName}`
      );
    },

    onError: (error) => {
      toast.error(
        getApiErrorMessage(error)
      );
    },
  });

  const registerMutation = useMutation({
    mutationFn: async (userData) => {
      const response = await authApi.register(
        userData
      );

      return validateAuthResponse(response);
    },

    onSuccess: (response) => {
      handleSuccess(response);

      toast.success(
        'Your TradeX account has been created'
      );
    },

    onError: (error) => {
      toast.error(
        getApiErrorMessage(error)
      );
    },
  });

  function signOut() {
    clearSession();

    toast.success(
      'Logged out successfully'
    );
  }

  return {
    user: auth.user,

    accessToken: auth.accessToken,

    isAuthenticated: auth.isAuthenticated,

    expiresAt: auth.expiresAt,

    login: loginMutation.mutateAsync,

    register: registerMutation.mutateAsync,

    logout: signOut,

    isLoggingIn: loginMutation.isPending,

    isRegistering: registerMutation.isPending,

    loginError: loginMutation.error,

    registerError: registerMutation.error,
  };
}