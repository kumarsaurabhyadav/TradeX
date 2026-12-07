import { store } from '../../app/store/store';

import { queryClient } from '../../app/providers/queryClient';

import { websocketService } from '../../services/websocket/websocketService';

import { logout } from './authSlice';

export function clearSession() {
  store.dispatch(logout());

  void queryClient.cancelQueries();

  queryClient.clear();

  void websocketService.disconnect().catch(() => {
    console.warn(
      '[TradeX] WebSocket cleanup failed'
    );
  });
}