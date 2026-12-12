import {
  useCallback,
  useEffect,
  useRef,
} from 'react';

import { useDispatch } from 'react-redux';

import { useQueryClient } from '@tanstack/react-query';

import { toast } from 'sonner';

import { store } from '../../app/store/store';

import { websocketService } from '../../services/websocket/websocketService';

import {
  useNotificationHistorySync,
} from '../notifications/useNotificationHistorySync';

import {
  initializeNotifications,
  hydrateNotifications,
  addNotification,
  resetNotifications,
} from '../notifications/notificationSlice';

import {
  loadStoredNotifications,
} from '../notifications/notificationStorage';

import {
  PAPER_TRADING_DESTINATION,
  isPaperTradingEvent,
  createTradingNotification,
} from './paperTradingEvents';

import {
  PAPER_QUERY_KEYS,
} from './usePaperTrading';


// ==========================================
// CONFIGURATION
// ==========================================

const MAX_PROCESSED_EVENTS = 500;

const REFRESH_DELAY_MS = 250;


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
// DISPLAY NOTIFICATION
// ==========================================

function showTradingToast(notification) {

  const options = {

    id: notification.id,

    description: notification.message,

    duration: 5000,

  };


  switch (notification.severity) {

    case 'success':

      toast.success(
        notification.title,
        options
      );

      break;


    case 'error':

      toast.error(
        notification.title,
        options
      );

      break;


    default:

      toast.info(
        notification.title,
        options
      );

  }

}


// ==========================================
// PAPER TRADING EVENT HOOK
// ==========================================

