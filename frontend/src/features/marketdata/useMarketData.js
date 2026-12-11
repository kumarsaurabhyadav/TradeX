import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";

import {
  getMarketQuote,
  getMarketInstrument,
  getHistoricalCandles,
  getLatestMarketTick,
  getAllMarketTicks,
  getMarketStreamStatus,
  connectMarketProvider,
  connectMarketStream,
  disconnectMarketStream,
  subscribeMarketInstrument,
  unsubscribeMarketInstrument,
  searchMarketInstruments,
  getBatchMarketQuotes,
} from "./marketDataApi";

import {
  normalizeMarketSymbols,
  MAX_BATCH_QUOTE_SYMBOLS,
} from "./marketSymbolUtils";

import { marketDataKeys } from "./marketDataKeys";

import { DEFAULT_CANDLE_INTERVAL } from "./marketDataConstants";

import { isMarketOpen } from "./marketSessionUtils";

function hasSymbol(symbol) {
  return typeof symbol === "string" && Boolean(symbol.trim());
}

function retryMarketRequest(failureCount, error) {
  const status = error.response?.status;

  if (status >= 400 && status < 500) {
    return false;
  }

  return failureCount < 1;
}

// ==============================
// STOCK QUOTE
// ==============================

export function useMarketQuote(symbol, { enablePolling = false } = {}) {
  return useQuery({
    queryKey: marketDataKeys.quote(symbol),

    queryFn: ({ signal }) => getMarketQuote(symbol, signal),

    enabled: hasSymbol(symbol),

    staleTime: 10_000,

    refetchInterval: () => {
      if (!enablePolling || !isMarketOpen()) {
        return false;
      }

      return 15_000;
    },

    refetchIntervalInBackground: false,

    refetchOnWindowFocus: true,

    refetchOnReconnect: true,

    retry: retryMarketRequest,
  });
}

// ==========================================
// BATCH MARKET QUOTES
// ==========================================

export function useBatchMarketQuotes(
  symbols = [],
  {
    enabled = true,
    refreshInterval = false,
  } = {}
) {
  const normalizedSymbols =
    normalizeMarketSymbols(symbols);

  const hasValidSymbols =
    normalizedSymbols.length > 0 &&
    normalizedSymbols.length <=
      MAX_BATCH_QUOTE_SYMBOLS;

  return useQuery({
    queryKey:
      marketDataKeys.batchQuotes(
        normalizedSymbols
      ),

    queryFn: ({ signal }) =>
      getBatchMarketQuotes(
        normalizedSymbols,
        signal
      ),

    enabled:
      enabled && hasValidSymbols,

    staleTime: 10_000,

    gcTime: 5 * 60_000,

    refetchOnMount: true,

    refetchOnWindowFocus: true,

    refetchOnReconnect: true,

    refetchInterval: refreshInterval,

    refetchIntervalInBackground: false,

    retry: false,
  });
}

// ==============================
// STOCK INSTRUMENT
// ==============================

export function useMarketInstrument(symbol) {
  return useQuery({
    queryKey: marketDataKeys.instrument(symbol),

    queryFn: ({ signal }) => getMarketInstrument(symbol, signal),

    enabled: hasSymbol(symbol),

    staleTime: 1000 * 60 * 60,

    gcTime: 1000 * 60 * 60,

    retry: retryMarketRequest,
  });
}

// ==============================
// HISTORICAL CANDLES
// ==============================

