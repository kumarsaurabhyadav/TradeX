import { useCallback } from 'react';

import { useDispatch } from 'react-redux';

import { toast } from 'sonner';

import { store } from '../../app/store/store';

import {
  useAppSelector,
} from '../../hooks/useAppSelector';

import {

  markPaperNotificationAsRead,

  markAllPaperNotificationsAsRead,

  dismissPaperNotification,

  dismissAllPaperNotifications,

} from './notificationApi';

import {

  markNotificationAsRead,

  markAllNotificationsAsRead,

  removeNotification,

  clearNotifications,

  notificationMutationStarted,

  notificationMutationFinished,

  selectNotificationMutating,

} from './notificationSlice';

import {
  requestNotificationSync,
} from './useNotificationHistorySync';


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
// NOTIFICATION ACTIONS
// ==========================================

export function useNotificationActions() {

  const dispatch = useDispatch();

  const isPending = useAppSelector(
    selectNotificationMutating
  );


// ==========================================
// EXECUTE SERVER MUTATION
// ==========================================

  const executeAction = useCallback(

    async ({
      request,
      successAction,
      successMessage,
      errorMessage,
    }) => {

      const state = store.getState();

      const auth = state.auth;

      const ownerId = getUserId(auth.user);

      const accessToken = auth.accessToken;

      if (
        !auth.isAuthenticated ||
        auth.user?.role !== 'TRADER' ||
        ownerId == null ||
        state.notifications.ownerId !== ownerId ||
        state.notifications.isMutating
      ) {

        return false;

      }

      function isCurrentSession() {

        const current = store.getState();

        return Boolean(

          current.auth.isAuthenticated &&

          current.auth.user?.role === 'TRADER' &&

          getUserId(current.auth.user) === ownerId &&

          current.auth.accessToken === accessToken &&

          current.notifications.ownerId === ownerId

        );

      }

      dispatch(
        notificationMutationStarted(ownerId)
      );

      try {

        await request();

        if (!isCurrentSession()) {

          return false;

        }

        dispatch(successAction());

        if (successMessage) {

          toast.success(successMessage);

        }

        return true;

      } catch (error) {

        if (isCurrentSession()) {

          toast.error(errorMessage);

          console.warn(
            '[TradeX] Notification action failed',
            error?.response?.status ?? error?.message
          );

        }

        return false;

      } finally {

        const current = store.getState();

        if (
          current.auth.isAuthenticated &&
          getUserId(current.auth.user) === ownerId &&
          current.notifications.ownerId === ownerId
        ) {

          dispatch(
            notificationMutationFinished(ownerId)
          );

          requestNotificationSync();

        }

      }

    },

    [dispatch]

  );


// ==========================================
// MARK SINGLE AS READ
// ==========================================

  const markAsRead = useCallback(

    eventId => executeAction({

      request: () =>
        markPaperNotificationAsRead(eventId),

      successAction: () =>
        markNotificationAsRead(eventId),

      errorMessage:
        'Unable to mark notification as read.',

    }),

    [executeAction]

  );


// ==========================================
// MARK ALL AS READ
// ==========================================

  const markAllAsRead = useCallback(

    () => executeAction({

      request: markAllPaperNotificationsAsRead,

      successAction: markAllNotificationsAsRead,

      successMessage:
        'All notifications marked as read.',

      errorMessage:
        'Unable to update notifications.',

    }),

    [executeAction]

  );


// ==========================================
// DISMISS SINGLE NOTIFICATION
// ==========================================

  const dismissNotification = useCallback(

    eventId => executeAction({

      request: () =>
        dismissPaperNotification(eventId),

      successAction: () =>
        removeNotification(eventId),

      errorMessage:
        'Unable to remove notification.',

    }),

    [executeAction]

  );


// ==========================================
// DISMISS ALL NOTIFICATIONS
// ==========================================

  const dismissAll = useCallback(

    () => executeAction({

      request: dismissAllPaperNotifications,

      successAction: clearNotifications,

      successMessage:
        'Notification history cleared.',

      errorMessage:
        'Unable to clear notification history.',

    }),

    [executeAction]

  );


// ==========================================
// RETURN
// ==========================================

  return {

    markAsRead,

    markAllAsRead,

    dismissNotification,

    dismissAll,

    isPending,

  };

}