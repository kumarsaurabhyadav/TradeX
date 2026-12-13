import { useEffect, useState } from 'react';

import {
  useQuery,
  useQueryClient,
} from '@tanstack/react-query';

import { useAppSelector } from '../../hooks/useAppSelector';

import { useWebSocketConnection } from '../../hooks/useWebSocketConnection';

import { websocketService } from '../../services/websocket/websocketService';

import {
  useMarketSubscription,
} from './useMarketSubscription';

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

import {
  isFreshRestQuote,
  isFreshTimestamp,
} from './marketFreshnessUtils';

const MAX_TICK_AGE_MS = 30_000;

const MAX_FUTURE_OFFSET_MS = 5_000;

const MAX_REST_QUOTE_AGE_MS = 15_000;


// ========================================
// Validate market price
// ========================================

function getValidPrice(value) {

  if (value == null || value === '') {
    return null;
  }

  const price = Number(value);

  return Number.isFinite(price) && price > 0
    ? price
    : null;
}


// ========================================
// Live market price hook
// ========================================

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


  // ========================================
  // REST market quote
  // ========================================

  const quoteQuery = useMarketQuote(
    normalizedSymbol,
    {
      enablePolling: true,
    }
  );


  // ========================================
  // Instrument information
  // ========================================

  const instrumentQuery =
    useMarketInstrument(normalizedSymbol);

  const exchange =
    instrumentQuery.data?.exchange;

  const symbolToken =
    instrumentQuery.data?.token;


  // ========================================
  // Automatic provider subscription
  // ========================================

  const subscription = useMarketSubscription({
    symbol: normalizedSymbol,

    enabled: Boolean(
      accessToken &&
      normalizedSymbol &&
      symbolToken
    ),
  });


  // ========================================
  // Shared WebSocket tick cache
  // ========================================

  const [now, setNow] = useState(Date.now);

  const tickQuery = useQuery({

    queryKey:
      marketDataKeys.tick(normalizedSymbol),

    queryFn: () => null,

    enabled: false,

    staleTime: Infinity,

  });


  // ========================================
  // Recalculate market data freshness
  // ========================================

  useEffect(() => {

    const timer = setInterval(() => {

      setNow(Date.now());

    }, 1000);

    return () => clearInterval(timer);

  }, []);


  // ========================================
  // Subscribe to WebSocket market data
  // ========================================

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

          // Reject ticks belonging to another instrument.

          if (
            incomingTick.exchange !== exchange ||
            String(incomingTick.symbolToken) !==
              String(symbolToken)
          ) {
            return;
          }

          const timestamp = Date.parse(
            incomingTick.exchangeTimestamp
          );

          const receivedAt = Date.now();

          const age = receivedAt - timestamp;

          // Reject invalid or excessively future timestamps.

          if (
            !Number.isFinite(timestamp) ||
            age < -MAX_FUTURE_OFFSET_MS
          ) {
            return;
          }

          // Preserve the latest valid market tick.

          queryClient.setQueryData(

            marketDataKeys.tick(normalizedSymbol),

            (previousTick) =>
              selectLatestTick(
                previousTick,
                incomingTick
              )

          );

          setNow(receivedAt);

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


  // ========================================
  // Resolve cached market data
  // ========================================

  const quote = quoteQuery.data;

  const cachedTick = tickQuery.data;

  const tick =
    isValidMarketTick(cachedTick) &&
    cachedTick.exchange === exchange &&
    String(cachedTick.symbolToken) ===
      String(symbolToken)
      ? cachedTick
      : null;


  // ========================================
  // WebSocket tick freshness
  // ========================================

  const tickTimestamp = tick
    ? Date.parse(tick.exchangeTimestamp)
    : null;

  const rawTickAge =
    tickTimestamp !== null &&
    Number.isFinite(tickTimestamp)
      ? now - tickTimestamp
      : null;

  const tickAgeMs =
    rawTickAge !== null
      ? Math.max(0, rawTickAge)
      : null;

  const websocketPrice = getValidPrice(
    tick?.lastTradedPrice
  );

  const isFreshTick =
    connection.isConnected &&
    websocketPrice !== null &&
    isFreshTimestamp({
      timestamp: tickTimestamp,
      now,
      maxAgeMs: MAX_TICK_AGE_MS,
      maxFutureOffsetMs: MAX_FUTURE_OFFSET_MS,
    });


  // ========================================
  // REST quote freshness
  // ========================================

  const restPrice = getValidPrice(
    quote?.ltp
  );

  const quoteFetchedAt = Date.parse(
    quote?.fetchedAt ?? ''
  );

  const quoteAgeMs =
    Number.isFinite(quoteFetchedAt)
      ? now - quoteFetchedAt
      : null;

  const isFreshRestQuoteValue =
    isFreshRestQuote({
      price: restPrice,
      stale: quote?.stale,
      hasError: quoteQuery.isError,
      fetchedAt: quoteFetchedAt,
      now,
      maxAgeMs: MAX_REST_QUOTE_AGE_MS,
    });


  // ========================================
  // Select the best available market price
  // ========================================

  let price = null;

  let source = null;

  if (isFreshTick) {

    // Priority 1: Fresh WebSocket tick.

    price = websocketPrice;

    source = 'WEBSOCKET';

  } else if (isFreshRestQuoteValue) {

    // Priority 2: Fresh REST quote.

    price = restPrice;

    source = 'REST';

  } else if (
    websocketPrice !== null &&
    restPrice !== null
  ) {

    // Priority 3: Latest available cached price.

    if (
      Number.isFinite(tickTimestamp) &&
      (
        !Number.isFinite(quoteFetchedAt) ||
        tickTimestamp >= quoteFetchedAt
      )
    ) {

      price = websocketPrice;

      source = 'WEBSOCKET';

    } else {

      price = restPrice;

      source = 'REST';

    }

  } else if (restPrice !== null) {

    price = restPrice;

    source = 'REST';

  } else if (websocketPrice !== null) {

    price = websocketPrice;

    source = 'WEBSOCKET';

  }


  // ========================================
  // Selected price freshness
  // ========================================

  const isPriceStale =
    source === 'WEBSOCKET'
      ? !isFreshTick
      : source === 'REST'
        ? !isFreshRestQuoteValue
        : true;


  // ========================================
  // Price change calculation
  // ========================================

  const previousClose = getValidPrice(
    quote?.close
  );

  const {
    change,
    changePercent,
  } = calculatePriceChange(
    price,
    previousClose
  );


  // ========================================
  // Public hook response
  // ========================================

  return {

    symbol: normalizedSymbol,

    instrument: instrumentQuery.data,

    quote,

    tick,

    price,

    previousClose,

    change,

    changePercent,


    // Market data freshness

    tickAgeMs,

    quoteAgeMs,

    isFreshTick,

    isFreshRestQuote: isFreshRestQuoteValue,

    isPriceStale,

    source,


    // WebSocket connection

    connectionStatus: connection.status,

    isConnected: connection.isConnected,


    // Provider subscription

    subscriptionStatus: subscription.status,

    subscriptionError: subscription.error,

    isSubscribed: subscription.isSubscribed,


    // Loading and errors

    isLoading:
      quoteQuery.isLoading ||
      instrumentQuery.isLoading,

    isQuoteFetching: quoteQuery.isFetching,

    refetchQuote: quoteQuery.refetch,

    isError:
      quoteQuery.isError ||
      instrumentQuery.isError,

    error:
      quoteQuery.error ||
      instrumentQuery.error,

  };
}