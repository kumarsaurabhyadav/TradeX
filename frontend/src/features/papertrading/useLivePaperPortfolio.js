import {
  useEffect,
  useMemo,
  useState,
} from 'react';

import {
  usePaperPortfolio,
} from './usePaperPortfolio';

import {
  useLiveWatchlist,
} from '../marketdata/useLiveWatchlist';

import {
  calculateLivePortfolio,
  getPortfolioSymbols,
} from './portfolioValuationUtils';

const VALUATION_CHECK_INTERVAL_MS = 5000;


// ==========================================
// LIVE PAPER PORTFOLIO
// ==========================================

export function useLivePaperPortfolio() {

  const portfolioQuery = usePaperPortfolio();

  const snapshot = portfolioQuery.data;

  const [now, setNow] = useState(Date.now);


  // ==========================================
  // EXTRACT HOLDING SYMBOLS
  // ==========================================

  const symbols = useMemo(

    () => getPortfolioSymbols(snapshot),

    [snapshot]

  );


  // ==========================================
  // SUBSCRIBE TO PORTFOLIO MARKET DATA
  // ==========================================

  const marketData = useLiveWatchlist(symbols);


  // ==========================================
  // PERIODIC FRESHNESS CHECK
  // ==========================================

  useEffect(() => {

    const timer = setInterval(() => {

      setNow(Date.now());

    }, VALUATION_CHECK_INTERVAL_MS);

    return () => clearInterval(timer);

  }, []);


  // ==========================================
  // CALCULATE LIVE PORTFOLIO
  // ==========================================

  const portfolio = calculateLivePortfolio(

    snapshot,

    marketData.stocks,

    {

      now: Date.now(),

      marketOpen: marketData.isMarketOpen,

    }

  );


  // ==========================================
  // REFRESH SNAPSHOT AND MARKET QUOTES
  // ==========================================

  async function refreshPortfolio() {

    const requests = [
      portfolioQuery.refetch(),
    ];

    if (symbols.length > 0) {

      requests.push(
        marketData.refetchQuotes()
      );

    }

    return Promise.allSettled(requests);
  }


  // ==========================================
  // RETURN PORTFOLIO STATE
  // ==========================================

  return {

    ...portfolioQuery,

    data: portfolio,

    snapshot,

    symbols,

    marketSession:
      marketData.marketSession,

    isMarketOpen:
      marketData.isMarketOpen,

    isConnected:
      marketData.isConnected,

    hasLiveValuation:
      portfolio?.hasLiveValuation ?? false,

    isFullyLive:
      portfolio?.isFullyLive ?? false,

    liveHoldings:
      portfolio?.liveHoldings ?? 0,

    isMarketDataFetching:
      marketData.isFetching,

    isMarketDataError:
      marketData.isError,

    isFetching:
      portfolioQuery.isFetching ||
      marketData.isFetching,

    refetch: refreshPortfolio,

    freshnessCheckedAt: now,

  };
}