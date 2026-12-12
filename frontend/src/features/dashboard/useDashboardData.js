import {
  usePaperWallet,
  usePaperOrders,
  usePaperTrades,
  usePaperTradeSummary,
  useOpenPaperOrderCount,
} from '../papertrading/usePaperTrading';

import {
  useLivePaperPortfolio,
} from '../papertrading/useLivePaperPortfolio';


// ==========================================
// DASHBOARD DATA HOOK
// ==========================================

export function useDashboardData() {

  const walletQuery = usePaperWallet();

  const portfolioQuery = useLivePaperPortfolio();

  const ordersQuery = usePaperOrders({
    page: 0,
    size: 5,
  });

  const tradesQuery = usePaperTrades({
    page: 0,
    size: 5,
  });

  const tradeSummaryQuery = usePaperTradeSummary();

  const openOrdersQuery = useOpenPaperOrderCount();


  const queries = [
    walletQuery,
    portfolioQuery,
    ordersQuery,
    tradesQuery,
    tradeSummaryQuery,
    openOrdersQuery,
  ];


  // ==========================================
  // REFRESH DASHBOARD
  // ==========================================

  async function refreshDashboard() {

    return Promise.allSettled(
      queries.map(query => query.refetch())
    );

  }


  // ==========================================
  // DASHBOARD STATE
  // ==========================================

  return {

    wallet: walletQuery.data,

    portfolio: portfolioQuery.data,

    portfolioSnapshot: portfolioQuery.snapshot,

    recentOrders:
      ordersQuery.data?.content ?? [],

    recentTrades:
      tradesQuery.data?.content ?? [],

    tradeSummary:
      tradeSummaryQuery.data,

    openOrderCount:
      openOrdersQuery.data?.openOrders ?? null,


    // ==========================================
    // MARKET SESSION
    // ==========================================

    marketSession:
      portfolioQuery.marketSession,

    isMarketOpen:
      portfolioQuery.isMarketOpen ?? false,

    isMarketConnected:
      portfolioQuery.isConnected ?? false,


    // ==========================================
    // LIVE VALUATION
    // ==========================================

    hasLiveValuation:
      portfolioQuery.hasLiveValuation ?? false,

    isFullyLive:
      portfolioQuery.isFullyLive ?? false,

    liveHoldings:
      portfolioQuery.liveHoldings ?? 0,

    freshnessCheckedAt:
      portfolioQuery.freshnessCheckedAt,


    // ==========================================
    // SUBSCRIPTION CAPACITY
    // ==========================================

    subscriptionCapacityExceeded:
      portfolioQuery.subscriptionCapacityExceeded ?? false,

    requestedSymbolCount:
      portfolioQuery.requestedSymbolCount ?? 0,

    selectedSymbolCount:
      portfolioQuery.selectedSymbolCount ?? 0,

    overflowSymbols:
      portfolioQuery.overflowSymbols ?? [],


    // ==========================================
    // LOADING STATES
    // ==========================================

    isWalletLoading:
      walletQuery.isPending,

    isPortfolioLoading:
      portfolioQuery.isPending,

    isOrdersLoading:
      ordersQuery.isPending,

    isTradesLoading:
      tradesQuery.isPending,

    isTradeSummaryLoading:
      tradeSummaryQuery.isPending,

    isOpenOrdersLoading:
      openOrdersQuery.isPending,


    // ==========================================
    // ACCOUNT ERROR STATES
    // ==========================================

    isWalletError:
      walletQuery.isError,

    isPortfolioError:
      portfolioQuery.isError,

    isOrdersError:
      ordersQuery.isError,

    isTradesError:
      tradesQuery.isError,

    isTradeSummaryError:
      tradeSummaryQuery.isError,

    isOpenOrdersError:
      openOrdersQuery.isError,


    // ==========================================
    // MARKET DATA ERROR STATES
    // ==========================================

    isMarketDataError:
      portfolioQuery.isMarketDataError ?? false,

    isSubscriptionError:
      portfolioQuery.isSubscriptionError ?? false,

    isMarketDataFetching:
      portfolioQuery.isMarketDataFetching ?? false,


    // ==========================================
    // GLOBAL STATES
    // ==========================================

    isRefreshing:
      queries.some(query => query.isFetching),

    hasError:
      queries.some(query => query.isError),


    refreshDashboard,

  };

}