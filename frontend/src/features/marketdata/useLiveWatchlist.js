import {
  useEffect,
  useMemo,
  useState,
} from 'react';

import {
  useQueries,
  useQueryClient,
} from '@tanstack/react-query';

import { useAppSelector } from '../../hooks/useAppSelector';

import { useWebSocketConnection } from '../../hooks/useWebSocketConnection';

import { websocketService } from '../../services/websocket/websocketService';

import {
  getMarketInstrument,
} from './marketDataApi';

import {
  useBatchMarketQuotes,
} from './useMarketData';

import {
  normalizeMarketSymbol,
} from './marketSymbolUtils';

import { marketDataKeys } from './marketDataKeys';

import {
  isValidMarketTick,
  selectLatestTick,
  calculatePriceChange,
} from './marketTickUtils';


// ==========================================
// CONFIGURATION
// ==========================================

const MAX_WATCHLIST_SYMBOLS = 10;

const MAX_LIVE_TICK_AGE_MS = 30_000;

const TICK_FRESHNESS_CHECK_MS = 5_000;


// ==========================================
// INSTRUMENT KEY
// ==========================================

function createInstrumentKey(exchange, token) {

  return `${exchange}:${token}`;
}


// ==========================================
// TICK FRESHNESS VALIDATION
// ==========================================

function isFreshMarketTick(tick, now) {

  if (!isValidMarketTick(tick)) {

    return false;
  }

  const timestamp = new Date(
    tick.exchangeTimestamp
  ).getTime();

  if (!Number.isFinite(timestamp)) {

    return false;
  }

  const age = now - timestamp;

  return (
    age >= 0 &&
    age <= MAX_LIVE_TICK_AGE_MS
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


  // ==========================================
  // NORMALIZE WATCHLIST SYMBOLS
  // ==========================================

  const symbolKey = JSON.stringify(

    [...new Set(

      symbols

        .map(normalizeMarketSymbol)

        .filter(Boolean)

    )].slice(0, MAX_WATCHLIST_SYMBOLS)

  );


  const normalizedSymbols = useMemo(

    () => JSON.parse(symbolKey),

    [symbolKey]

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

      refreshInterval: false,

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
  // OBSERVE WEBSOCKET TICK CACHE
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
  // PERIODIC TICK FRESHNESS CHECK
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

    normalizedSymbols.flatMap((symbol, index) => {

      const instrument =
        instruments[index]?.data;

      if (
        !instrument?.token ||
        !instrument?.exchange
      ) {

        return [];
      }


      return [{

        symbol,

        exchange: instrument.exchange,

        token: instrument.token,

      }];

    })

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


    const subscriptions =
      JSON.parse(subscriptionKey);


    const cleanups = subscriptions.map((item) =>

      websocketService.subscribeMarketData(

        item.exchange,

        item.token,

        (incomingTick) => {

          if (
            !isValidMarketTick(incomingTick)
          ) {

            return;
          }


          if (

            incomingTick.exchange !==
              item.exchange ||

            String(incomingTick.symbolToken) !==
              String(item.token)

          ) {

            return;
          }


          queryClient.setQueryData(

            marketDataKeys.tick(item.symbol),

            (previousTick) =>

              selectLatestTick(

                previousTick,

                incomingTick

              )

          );


          setNow(Date.now());

        }

      )

    );


    return () => {

      cleanups.forEach(
        (cleanup) => cleanup()
      );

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


      const instrumentKey = instrument

        ? createInstrumentKey(

            instrument.exchange,

            instrument.token

          )

        : null;


      const quote = instrumentKey

        ? quoteMap.get(instrumentKey) ?? null

        : batchQuotes.find(

            (item) =>

              normalizeMarketSymbol(
                item.tradingSymbol
              ) === symbol

          ) ?? null;


      const unavailable =
        unavailableMap.get(symbol) ?? null;


      const cachedTick =
        ticks[index]?.data;


      const tick =

        connection.isConnected &&

        instrument &&

        cachedTick?.exchange ===
          instrument.exchange &&

        String(cachedTick?.symbolToken) ===
          String(instrument.token) &&

        isFreshMarketTick(cachedTick, now)

          ? cachedTick

          : null;


      // Prefer fresh WebSocket data.

      const price =

        tick?.lastTradedPrice ??

        quote?.ltp ??

        null;


      const previousClose =
        quote?.close ?? null;


      const calculatedChange =
        calculatePriceChange(
          price,
          previousClose
        );


      const source = tick

        ? 'WEBSOCKET'

        : quote

          ? 'REST'

          : null;


      return {

        symbol,

        instrument,

        quote,

        tick,

        price,

        previousClose,

        ...calculatedChange,

        source,

        isStale:
          !tick && quote?.stale === true,

        unavailable,

        fetchedAt:
          quote?.fetchedAt ?? null,

        isLoading:

          !quote &&

          !tick &&

          (

            batchQuotesQuery.isLoading ||

            instruments[index]?.isLoading

          ),

        isFetching:
          batchQuotesQuery.isFetching,

        isError:

          !quote &&

          !tick &&

          (

            batchQuotesQuery.isError ||

            instruments[index]?.isError ||

            Boolean(unavailable)

          ),

      };

    }

  );


  // ==========================================
  // RETURN SHARED WATCHLIST STATE
  // ==========================================

  return {

    stocks,

    connectionStatus:
      connection.status,

    isConnected:
      connection.isConnected,

    isLoading:
      stocks.some(
        (stock) => stock.isLoading
      ),

    isFetching:
      batchQuotesQuery.isFetching,

    isError:
      batchQuotesQuery.isError,

    refetchQuotes:
      batchQuotesQuery.refetch,

  };
}