export function useHistoricalCandles({
  symbol,
  interval = DEFAULT_CANDLE_INTERVAL,
  from,
  to,
}) {
  return useQuery({
    queryKey: marketDataKeys.history(symbol, interval, from, to),

    queryFn: ({ signal }) =>
      getHistoricalCandles({
        symbol,
        interval,
        from,
        to,
        signal,
      }),

    enabled: hasSymbol(symbol) && Boolean(from) && Boolean(to),

    // Historical data remains fresh for 60 seconds.
    staleTime: 60_000,

    // Retain cached historical data for 30 minutes.
    gcTime: 30 * 60 * 1000,

    // Prevent unnecessary automatic requests.
    refetchOnWindowFocus: true,

    refetchOnReconnect: true,

    refetchOnMount: true,

    refetchInterval: () => {
      return isMarketOpen() ? 60_000 : false;
    },

    refetchIntervalInBackground: false,

    // Prevent retry flooding during provider failures.
    retry: false,

    // Retain previous data only for the same stock
    // and candle interval.
    placeholderData: (previousData, previousQuery) => {
      const previousKey = previousQuery?.queryKey;

      const currentKey = marketDataKeys.history(symbol, interval, from, to);

      if (
        previousKey?.[2] === currentKey[2] &&
        previousKey?.[3] === currentKey[3]
      ) {
        return previousData;
      }

      return undefined;
    },
  });
}

// ==============================
// LATEST TICK
// ==============================

export function useLatestMarketTick(symbol) {
  return useQuery({
    queryKey: marketDataKeys.tick(symbol),

    queryFn: ({ signal }) => getLatestMarketTick(symbol, signal),

    enabled: hasSymbol(symbol),

    staleTime: 5_000,

    refetchOnWindowFocus: false,

    retry: retryMarketRequest,
  });
}

// ==============================
// SEARCH MARKET INSTRUMENTS
// ==============================

export function useMarketInstruments({
  search = "",
  page = 0,
  size = 20,
  enabled = true,
} = {}) {
  return useQuery({
    queryKey: marketDataKeys.instrumentSearch(search, page, size),

    queryFn: ({ signal }) =>
      searchMarketInstruments({
        search,
        page,
        size,
        signal,
      }),

    enabled,

    staleTime: 5 * 60 * 1000,

    gcTime: 30 * 60 * 1000,

    refetchOnWindowFocus: false,

    refetchInterval: false,

    retry: retryMarketRequest,
  });
}

// ==============================
// ALL TICKS
// ==============================

export function useAllMarketTicks(enabled = true) {
  return useQuery({
    queryKey: marketDataKeys.allTicks(),

    queryFn: ({ signal }) => getAllMarketTicks(signal),

    enabled,

    staleTime: 5_000,

    retry: retryMarketRequest,
  });
}

// ==============================
// ADMIN STREAM STATUS
// ==============================

export function useMarketStreamStatus(enabled = false) {
  return useQuery({
    queryKey: marketDataKeys.streamStatus(),

    queryFn: ({ signal }) => getMarketStreamStatus(signal),

    enabled,

    staleTime: 5_000,

    refetchInterval: enabled ? 10_000 : false,

    retry: false,
  });
}

// ==============================
// ADMIN STREAM ACTIONS
// ==============================

export function useMarketStreamActions() {
  const queryClient = useQueryClient();

  const invalidateStatus = () =>
    queryClient.invalidateQueries({
      queryKey: marketDataKeys.streamStatus(),
    });

  const connectProvider = useMutation({
    mutationFn: connectMarketProvider,
  });

  const connectStream = useMutation({
    mutationFn: connectMarketStream,

    onSuccess: invalidateStatus,
  });

  const disconnectStream = useMutation({
    mutationFn: disconnectMarketStream,

    onSuccess: async () => {
      queryClient.removeQueries({
        queryKey: [...marketDataKeys.all, "tick"],
      });

      queryClient.setQueryData(
        marketDataKeys.allTicks(),

        {},
      );

      await invalidateStatus();
    },
  });

  const subscribeInstrument = useMutation({
    mutationFn: subscribeMarketInstrument,

    onSuccess: invalidateStatus,
  });

  const unsubscribeInstrument = useMutation({
    mutationFn: unsubscribeMarketInstrument,

    onSuccess: async (_, symbol) => {
      queryClient.removeQueries({
        queryKey: marketDataKeys.tick(symbol),
      });

      await Promise.all([
        invalidateStatus(),

        queryClient.invalidateQueries({
          queryKey: marketDataKeys.allTicks(),
        }),
      ]);
    },
  });

  return {
    connectProvider,

    connectStream,

    disconnectStream,

    subscribeInstrument,

    unsubscribeInstrument,
  };
}
