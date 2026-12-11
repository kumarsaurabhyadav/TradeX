import {
  useEffect,
  useState,
} from 'react';

import {
  useQuery,
} from '@tanstack/react-query';

import {
  useAppSelector,
} from '../../hooks/useAppSelector';

import {
  getPaperPortfolioSummary,
} from './paperPortfolioApi';

import {
  PAPER_QUERY_KEYS,
} from './usePaperTrading';

import {
  isRegularMarketSession,
} from './paperTradingUtils';

const PORTFOLIO_REFRESH_INTERVAL_MS = 30_000;

const SESSION_CHECK_INTERVAL_MS = 5000;


export function usePaperPortfolio() {

  const userId = useAppSelector(

    (state) =>
      state.auth.user?.userId ??
      state.auth.user?.id ??
      state.auth.user?.email

  );

  const [marketOpen, setMarketOpen] = useState(

    () => isRegularMarketSession()

  );


  // ==========================================
  // TRACK MARKET SESSION
  // ==========================================

  useEffect(() => {

    const timer = setInterval(() => {

      setMarketOpen(
        isRegularMarketSession()
      );

    }, SESSION_CHECK_INTERVAL_MS);

    return () => clearInterval(timer);

  }, []);


  // ==========================================
  // FETCH AUTHORITATIVE PORTFOLIO SNAPSHOT
  // ==========================================

  return useQuery({

    queryKey: [

      ...PAPER_QUERY_KEYS.root(userId),

      'portfolio',

      'summary',

    ],

    queryFn: ({ signal }) =>

      getPaperPortfolioSummary(signal),

    enabled: Boolean(userId),

    staleTime: 15_000,

    gcTime: 5 * 60_000,

    refetchInterval: marketOpen

      ? PORTFOLIO_REFRESH_INTERVAL_MS

      : false,

    refetchIntervalInBackground: false,

    refetchOnMount: true,

    refetchOnWindowFocus: true,

    refetchOnReconnect: true,

    retry: false,

  });
}