import { useQuery } from '@tanstack/react-query';

import { useAppSelector } from '../../hooks/useAppSelector';

import {
  getPaperPortfolioSummary,
} from './paperPortfolioApi';

import {
  PAPER_QUERY_KEYS,
} from './usePaperTrading';

import {
  isRegularMarketSession,
} from './paperTradingUtils';


export function usePaperPortfolio() {

  const userId = useAppSelector(
    (state) =>
      state.auth.user?.userId ??
      state.auth.user?.id ??
      state.auth.user?.email
  );


  return useQuery({

    queryKey: [
      ...PAPER_QUERY_KEYS.root(userId),
      'portfolio',
      'summary',
    ],

    queryFn: ({ signal }) =>
      getPaperPortfolioSummary(signal),

    enabled: Boolean(userId),

    staleTime: 15000,

    refetchInterval: () =>
      isRegularMarketSession()
        ? 30000
        : false,

    refetchOnWindowFocus: true,

    retry: false,

  });
}