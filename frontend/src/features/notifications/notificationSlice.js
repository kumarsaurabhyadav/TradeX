import { createSlice } from '@reduxjs/toolkit';


// ==========================================
// CONFIGURATION
// ==========================================

const MAX_NOTIFICATIONS = 100;


// ==========================================
// INITIAL STATE
// ==========================================

const initialState = {

  ownerId: null,

  notifications: [],

};


// ==========================================
// NOTIFICATION SLICE
// ==========================================

const notificationSlice = createSlice({

  name: 'notifications',

  initialState,

  reducers: {

    // ======================================
    // INITIALIZE USER NOTIFICATIONS
    // ======================================

    initializeNotifications(state, action) {

      const ownerId = action.payload;


      if (state.ownerId !== ownerId) {

        state.ownerId = ownerId;

        state.notifications = [];
      }
    },


    // ======================================
    // ADD NOTIFICATION
    // ======================================

    addNotification(state, action) {

      const {

        ownerId,

        notification,

      } = action.payload;


      if (
        !ownerId ||
        state.ownerId !== ownerId
      ) {

        return;
      }


      const alreadyExists =
        state.notifications.some(

          item => item.id === notification.id
        );


      if (alreadyExists) {

        return;
      }


      state.notifications.unshift(notification);


      if (
        state.notifications.length >
        MAX_NOTIFICATIONS
      ) {

        state.notifications.length =
          MAX_NOTIFICATIONS;
      }
    },


    // ======================================
    // MARK SINGLE NOTIFICATION AS READ
    // ======================================

    markNotificationAsRead(state, action) {

      const notification =
        state.notifications.find(

          item => item.id === action.payload
        );


      if (notification) {

        notification.read = true;
      }
    },


    // ======================================
    // MARK ALL NOTIFICATIONS AS READ
    // ======================================

    markAllNotificationsAsRead(state) {

      state.notifications.forEach(notification => {

        notification.read = true;
      });
    },


    // ======================================
    // REMOVE NOTIFICATION
    // ======================================

    removeNotification(state, action) {

      state.notifications =
        state.notifications.filter(

          item => item.id !== action.payload
        );
    },


    // ======================================
    // CLEAR NOTIFICATIONS
    // ======================================

    clearNotifications(state) {

      state.notifications = [];
    },


    // ======================================
    // RESET USER NOTIFICATION STATE
    // ======================================

    resetNotifications(state) {

      state.ownerId = null;

      state.notifications = [];
    },

  },

});


// ==========================================
// EXPORT ACTIONS
// ==========================================

export const {

  initializeNotifications,

  addNotification,

  markNotificationAsRead,

  markAllNotificationsAsRead,

  removeNotification,

  clearNotifications,

  resetNotifications,

} = notificationSlice.actions;


// ==========================================
// SELECTORS
// ==========================================

export const selectNotifications = state =>

  state.notifications.notifications;


export const selectNotificationCount = state =>

  state.notifications.notifications.length;


export const selectUnreadNotificationCount = state =>

  state.notifications.notifications.filter(

    notification => !notification.read

  ).length;


export const selectNotificationOwner = state =>

  state.notifications.ownerId;


// ==========================================
// EXPORT REDUCER
// ==========================================

export default notificationSlice.reducer;