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

  revision: 0,

  isSyncing: false,

  isMutating: false,

  syncError: null,

  lastSyncedAt: null,

};


// ==========================================
// SORT AND LIMIT
// ==========================================

function sortAndLimitNotifications(notifications) {

  return notifications

    .sort((first, second) => {

      const difference =
        Date.parse(second.occurredAt) -
        Date.parse(first.occurredAt);

      return difference ||
        String(second.id).localeCompare(String(first.id));

    })

    .slice(0, MAX_NOTIFICATIONS);

}


// ==========================================
// NOTIFICATION SLICE
// ==========================================

const notificationSlice = createSlice({

  name: 'notifications',

  initialState,

  reducers: {

    // INITIALIZE USER

    initializeNotifications(state, action) {

      const ownerId = action.payload;

      if (state.ownerId !== ownerId) {

        return {
          ...initialState,
          ownerId,
          notifications: [],
        };

      }

    },


    // RESTORE LOCAL HISTORY

    hydrateNotifications(state, action) {

      const {
        ownerId,
        notifications,
      } = action.payload;

      if (
        ownerId == null ||
        state.ownerId !== ownerId ||
        !Array.isArray(notifications)
      ) {

        return;

      }

      const merged = new Map();

      notifications.forEach(notification => {

        if (notification?.id) {

          merged.set(notification.id, notification);

        }

      });

      state.notifications.forEach(notification => {

        merged.set(notification.id, notification);

      });

      state.notifications = sortAndLimitNotifications(
        [...merged.values()]
      );

      state.revision++;

    },


    // SERVER SYNCHRONIZATION STARTED

    notificationSyncStarted(state, action) {

      if (state.ownerId !== action.payload) {

        return;

      }

      state.isSyncing = true;

      state.syncError = null;

    },


    // RECONCILE SERVER HISTORY

    mergeServerNotifications(state, action) {

      const {
        ownerId,
        notifications,
        expectedRevision,
        syncedAt,
      } = action.payload;

      if (
        ownerId == null ||
        state.ownerId !== ownerId ||
        !Array.isArray(notifications)
      ) {

        return;

      }

      // Do not overwrite changes made while
      // the history request was running.

      if (
        state.revision !== expectedRevision ||
        state.isMutating
      ) {

        return;

      }

      // Server history is authoritative.
      // Dismissed notifications must disappear.

      state.notifications = sortAndLimitNotifications(
        [...notifications]
      );

      state.lastSyncedAt = syncedAt;

      state.syncError = null;

      state.revision++;

    },


    // SERVER SYNCHRONIZATION FAILED

    notificationSyncFailed(state, action) {

      const { ownerId, message } = action.payload;

      if (state.ownerId !== ownerId) {

        return;

      }

      state.syncError = message;

    },


    // SERVER SYNCHRONIZATION FINISHED

    notificationSyncFinished(state, action) {

      if (state.ownerId !== action.payload) {

        return;

      }

      state.isSyncing = false;

    },


    // MUTATION STARTED

    notificationMutationStarted(state, action) {

      if (state.ownerId !== action.payload) {

        return;

      }

      state.isMutating = true;

      state.revision++;

    },


    // MUTATION FINISHED

    notificationMutationFinished(state, action) {

      if (state.ownerId !== action.payload) {

        return;

      }

      state.isMutating = false;

      state.revision++;

    },


    // ADD REALTIME NOTIFICATION

    addNotification(state, action) {

      const {
        ownerId,
        notification,
      } = action.payload;

      if (
        ownerId == null ||
        state.ownerId !== ownerId ||
        !notification?.id
      ) {

        return;

      }

      const exists = state.notifications.some(
        item => item.id === notification.id
      );

      if (exists) {

        return;

      }

      state.notifications = sortAndLimitNotifications([

        notification,

        ...state.notifications,

      ]);

      state.revision++;

    },


    // MARK SINGLE NOTIFICATION AS READ

    markNotificationAsRead(state, action) {

      const notification = state.notifications.find(
        item => item.id === action.payload
      );

      if (notification && !notification.read) {

        notification.read = true;

        state.revision++;

      }

    },


    // MARK ALL NOTIFICATIONS AS READ

    markAllNotificationsAsRead(state) {

      state.notifications.forEach(notification => {

        notification.read = true;

      });

      state.revision++;

    },


    // REMOVE SINGLE NOTIFICATION

    removeNotification(state, action) {

      state.notifications = state.notifications.filter(
        item => item.id !== action.payload
      );

      state.revision++;

    },


    // CLEAR NOTIFICATION HISTORY

    clearNotifications(state) {

      state.notifications = [];

      state.revision++;

    },


    // RESET USER STATE

    resetNotifications() {

      return {
        ...initialState,
        notifications: [],
      };

    },

  },

});


// ==========================================
// EXPORT ACTIONS
// ==========================================

export const {

  initializeNotifications,

  hydrateNotifications,

  notificationSyncStarted,

  mergeServerNotifications,

  notificationSyncFailed,

  notificationSyncFinished,

  notificationMutationStarted,

  notificationMutationFinished,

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

export const selectNotifications = state => {

  const currentOwnerId =
    state.auth.user?.userId ??
    state.auth.user?.id ??
    state.auth.user?.email ??
    null;

  return (
    state.auth.isAuthenticated &&
    currentOwnerId != null &&
    state.notifications.ownerId === currentOwnerId
  )
    ? state.notifications.notifications
    : [];

};


export const selectNotificationCount = state =>
  selectNotifications(state).length;


export const selectUnreadNotificationCount = state =>
  selectNotifications(state).filter(
    notification => !notification.read
  ).length;


export const selectNotificationOwner = state =>
  state.notifications.ownerId;


export const selectNotificationSyncing = state =>
  state.notifications.isSyncing;


export const selectNotificationMutating = state =>
  state.notifications.isMutating;


export const selectNotificationSyncError = state =>
  state.notifications.syncError;


export const selectNotificationLastSyncedAt = state =>
  state.notifications.lastSyncedAt;


// ==========================================
// EXPORT REDUCER
// ==========================================

export default notificationSlice.reducer;