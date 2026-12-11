import { useEffect, useMemo, useState } from 'react';

import {
  useQueries,
  useQueryClient,
} from '@tanstack/react-query';

import { useAppSelector } from '../../hooks/useAppSelector';

import { useWebSocketConnection } from '../../hooks/useWebSocketConnection';

import { websocketService } from '../../services/websocket/websocketService';

import { getMarketInstrument } from './marketDataApi';

import { useBatchMarketQuotes } from './useMarketData';

import { normalizeMarketSymbol } from './marketSymbolUtils';

import { marketDataKeys } from './marketDataKeys';

import {
  isValidMarketTick,
  selectLatestTick,
  calculatePriceChange,
} from './marketTickUtils';

import {
  useMarketSubscriptions,
} from './useMarketSubscriptions';

import {
  getMarketSession,
} from './marketSessionUtils';


// ==========================================
// CONFIGURATION
// ==========================================

const MAX_WATCHLIST_SYMBOLS = 10;

const MAX_LIVE_TICK_AGE_MS = 30_000;

const MAX_REST_QUOTE_AGE_MS = 30_000;

const MAX_FUTURE_OFFSET_MS = 5_000;

const TICK_FRESHNESS_CHECK_MS = 5_000;

const QUOTE_REFRESH_INTERVAL_MS = 15_000;


// ==========================================
// INSTRUMENT KEY
// ==========================================

function createInstrumentKey(exchange, token) {
  return `${exchange}:${token}`;
}


// ==========================================
// PRICE VALIDATION
// ==========================================

function getValidPrice(value) {

  if (value == null || value === '') {
    return null;
  }

  const price = Number(value);

  return Number.isFinite(price) && price > 0
    ? price
    : null;
}


// ==========================================
// TICK FRESHNESS VALIDATION
// ==========================================

function isFreshMarketTick(tick, now) {

  if (!isValidMarketTick(tick)) {
    return false;
  }

  const timestamp = Date.parse(
    tick.exchangeTimestamp
  );

  if (!Number.isFinite(timestamp)) {
    return false;
  }

  const age = now - timestamp;

  return (
    age >= -MAX_FUTURE_OFFSET_MS &&
    age <= MAX_LIVE_TICK_AGE_MS &&
    getValidPrice(tick.lastTradedPrice) !== null
  );
}


// ==========================================
// LIVE WATCHLIST HOOK
// ==========================================

