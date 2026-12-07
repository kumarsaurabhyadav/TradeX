import { useSyncExternalStore } from 'react';

import { websocketService } from '../services/websocket/websocketService';


export function useWebSocketConnection() {

  const status = useSyncExternalStore(

    websocketService.subscribeStatus,

    websocketService.getStatus,

    () => 'disconnected'
  );


  return {

    status,

    isConnected: status === 'connected',

    isConnecting: status === 'connecting',

    isReconnecting: status === 'reconnecting',

    isDisconnected: status === 'disconnected',

    isError: status === 'error',

  };
}