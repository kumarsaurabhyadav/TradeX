import { configureStore } from '@reduxjs/toolkit';

import authReducer from '../../features/auth/authSlice';

import notificationReducer from '../../features/notifications/notificationSlice';

import {

  saveStoredSession,

  clearStoredSession,

} from '../../features/auth/authStorage';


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
// TRACK PREVIOUS AUTHENTICATION STATE
// ==========================================

let previousAuthState = store.getState().auth;


// ==========================================
// PERSIST AUTHENTICATION CHANGES
// ==========================================

store.subscribe(() => {

  const currentAuthState = store.getState().auth;


  // Ignore unrelated Redux updates.

  if (currentAuthState === previousAuthState) {

    return;
  }


  previousAuthState = currentAuthState;


  if (

    currentAuthState.isAuthenticated &&

    currentAuthState.accessToken

  ) {

    saveStoredSession(currentAuthState);

  } else {

    clearStoredSession();

  }

});