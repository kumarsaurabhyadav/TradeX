import { useEffect } from 'react';

import { toast } from 'sonner';

import { useAppSelector } from '../../hooks/useAppSelector';

import { store } from '../../app/store/store';

import { clearSession } from './sessionService';

import {
  getRemainingSessionTime,
} from './authSession';

export default function AuthSessionManager() {
  const token = useAppSelector(
    (state) => state.auth.accessToken
  );

  useEffect(() => {
    if (!token) {
      return;
    }

    let timeoutId;

    function checkSession() {
      clearTimeout(timeoutId);

      if (
        store.getState().auth.accessToken !== token
      ) {
        return;
      }

      const remainingTime =
        getRemainingSessionTime(token);

      if (remainingTime <= 0) {
        clearSession();

        toast.error(
          'Your session has expired. Please log in again.'
        );

        return;
      }

      timeoutId = setTimeout(
        checkSession,
        Math.min(
          remainingTime,
          2147483647
        )
      );
    }

    checkSession();

    window.addEventListener(
      'focus',
      checkSession
    );

    document.addEventListener(
      'visibilitychange',
      checkSession
    );

    return () => {
      clearTimeout(timeoutId);

      window.removeEventListener(
        'focus',
        checkSession
      );

      document.removeEventListener(
        'visibilitychange',
        checkSession
      );
    };
  }, [token]);

  return null;
}