import { useMemo } from 'react';

import {
  usePaperPortfolio,
} from './usePaperPortfolio';

import {
  useLiveWatchlist,
} from '../marketdata/useLiveWatchlist';

import {
  MAX_BATCH_QUOTE_SYMBOLS,
} from '../marketdata/marketSymbolUtils';

import {
  calculateLivePortfolio,
  getPortfolioSymbols,
} from './portfolioValuationUtils';


// ==========================================
// CONFIGURATION
// ==========================================

const MAX_PORTFOLIO_SYMBOLS =
  MAX_BATCH_QUOTE_SYMBOLS;


// ==========================================
// LIVE PAPER PORTFOLIO
// ==========================================

export function useLivePaperPortfolio() {

  const portfolioQuery = usePaperPortfolio();

  const snapshot = portfolioQuery.data;


  // ==========================================
  // EXTRACT HOLDING SYMBOLS
  // ==========================================

  const symbols = useMemo(

    () => getPortfolioSymbols(snapshot),

    [snapshot]

  );


  // ==========================================
  // PORTFOLIO MARKET DATA
  // ==========================================

  const marketData = useLiveWatchlist(

    symbols,

    {

      maxSymbols: MAX_PORTFOLIO_SYMBOLS,

    }

  );


  // ==========================================
  // CALCULATE LIVE PORTFOLIO
  // ==========================================

  const portfolio = calculateLivePortfolio(

    snapshot,

    marketData.stocks,

    {

      now: marketData.freshnessCheckedAt,

      marketOpen: marketData.isMarketOpen,

    }

  );


  // ==========================================
  // REFRESH PORTFOLIO
  // ==========================================

  async function refreshPortfolio() {

    const requests = [

      portfolioQuery.refetch(),

    ];


    if (marketData.selectedSymbolCount > 0) {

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


    // Subscription capacity

    maxLiveSymbols:
      marketData.maxSymbols,

    requestedSymbolCount:
      marketData.requestedSymbolCount,

    selectedSymbolCount:
      marketData.selectedSymbolCount,

    overflowSymbols:
      marketData.overflowSymbols,

    subscriptionCapacityExceeded:
      marketData.subscriptionCapacityExceeded,


    // Market session

    marketSession:
      marketData.marketSession,

    isMarketOpen:
      marketData.isMarketOpen,


    // WebSocket connection

    isConnected:
      marketData.isConnected,


    // Portfolio valuation

    hasLiveValuation:
      portfolio?.hasLiveValuation ?? false,

    isFullyLive:
      portfolio?.isFullyLive ?? false,

    liveHoldings:
      portfolio?.liveHoldings ?? 0,


    // Market data states

    isMarketDataFetching:
      marketData.isFetching,

    isMarketDataError:
      marketData.isError,

    isSubscriptionError:
      marketData.isSubscriptionError,


    // Combined fetching state

    isFetching:

      portfolioQuery.isFetching ||

      marketData.isFetching,


    // Manual refresh

    refetch: refreshPortfolio,


    // Freshness timestamp

    freshnessCheckedAt:
      marketData.freshnessCheckedAt,

  };

}