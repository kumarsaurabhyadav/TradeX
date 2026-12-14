import { store } from '../../app/store/store';

import { queryClient } from '../../app/providers/queryClient';

import { logout } from './authSlice';

import {
  resetNotifications,
} from '../notifications/notificationSlice';

export function clearSession() {
  store.dispatch(logout());

  store.dispatch(resetNotifications());

  void queryClient.cancelQueries();

  queryClient.clear();

  void import(
    '../../services/websocket/websocketService'
  )
    .then(({ websocketService }) =>
      websocketService.disconnect()
    )
    .catch(() => {
      console.warn(
        '[TradeX] WebSocket cleanup failed'
      );
    });
}