export function usePaperTradingEvents({

  userId,

  enabled,

}) {

  const dispatch = useDispatch();

  const queryClient = useQueryClient();


  const processedEventsRef = useRef(new Set());

  const refreshTimerRef = useRef(null);


  // ========================================
  // NOTIFICATION HISTORY SYNCHRONIZATION
  // ========================================

  const {

    syncNotificationHistory,

  } = useNotificationHistorySync({

    userId,

    enabled,

  });


  // ========================================
  // INVALIDATE ACCOUNT QUERIES
  // ========================================

  const refreshAccountData = useCallback(() => {

    if (!enabled || userId == null) {

      return;

    }


    const auth = store.getState().auth;


    if (

      !auth.isAuthenticated ||

      auth.user?.role !== 'TRADER' ||

      getUserId(auth.user) !== userId

    ) {

      return;

    }


    void queryClient.invalidateQueries({

      queryKey: PAPER_QUERY_KEYS.root(userId),

      refetchType: 'active',

    }).catch(() => {

      console.warn(

        '[TradeX] Account refresh failed'

      );

    });

  }, [queryClient, userId, enabled]);


  // ========================================
  // INITIALIZE USER NOTIFICATION STATE
  // ========================================

  useEffect(() => {

    processedEventsRef.current.clear();


    if (!enabled || userId == null) {

      dispatch(resetNotifications());

      return;

    }


    // Load locally persisted notifications.

    const storedNotifications =
      loadStoredNotifications(userId);


    // Initialize user-specific state.

    dispatch(

      initializeNotifications(userId)

    );


    // Restore previously saved notifications.

    dispatch(

      hydrateNotifications({

        ownerId: userId,

        notifications: storedNotifications,

      })

    );


    // Prevent replaying restored notifications.

    const currentNotifications =

      store.getState().notifications.notifications;


    currentNotifications.forEach(notification => {

      processedEventsRef.current.add(

        notification.id

      );

    });


    // Recover notifications missed while offline.

    void syncNotificationHistory({

      force: true,

    });

  }, [

    dispatch,

    enabled,

    userId,

    syncNotificationHistory,

  ]);


  // ========================================
  // REGISTER PRIVATE EVENT SUBSCRIPTION
  // ========================================

  useEffect(() => {

    if (!enabled || userId == null) {

      return;

    }


    let active = true;

    let unsubscribeEvents = null;


    // ======================================
    // VERIFY CURRENT SESSION
    // ======================================

    function isCurrentSession() {

      const state = store.getState();

      const auth = state.auth;


      return (

        active &&

        auth.isAuthenticated &&

        auth.user?.role === 'TRADER' &&

        getUserId(auth.user) === userId &&

        state.notifications.ownerId === userId

      );

    }


    // ======================================
    // SCHEDULE ACCOUNT REFRESH
    // ======================================

    function scheduleAccountRefresh() {

      if (refreshTimerRef.current !== null) {

        return;

      }


      refreshTimerRef.current = setTimeout(() => {

        refreshTimerRef.current = null;


        if (isCurrentSession()) {

          refreshAccountData();

        }

      }, REFRESH_DELAY_MS);

    }


    // ======================================
    // TRACK PROCESSED EVENT
    // ======================================

    function trackProcessedEvent(eventId) {

      const processedEvents =
        processedEventsRef.current;


      processedEvents.add(eventId);


      // Prevent unlimited memory growth.

      while (

        processedEvents.size >
        MAX_PROCESSED_EVENTS

      ) {

        const oldestEventId =

          processedEvents.values().next().value;


        processedEvents.delete(oldestEventId);

      }

    }


    // ======================================
    // HANDLE PAPER TRADING EVENT
    // ======================================

    function handleEvent(event) {

      if (!isCurrentSession()) {

        return;

      }


      // Validate incoming event.

      if (!isPaperTradingEvent(event)) {

        return;

      }


      const processedEvents =
        processedEventsRef.current;


      // Prevent duplicate event processing.

      if (processedEvents.has(event.eventId)) {

        return;

      }


      // Remember event before further processing.

      trackProcessedEvent(event.eventId);


      // ====================================
      // CHECK REST-RECOVERED NOTIFICATIONS
      // ====================================

      const notificationState =

        store.getState().notifications;


      const alreadyRecovered =

        notificationState.ownerId === userId &&

        notificationState.notifications.some(

          notification =>

            notification.id === event.eventId

        );


      // Notification may already have been
      // recovered through the REST history API.

      if (alreadyRecovered) {

        if (event.refreshRequired) {

          scheduleAccountRefresh();

        }

        return;

      }


      // ====================================
      // CREATE NOTIFICATION
      // ====================================

      const notification =

        createTradingNotification(event);


      // ====================================
      // STORE NOTIFICATION
      // ====================================

      dispatch(

        addNotification({

          ownerId: userId,

          notification,

        })

      );


      // ====================================
      // DISPLAY REALTIME TOAST
      // ====================================

      // Placement and cancellation already have
      // mutation success toasts in the existing UI.

      if (

        event.eventType === 'ORDER_EXECUTED' ||

        event.eventType === 'ORDER_REJECTED'

      ) {

        showTradingToast(notification);

      }


      // ====================================
      // REFRESH ACCOUNT DATA
      // ====================================

      if (event.refreshRequired) {

        scheduleAccountRefresh();

      }

    }


    // ======================================
    // CONNECTION STATUS HANDLER
    // ======================================

    function handleConnectionStatus() {

      if (!isCurrentSession()) {

        return;

      }


      const status =

        websocketService.getStatus();


      if (status !== 'connected') {

        return;

      }


      // Re-register after a new connection.
      // This also handles token changes.

      unsubscribeEvents?.();


      unsubscribeEvents =

        websocketService.subscribe(

          PAPER_TRADING_DESTINATION,

          handleEvent

        );


      // Recover account changes that may have
      // occurred while the socket was disconnected.

      scheduleAccountRefresh();


      // Recover notifications generated while offline.

      void syncNotificationHistory({

        force: true,

      });

    }


    // ======================================
    // LISTEN FOR CONNECTION CHANGES
    // ======================================

    const unsubscribeStatus =

      websocketService.subscribeStatus(

        handleConnectionStatus

      );


    // Handle an already connected socket.

    handleConnectionStatus();


    // ======================================
    // CLEANUP
    // ======================================

    return () => {

      active = false;


      unsubscribeEvents?.();

      unsubscribeStatus();


      if (refreshTimerRef.current !== null) {

        clearTimeout(refreshTimerRef.current);

        refreshTimerRef.current = null;

      }

    };

  }, [

    dispatch,

    enabled,

    userId,

    refreshAccountData,

    syncNotificationHistory,

  ]);


  // ========================================
  // RECOVER NOTIFICATIONS ON BROWSER RECONNECT
  // ========================================

  useEffect(() => {

    if (!enabled || userId == null) {

      return;

    }


    // ======================================
    // BROWSER INTERNET RECONNECT
    // ======================================

    function handleOnline() {

      void syncNotificationHistory({

        force: true,

      });


      refreshAccountData();

    }


    // ======================================
    // BROWSER TAB BECOMES VISIBLE
    // ======================================

    function handleVisibilityChange() {

      if (

        document.visibilityState === 'visible'

      ) {

        void syncNotificationHistory();

      }

    }


    // ======================================
    // REGISTER BROWSER LISTENERS
    // ======================================

    window.addEventListener(

      'online',

      handleOnline

    );


    document.addEventListener(

      'visibilitychange',

      handleVisibilityChange

    );


    // ======================================
    // CLEANUP
    // ======================================

    return () => {

      window.removeEventListener(

        'online',

        handleOnline

      );


      document.removeEventListener(

        'visibilitychange',

        handleVisibilityChange

      );

    };

  }, [

    enabled,

    userId,

    syncNotificationHistory,

    refreshAccountData,

  ]);

}