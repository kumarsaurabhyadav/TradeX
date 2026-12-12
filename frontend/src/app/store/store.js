import { configureStore } from '@reduxjs/toolkit';

import authReducer from '../../features/auth/authSlice';

import notificationReducer from '../../features/notifications/notificationSlice';

import {
  saveStoredSession,
  clearStoredSession,
} from '../../features/auth/authStorage';

import {
  saveStoredNotifications,
} from '../../features/notifications/notificationStorage';


// ==========================================
// CONFIGURE REDUX STORE
// ==========================================

export const store = configureStore({

  reducer: {

    auth: authReducer,

    notifications: notificationReducer,

  },

  devTools: import.meta.env.DEV,

});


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
// TRACK PREVIOUS STATE
// ==========================================

let previousAuthState =
  store.getState().auth;

let previousNotificationState =
  store.getState().notifications;


// ==========================================
// PERSIST REDUX STATE
// ==========================================

store.subscribe(() => {

  const state = store.getState();

  const currentAuthState = state.auth;

  const currentNotificationState =
    state.notifications;


  // ========================================
  // AUTHENTICATION PERSISTENCE
  // ========================================

  if (currentAuthState !== previousAuthState) {

    previousAuthState = currentAuthState;

    if (
      currentAuthState.isAuthenticated &&
      currentAuthState.accessToken
    ) {

      saveStoredSession(currentAuthState);

    } else {

      clearStoredSession();

    }

  }


  // ========================================
  // NOTIFICATION PERSISTENCE
  // ========================================

  if (
    currentNotificationState !==
    previousNotificationState
  ) {

    const oldNotificationState =
      previousNotificationState;

    previousNotificationState =
      currentNotificationState;


    const currentUserId = getUserId(
      currentAuthState.user
    );


    // Only persist notifications belonging
    // to the authenticated trader.

    if (
      !currentAuthState.isAuthenticated ||
      currentAuthState.user?.role !== 'TRADER' ||
      currentUserId == null ||
      currentNotificationState.ownerId !== currentUserId
    ) {
      return;
    }


    // Initialization must not overwrite
    // previously stored notifications.

    if (
      oldNotificationState.ownerId !==
      currentNotificationState.ownerId
    ) {
      return;
    }


    // Ignore unchanged notification arrays.

    if (
      oldNotificationState.notifications ===
      currentNotificationState.notifications
    ) {
      return;
    }


    saveStoredNotifications(

      currentUserId,

      currentNotificationState.notifications

    );

  }

});