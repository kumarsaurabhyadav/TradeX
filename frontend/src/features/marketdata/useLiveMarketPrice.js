import { useEffect, useState } from 'react';

import {

  useQuery,

  useQueryClient,

} from '@tanstack/react-query';


import { useAppSelector } from '../../hooks/useAppSelector';

import { useWebSocketConnection } from '../../hooks/useWebSocketConnection';

import { websocketService } from '../../services/websocket/websocketService';


import {

  useMarketQuote,

  useMarketInstrument,

} from './useMarketData';


import { marketDataKeys } from './marketDataKeys';


import {

  isValidMarketTick,

  selectLatestTick,

  calculatePriceChange,

} from './marketTickUtils';


export function useLiveMarketPrice(symbol) {

  const queryClient = useQueryClient();

  const accessToken = useAppSelector(

    (state) => state.auth.accessToken
  );

  const connection = useWebSocketConnection();


  const normalizedSymbol =
    typeof symbol === 'string'

      ? symbol.trim().toUpperCase()

      : '';


  const quoteQuery =
    useMarketQuote(normalizedSymbol);

  const instrumentQuery =
    useMarketInstrument(normalizedSymbol);


  const exchange =
    instrumentQuery.data?.exchange;

  const symbolToken =
    instrumentQuery.data?.token;


  const [now, setNow] = useState(Date.now);


  // Observe React Query cache without polling.

  const tickQuery = useQuery({

    queryKey: marketDataKeys.tick(normalizedSymbol),

    queryFn: () => null,

    enabled: false,

    staleTime: Infinity,

  });


  // Update tick freshness periodically.

  useEffect(() => {

    const timer = setInterval(() => {

      setNow(Date.now());

    }, 5000);

    return () => clearInterval(timer);

  }, []);


  // Subscribe to TradeX market data topic.

  useEffect(() => {

    if (
      !accessToken ||

      !connection.isConnected ||

      !normalizedSymbol ||

      !exchange ||

      !symbolToken
    ) {

      return;
    }


    const unsubscribe =
      websocketService.subscribeMarketData(

        exchange,

        symbolToken,

        (incomingTick) => {

          if (!isValidMarketTick(incomingTick)) {

            return;
          }

          if (

            incomingTick.exchange !== exchange ||

            String(incomingTick.symbolToken) !==
              String(symbolToken)

          ) {

            return;
          }


          queryClient.setQueryData(

            marketDataKeys.tick(normalizedSymbol),

            (previousTick) =>

              selectLatestTick(

                previousTick,

                incomingTick
              )
          );

          setNow(Date.now());
        }
      );


    return unsubscribe;

  }, [

    accessToken,

    connection.isConnected,

    normalizedSymbol,

    exchange,

    symbolToken,

    queryClient,

  ]);


  const quote = quoteQuery.data;

  const cachedTick = tickQuery.data;

  const tick = isValidMarketTick(cachedTick)
    ? cachedTick
    : null;


  const tickAgeMs = tick

    ? Math.max(
        0,
        now - Date.parse(tick.exchangeTimestamp)
      )

    : null;


  const isFreshTick =

    connection.isConnected &&

    tickAgeMs !== null &&

    tickAgeMs <= 30000;


  const price =

    tick?.lastTradedPrice ??

    quote?.ltp ??

    null;


  const previousClose = quote?.close ?? null;


  const { change, changePercent } =
    calculatePriceChange(price, previousClose);


  return {

    symbol: normalizedSymbol,

    instrument: instrumentQuery.data,

    quote,

    tick,

    price,

    previousClose,

    change,

    changePercent,

    tickAgeMs,

    isFreshTick,

    source: tick

      ? 'WEBSOCKET'

      : quote

        ? 'REST'

        : null,

    connectionStatus: connection.status,

    isConnected: connection.isConnected,

    isLoading:

      quoteQuery.isLoading ||

      instrumentQuery.isLoading,

    isError:

      quoteQuery.isError ||

      instrumentQuery.isError,

    error:

      quoteQuery.error ||

      instrumentQuery.error,

  };
}