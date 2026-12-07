import { useCallback, useEffect, useRef } from 'react';

import { useDispatch } from 'react-redux';

import { useQueryClient } from '@tanstack/react-query';

import { toast } from 'sonner';

import { store } from '../../app/store/store';

import { websocketService } from '../../services/websocket/websocketService';

import {

  initializeNotifications,

  addNotification,

  resetNotifications,

} from '../notifications/notificationSlice';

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
  // INVALIDATE ACCOUNT QUERIES
  // ========================================

  const refreshAccountData = useCallback(() => {

    if (!userId) {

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

  }, [queryClient, userId]);


  // ========================================
  // INITIALIZE USER NOTIFICATION STATE
  // ========================================

  useEffect(() => {

    processedEventsRef.current.clear();


    if (!enabled || !userId) {

      dispatch(resetNotifications());

      return;
    }


    dispatch(

      initializeNotifications(userId)

    );

  }, [dispatch, enabled, userId]);


  // ========================================
  // REGISTER PRIVATE EVENT SUBSCRIPTION
  // ========================================

  useEffect(() => {

    if (!enabled || !userId) {

      return;
    }


    let active = true;

    let unsubscribeEvents = null;


    // ======================================
    // VERIFY CURRENT SESSION
    // ======================================

    function isCurrentSession() {

      const auth = store.getState().auth;


      return (

        active &&

        auth.isAuthenticated &&

        auth.user?.role === 'TRADER' &&

        getUserId(auth.user) === userId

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
    // HANDLE PAPER TRADING EVENT
    // ======================================

    function handleEvent(event) {

      if (!isCurrentSession()) {

        return;
      }


      if (!isPaperTradingEvent(event)) {

        return;
      }


      const processedEvents =
        processedEventsRef.current;


      // Prevent duplicate event processing.

      if (processedEvents.has(event.eventId)) {

        return;
      }


      processedEvents.add(event.eventId);


      // Prevent unlimited memory growth.

      if (
        processedEvents.size >
        MAX_PROCESSED_EVENTS
      ) {

        const oldestEventId =
          processedEvents.values().next().value;


        processedEvents.delete(oldestEventId);
      }


      // Convert event to notification.

      const notification =
        createTradingNotification(event);


      // Store notification in Redux.

      dispatch(

        addNotification({

          ownerId: userId,

          notification,

        })

      );


      // Display realtime toast.
      // Placement and cancellation already have
      // mutation success toasts in the existing UI.

      if (

        event.eventType === 'ORDER_EXECUTED' ||

        event.eventType === 'ORDER_REJECTED'

      ) {

        showTradingToast(notification);
      }


      // Refresh all related account queries.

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
    }


    // Listen for connection and reconnection.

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

  ]);

}