export function useLiveWatchlist(symbols = []) {

  const queryClient = useQueryClient();

  const connection = useWebSocketConnection();

  const accessToken = useAppSelector(
    (state) => state.auth.accessToken
  );

  const [now, setNow] = useState(Date.now);

  const marketSession = getMarketSession(
    new Date(now)
  );

  const marketOpen = marketSession === 'OPEN';


  // ==========================================
  // NORMALIZE WATCHLIST SYMBOLS
  // ==========================================

  const symbolKey = JSON.stringify(

    [
      ...new Set(

        symbols

          .map(normalizeMarketSymbol)

          .filter(Boolean)

      ),
    ].slice(0, MAX_WATCHLIST_SYMBOLS)

  );

  const normalizedSymbols = useMemo(

    () => JSON.parse(symbolKey),

    [symbolKey]

  );


  // ==========================================
  // AUTOMATIC PROVIDER SUBSCRIPTIONS
  // ==========================================

  const marketSubscriptions =
    useMarketSubscriptions(

      normalizedSymbols,

      Boolean(accessToken)

    );


  // ==========================================
  // FETCH INSTRUMENT MAPPINGS
  // ==========================================

  const instruments = useQueries({

    queries: normalizedSymbols.map((symbol) => ({

      queryKey:
        marketDataKeys.instrument(symbol),

      queryFn: ({ signal }) =>
        getMarketInstrument(symbol, signal),

      enabled: Boolean(accessToken),

      staleTime: 60 * 60 * 1000,

      refetchOnWindowFocus: false,

      retry: false,

    })),

  });


  // ==========================================
  // FETCH SHARED BATCH REST QUOTES
  // ==========================================

  const batchQuotesQuery = useBatchMarketQuotes(

    normalizedSymbols,

    {
      enabled:
        Boolean(accessToken) &&
        normalizedSymbols.length > 0,

      refreshInterval: marketOpen
        ? QUOTE_REFRESH_INTERVAL_MS
        : false,
    }

  );

  const batchQuotes =
    batchQuotesQuery.data?.quotes ?? [];

  const unavailableQuotes =
    batchQuotesQuery.data?.unavailable ?? [];


  // ==========================================
  // INDEX QUOTES BY INSTRUMENT IDENTITY
  // ==========================================

  const quoteMap = new Map(

    batchQuotes.map((quote) => [

      createInstrumentKey(
        quote.exchange,
        quote.symbolToken
      ),

      quote,

    ])

  );

  const unavailableMap = new Map(

    unavailableQuotes.map((quote) => [

      normalizeMarketSymbol(
        quote.tradingSymbol
      ),

      quote,

    ])

  );


  // ==========================================
  // OBSERVE SHARED WEBSOCKET TICK CACHE
  // ==========================================

  const ticks = useQueries({

    queries: normalizedSymbols.map((symbol) => ({

      queryKey:
        marketDataKeys.tick(symbol),

      queryFn: () => null,

      enabled: false,

      staleTime: Infinity,

    })),

  });


  // ==========================================
  // PERIODIC MARKET DATA FRESHNESS CHECK
  // ==========================================

  useEffect(() => {

    const timer = setInterval(() => {

      setNow(Date.now());

    }, TICK_FRESHNESS_CHECK_MS);

    return () => clearInterval(timer);

  }, []);


  // ==========================================
  // PREPARE MARKET SUBSCRIPTIONS
  // ==========================================

  const subscriptionKey = JSON.stringify(

    normalizedSymbols.flatMap(
      (symbol, index) => {

        const instrument =
          instruments[index]?.data;

        if (
          !instrument?.token ||
          !instrument?.exchange
        ) {
          return [];
        }

        return [
          {
            symbol,

            exchange: instrument.exchange,

            token: instrument.token,
          },
        ];

      }
    )

  );


  // ==========================================
  // REGISTER WEBSOCKET SUBSCRIPTIONS
  // ==========================================

  useEffect(() => {

    if (
      !accessToken ||
      !connection.isConnected
    ) {
      return;
    }

    const subscriptions = JSON.parse(
      subscriptionKey
    );

    const cleanups = subscriptions.map(
      (item) =>

        websocketService.subscribeMarketData(

          item.exchange,

          item.token,

          (incomingTick) => {

            if (!isValidMarketTick(incomingTick)) {
              return;
            }

            // Reject ticks belonging to another instrument.

            if (
              incomingTick.exchange !== item.exchange ||
              String(incomingTick.symbolToken) !==
                String(item.token)
            ) {
              return;
            }

            // Validate incoming tick timestamp.

            const timestamp = Date.parse(
              incomingTick.exchangeTimestamp
            );

            const receivedAt = Date.now();

            const age = receivedAt - timestamp;

            if (
              !Number.isFinite(timestamp) ||
              age < -MAX_FUTURE_OFFSET_MS
            ) {
              return;
            }

            // Reject invalid market prices.

            if (
              getValidPrice(
                incomingTick.lastTradedPrice
              ) === null
            ) {
              return;
            }

            // Update the shared market tick cache.

            queryClient.setQueryData(

              marketDataKeys.tick(item.symbol),

              (previousTick) =>
                selectLatestTick(
                  previousTick,
                  incomingTick
                )

            );

            setNow(receivedAt);

          }

        )

    );

    return () => {

      cleanups.forEach((cleanup) => {

        cleanup();

      });

    };

  }, [
    accessToken,
    connection.isConnected,
    subscriptionKey,
    queryClient,
  ]);


  // ==========================================
  // BUILD WATCHLIST VIEW MODEL
  // ==========================================

  const stocks = normalizedSymbols.map(
    (symbol, index) => {

      const instrument =
        instruments[index]?.data;


      // ==========================================
      // RESOLVE INSTRUMENT IDENTITY
      // ==========================================

      const instrumentKey = instrument

        ? createInstrumentKey(
            instrument.exchange,
            instrument.token
          )

        : null;


      // ==========================================
      // RESOLVE REST QUOTE
      // ==========================================

      const quote = instrumentKey

        ? (
            quoteMap.get(instrumentKey) ??
            null
          )

        : (
            batchQuotes.find(
              (item) =>
                normalizeMarketSymbol(
                  item.tradingSymbol
                ) === symbol
            ) ?? null
          );

      const unavailable =
        unavailableMap.get(symbol) ?? null;


      // ==========================================
      // RESOLVE CACHED WEBSOCKET TICK
      // ==========================================

      const cachedTick =
        ticks[index]?.data;

      const validCachedTick =

        instrument &&

        isValidMarketTick(cachedTick) &&

        cachedTick.exchange ===
          instrument.exchange &&

        String(cachedTick.symbolToken) ===
          String(instrument.token)

          ? cachedTick

          : null;


      // ==========================================
      // WEBSOCKET TICK FRESHNESS
      // ==========================================

      const websocketPrice = getValidPrice(
        validCachedTick?.lastTradedPrice
      );

      const tickTimestamp = validCachedTick

        ? Date.parse(
            validCachedTick.exchangeTimestamp
          )

        : null;

      const tickAgeMs =
        tickTimestamp !== null &&
        Number.isFinite(tickTimestamp)

          ? Math.max(0, now - tickTimestamp)

          : null;

      const isFreshTick = Boolean(

        marketOpen &&

        connection.isConnected &&

        websocketPrice !== null &&

        isFreshMarketTick(
          validCachedTick,
          now
        )

      );

      const tick = isFreshTick

        ? validCachedTick

        : null;


      // ==========================================
      // REST QUOTE FRESHNESS
      // ==========================================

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

      const isFreshRestQuote = Boolean(

        marketOpen &&

        restPrice !== null &&

        quote?.stale === false &&

        !batchQuotesQuery.isError &&

        quoteAgeMs !== null &&

        quoteAgeMs >= -MAX_FUTURE_OFFSET_MS &&

        quoteAgeMs <= MAX_REST_QUOTE_AGE_MS

      );


      // ==========================================
      // SELECT BEST AVAILABLE MARKET PRICE
      // ==========================================

      let price = null;

      let source = null;


      if (isFreshTick) {

        // Priority 1: Fresh WebSocket price.

        price = websocketPrice;

        source = 'WEBSOCKET';

      } else if (isFreshRestQuote) {

        // Priority 2: Fresh REST quote.

        price = restPrice;

        source = 'REST';

      } else if (restPrice !== null) {

        // Priority 3: Last available REST quote.

        price = restPrice;

        source = 'REST';

      } else if (websocketPrice !== null) {

        // Priority 4: Last available WebSocket tick.

        price = websocketPrice;

        source = 'WEBSOCKET';

      }


      // ==========================================
      // SELECTED PRICE FRESHNESS
      // ==========================================

      const isStale =

        source === 'WEBSOCKET'

          ? !isFreshTick

          : source === 'REST'

            ? !isFreshRestQuote

            : false;


      // ==========================================
      // PRICE CHANGE CALCULATION
      // ==========================================

      const previousClose = getValidPrice(
        quote?.close
      );

      const calculatedChange =
        calculatePriceChange(
          price,
          previousClose
        );


      // ==========================================
      // STOCK VIEW MODEL
      // ==========================================

      return {

        symbol,

        instrument,

        quote,

        tick,

        cachedTick: validCachedTick,

        price,

        previousClose,

        ...calculatedChange,

        source,


        // Market data freshness

        isStale,

        isFreshTick,

        isFreshRestQuote,

        tickAgeMs,

        quoteAgeMs,


        // Market data timestamps

        fetchedAt:
          quote?.fetchedAt ?? null,

        exchangeTimestamp:
          validCachedTick?.exchangeTimestamp ??
          null,


        // Unavailable quote information

        unavailable,


        // Loading state

        isLoading:

          price === null &&

          (
            batchQuotesQuery.isLoading ||

            Boolean(
              instruments[index]?.isLoading
            )
          ),


        // Background refresh state

        isFetching:
          batchQuotesQuery.isFetching,


        // Error state

        isError:

          price === null &&

          (
            batchQuotesQuery.isError ||

            Boolean(
              instruments[index]?.isError
            ) ||

            Boolean(unavailable)
          ),

      };

    }
  );


  // ==========================================
  // ACTUAL LIVE MARKET DATA AVAILABILITY
  // ==========================================

  const hasLiveData =

    marketOpen &&

    connection.isConnected &&

    stocks.some(
      (stock) =>
        stock.source === 'WEBSOCKET' &&
        stock.isFreshTick &&
        !stock.isStale
    );


  // ==========================================
  // RETURN SHARED WATCHLIST STATE
  // ==========================================

  return {

    stocks,


    // WebSocket connection

    connectionStatus:
      connection.status,

    isConnected:
      connection.isConnected,


    // Loading and errors

    isLoading:
      stocks.some(
        (stock) => stock.isLoading
      ),

    isFetching:
      batchQuotesQuery.isFetching,

    isError:
      batchQuotesQuery.isError,


    // Manual quote refresh

    refetchQuotes:
      batchQuotesQuery.refetch,


    // Market session

    marketSession,

    isMarketOpen: marketOpen,


    // Live market data availability

    hasLiveData,


    // Provider subscription management

    subscriptions:
      marketSubscriptions.subscriptions,

    isSubscriptionError:
      marketSubscriptions.isError,

  };
}