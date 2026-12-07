import {
  usePaperWallet,
  usePaperOrders,
  usePaperTrades,
  usePaperTradeSummary,
  useOpenPaperOrderCount,
} from '../papertrading/usePaperTrading';

import {
  usePaperPortfolio,
} from '../papertrading/usePaperPortfolio';


// ==========================================
// DASHBOARD DATA
// ==========================================

export function useDashboardData() {

  const walletQuery = usePaperWallet();

  const portfolioQuery = usePaperPortfolio();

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
  // REFRESH ALL DASHBOARD DATA
  // ==========================================

  async function refreshDashboard() {

    return Promise.allSettled(
      queries.map(query => query.refetch())
    );
  }


  return {

    wallet: walletQuery.data,

    portfolio: portfolioQuery.data,

    recentOrders:
      ordersQuery.data?.content ?? [],

    recentTrades:
      tradesQuery.data?.content ?? [],

    tradeSummary:
      tradeSummaryQuery.data,

    openOrderCount:
      openOrdersQuery.data?.openOrders ?? null,


    // Loading states.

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


    // Individual error states.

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


    // Global states.

    isRefreshing:
      queries.some(query => query.isFetching),

    hasError:
      queries.some(query => query.isError),


    refreshDashboard,

  };
}