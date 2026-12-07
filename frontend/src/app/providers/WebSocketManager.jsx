import { useEffect } from 'react';

import {

  useAppSelector,

} from '../../hooks/useAppSelector';

import {

  websocketService,

} from '../../services/websocket/websocketService';

import {

  usePaperTradingEvents,

} from '../../features/papertrading/usePaperTradingEvents';


// ==========================================
// WEBSOCKET MANAGER
// ==========================================

export default function WebSocketManager() {

  const accessToken = useAppSelector(

    state => state.auth.accessToken

  );


  const isAuthenticated = useAppSelector(

    state => state.auth.isAuthenticated

  );


  const user = useAppSelector(

    state => state.auth.user

  );


  const userId =

    user?.userId ??

    user?.id ??

    user?.email ??

    null;


  const isTrader = user?.role === 'TRADER';


  // ========================================
  // MANAGE WEBSOCKET CONNECTION
  // ========================================

  useEffect(() => {

    if (!isAuthenticated || !accessToken) {

      void websocketService.disconnect().catch(() => {

        console.warn(

          '[TradeX] WebSocket cleanup failed'

        );

      });


      return;
    }


    websocketService.connect(accessToken);


    return () => {

      void websocketService.disconnect().catch(() => {

        console.warn(

          '[TradeX] WebSocket cleanup failed'

        );

      });

    };

  }, [accessToken, isAuthenticated]);


  // ========================================
  // PRIVATE PAPER TRADING EVENTS
  // ========================================

  usePaperTradingEvents({

    userId,

    enabled: Boolean(

      isAuthenticated &&

      accessToken &&

      isTrader &&

      userId

    ),

  });


  return null;
}