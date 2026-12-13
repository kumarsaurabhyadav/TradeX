import { store } from '../../app/store/store';

import { queryClient } from '../../app/providers/queryClient';

import { websocketService } from '../../services/websocket/websocketService';

import { logout } from './authSlice';

import {
  resetNotifications,
} from '../notifications/notificationSlice';

export function clearSession() {
  store.dispatch(logout());

  store.dispatch(resetNotifications());

  void queryClient.cancelQueries();

  queryClient.clear();

  void websocketService.disconnect().catch(() => {
    console.warn(
      '[TradeX] WebSocket cleanup failed'
    );
  });
}