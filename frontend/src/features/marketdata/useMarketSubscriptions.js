import { useEffect } from 'react';

import {
  useQueries,
} from '@tanstack/react-query';

import {
  ensureMarketSubscription,
} from './marketDataApi';

import {
  normalizeMarketSymbols,
} from './marketSymbolUtils';

import {
  isMarketOpen,
} from './marketSessionUtils';

const SUBSCRIPTION_REFRESH_MS = 60_000;

const SUBSCRIPTION_RETRY_MS = 30_000;

export function useMarketSubscriptions(
  symbols = [],
  enabled = true
) {
  const normalizedSymbols =
    normalizeMarketSymbols(symbols);

  const queries = useQueries({
    queries: normalizedSymbols.map((symbol) => ({
      queryKey: [
        'market-subscription',
        symbol,
      ],

      queryFn: async ({ signal }) => {
        if (!isMarketOpen()) {
          return {
            symbol,
            status: 'MARKET_CLOSED',
          };
        }

        const response =
          await ensureMarketSubscription(
            symbol,
            signal
          );

        return {
          ...response,
          symbol,
          status: 'REQUESTED',
        };
      },

      enabled,

      staleTime: SUBSCRIPTION_REFRESH_MS,

      gcTime: 5 * 60_000,

      refetchInterval: (query) => {
        if (query.state.status === 'error') {
          const status =
            query.state.error?.response?.status;

          if (
            [400, 401, 403, 404].includes(status)
          ) {
            return false;
          }

          return SUBSCRIPTION_RETRY_MS;
        }

        return isMarketOpen()
          ? SUBSCRIPTION_REFRESH_MS
          : SUBSCRIPTION_RETRY_MS;
      },

      refetchIntervalInBackground: false,

      refetchOnWindowFocus: true,

      refetchOnReconnect: true,

      retry: false,
    })),
  });

  return {
    subscriptions: normalizedSymbols.map(
  (symbol, index) => {
    const query = queries[index];

    return {
      symbol,

      status: !enabled
        ? 'IDLE'
        : query?.isError
          ? 'ERROR'
          : query?.data?.status ??
            'PENDING',

      error: query?.error ?? null,
    };
  }
),

    isLoading: queries.some(
      (query) => query.isLoading
    ),

    isError: queries.some(
      (query) => query.isError
    ),
  };
}