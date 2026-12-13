import {
  useCallback,
  useEffect,
  useRef,
} from 'react';

import { useDispatch } from 'react-redux';

import { store } from '../../app/store/store';

import {
  getPaperNotifications,
} from './notificationApi';

import {
  normalizeNotificationHistory,
} from './notificationHistoryUtils';

import {
  notificationSyncStarted,
  mergeServerNotifications,
  notificationSyncFailed,
  notificationSyncFinished,
} from './notificationSlice';


// ==========================================
// CONFIGURATION
// ==========================================

const MIN_SYNC_INTERVAL_MS = 5000;

const AUTO_SYNC_INTERVAL_MS = 30000;

export const NOTIFICATION_SYNC_EVENT =
  'tradex:notification-sync';


// ==========================================
// USER IDENTITY
// ==========================================

function getUserId(user) {

  return user?.userId ??
    user?.id ??
    user?.email ??
    null;

}


// ==========================================
// REQUEST NOTIFICATION SYNCHRONIZATION
// ==========================================

export function requestNotificationSync() {

  window.dispatchEvent(
    new Event(NOTIFICATION_SYNC_EVENT)
  );

}


// ==========================================
// NOTIFICATION HISTORY SYNC
// ==========================================

export function useNotificationHistorySync({
  userId,
  enabled,
}) {

  const dispatch = useDispatch();

  const controllerRef = useRef(null);

  const lastSyncAtRef = useRef(0);

  const pendingSyncRef = useRef(false);

  const generationRef = useRef(0);

  const retryTimerRef = useRef(null);


// ==========================================
// VERIFY CURRENT SESSION
// ==========================================

  const isCurrentSession = useCallback(() => {

    const state = store.getState();

    const auth = state.auth;

    return Boolean(

      enabled &&

      userId != null &&

      auth.isAuthenticated &&

      auth.user?.role === 'TRADER' &&

      getUserId(auth.user) === userId &&

      state.notifications.ownerId === userId

    );

  }, [enabled, userId]);


// ==========================================
// SYNCHRONIZE SERVER HISTORY
// ==========================================

  const syncNotificationHistory = useCallback(

    async function sync({ force = false } = {}) {

      if (!isCurrentSession()) {

        return;

      }

      if (controllerRef.current) {

        if (force) {

          pendingSyncRef.current = true;

        }

        return;

      }

      if (store.getState().notifications.isMutating) {

        return;

      }

      const now = Date.now();

      if (
        !force &&
        now - lastSyncAtRef.current < MIN_SYNC_INTERVAL_MS
      ) {

        return;

      }

      const controller = new AbortController();

      const generation = generationRef.current;

      const accessToken = store.getState().auth.accessToken;

      const expectedRevision =
        store.getState().notifications.revision;

      controllerRef.current = controller;

      dispatch(notificationSyncStarted(userId));


      try {

        const response = await getPaperNotifications({

          page: 0,

          size: 100,

          signal: controller.signal,

        });

        if (
          controller.signal.aborted ||
          generation !== generationRef.current ||
          !isCurrentSession() ||
          store.getState().auth.accessToken !== accessToken
        ) {

          return;

        }

        const notifications =
          normalizeNotificationHistory(response);

        const currentState =
          store.getState().notifications;

        if (
          currentState.revision !== expectedRevision ||
          currentState.isMutating
        ) {

          pendingSyncRef.current = true;

          return;

        }

        dispatch(

          mergeServerNotifications({

            ownerId: userId,

            notifications,

            expectedRevision,

            syncedAt: new Date().toISOString(),

          })

        );

        lastSyncAtRef.current = Date.now();

      } catch (error) {

        if (
          !controller.signal.aborted &&
          generation === generationRef.current &&
          isCurrentSession() &&
          store.getState().auth.accessToken === accessToken
        ) {

          dispatch(

            notificationSyncFailed({

              ownerId: userId,

              message: 'Unable to synchronize notifications.',

            })

          );

          console.warn(
            '[TradeX] Notification sync failed',
            error?.response?.status ?? error?.message
          );

        }

      } finally {

        if (controllerRef.current === controller) {

          controllerRef.current = null;

          if (
            generation === generationRef.current &&
            isCurrentSession()
          ) {

            dispatch(notificationSyncFinished(userId));

            if (pendingSyncRef.current) {

              pendingSyncRef.current = false;

              retryTimerRef.current = setTimeout(() => {

                retryTimerRef.current = null;

                if (generation === generationRef.current) {

                  void sync({ force: true });

                }

              }, 500);

            }

          }

        }

      }

    },

    [dispatch, userId, isCurrentSession]

  );


// ==========================================
// SESSION CLEANUP
// ==========================================

  useEffect(() => {

    const generation =
      generationRef.current + 1;

    generationRef.current = generation;

    lastSyncAtRef.current = 0;

    pendingSyncRef.current = false;

    return () => {

      generationRef.current =
        generation + 1;

      controllerRef.current?.abort();

      controllerRef.current = null;

      if (retryTimerRef.current !== null) {

        clearTimeout(retryTimerRef.current);

        retryTimerRef.current = null;

      }

      pendingSyncRef.current = false;

      lastSyncAtRef.current = 0;

    };

  }, [enabled, userId]);


// ==========================================
// AUTOMATIC SYNCHRONIZATION
// ==========================================

  useEffect(() => {

    if (!enabled || userId == null) {

      return;

    }

    function handleSyncRequest() {

      void syncNotificationHistory({ force: true });

    }

    function handleInterval() {

      if (
        document.visibilityState === 'visible' &&
        navigator.onLine
      ) {

        void syncNotificationHistory();

      }

    }

    window.addEventListener(
      NOTIFICATION_SYNC_EVENT,
      handleSyncRequest
    );

    const intervalId = setInterval(
      handleInterval,
      AUTO_SYNC_INTERVAL_MS
    );

    return () => {

      clearInterval(intervalId);

      window.removeEventListener(
        NOTIFICATION_SYNC_EVENT,
        handleSyncRequest
      );

    };

  }, [enabled, userId, syncNotificationHistory]);


// ==========================================
// RETURN
// ==========================================

  return {

    syncNotificationHistory,

  };

}