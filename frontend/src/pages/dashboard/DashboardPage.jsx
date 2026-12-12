import { Link } from 'react-router-dom';

import {
  ArrowUpRight,
  RefreshCw,
  AlertTriangle,
  ShieldCheck,
  Clock,
} from 'lucide-react';

import PageHeader from '../../components/common/PageHeader';

import Card from '../../components/ui/Card';

import Watchlist from '../../features/market/Watchlist';

import MarketMovers from '../../features/market/MarketMovers';

import ChartPanel from '../../features/trading/ChartPanel';

import PaperOrdersTable from '../../features/papertrading/PaperOrdersTable';

import DashboardStats from '../../features/dashboard/DashboardStats';

import TradingPerformance from '../../features/dashboard/TradingPerformance';

import RecentTrades from '../../features/dashboard/RecentTrades';

import {
  useDashboardData,
} from '../../features/dashboard/useDashboardData';

import {
  useAppSelector,
} from '../../hooks/useAppSelector';

import {
  ROUTES,
} from '../../constants/routes';

import PortfolioLiveStatus from '../../features/papertrading/PortfolioLiveStatus';

import PortfolioAllocation from '../../features/papertrading/PortfolioAllocation';


// ==========================================
// DASHBOARD PAGE
// ==========================================

export default function DashboardPage() {

  const user = useAppSelector(
    state => state.auth.user
  );


  const dashboard = useDashboardData();


  const marketOpen = dashboard.isMarketOpen;

  const marketSession = dashboard.marketSession;

  const portfolio = dashboard.portfolio;


  const displayName =

    user?.name ??

    user?.fullName ??

    user?.email?.split('@')[0] ??

    'Trader';


  return (

    <div className="space-y-6">

      {/* ==============================
          PAGE HEADER
      ============================== */}

      <PageHeader

        title={`Welcome back, ${displayName}`}

        description="Monitor your portfolio, explore markets and manage your paper trades."

      >

        <button

          type="button"

          disabled={dashboard.isRefreshing}

          onClick={dashboard.refreshDashboard}

          className="flex items-center gap-2 rounded-lg border border-border px-4 py-2 text-sm disabled:opacity-50"

        >

          <RefreshCw

            size={16}

            className={
              dashboard.isRefreshing
                ? 'animate-spin'
                : ''
            }

          />

          Refresh

        </button>


        <Link

          to={ROUTES.MARKET}

          className="flex items-center gap-2 rounded-lg bg-primary/10 px-4 py-2 text-sm font-medium text-primary"

        >

          Explore Markets

          <ArrowUpRight size={16} />

        </Link>

      </PageHeader>


      {/* ==============================
          MARKET SESSION
      ============================== */}

      <div className="flex flex-wrap items-center gap-4 text-xs text-text-secondary">

        <span className={`inline-flex items-center gap-2 rounded-full px-3 py-1.5 ${marketOpen

          ? 'bg-emerald-500/10 text-emerald-400'

          : 'bg-amber-500/10 text-amber-400'

          }`}>

          <span className="h-2 w-2 rounded-full bg-current" />

          {marketSession === 'OPEN'

            ? 'Regular Market Session'

            : marketSession === 'PRE_MARKET'

              ? 'Pre-Market Session'

              : 'Market Closed'}

        </span>


        <span className="flex items-center gap-1.5">

          <Clock size={14} />

          NSE Regular Hours: 09:15 AM – 03:30 PM IST

        </span>

      </div>


      {/* ==============================
          API ERROR WARNING
      ============================== */}

      {dashboard.hasError && (

        <div

          role="alert"

          className="flex items-start gap-3 rounded-lg border border-amber-500/20 bg-amber-500/10 p-4"

        >

          <AlertTriangle

            size={20}

            className="shrink-0 text-amber-400"

          />

          <div>

            <p className="text-sm font-medium text-amber-400">

              Some dashboard data is unavailable

            </p>

            <p className="mt-1 text-xs text-text-secondary">

              One or more account services could not
              be refreshed. Available information
              is still displayed.

            </p>

          </div>

        </div>

      )}


      {/* ==============================
          PORTFOLIO VALUATION WARNING
      ============================== */}

      {dashboard.portfolio?.valuationComplete === false && (

        <div className="flex items-start gap-3 rounded-lg border border-amber-500/20 bg-amber-500/10 p-4">

          <AlertTriangle

            size={20}

            className="shrink-0 text-amber-400"

          />

          <div>

            <p className="text-sm font-medium text-amber-400">

              Portfolio valuation is incomplete

            </p>

            <p className="mt-1 text-xs text-text-secondary">

              Some holdings do not have available
              market prices. Total valuation and
              unrealized P&L may be unavailable.

            </p>

          </div>

        </div>

      )}
      {/* ==============================
    MARKET DATA WARNING
============================== */}

      {marketOpen &&
        (
          dashboard.isMarketDataError ||
          dashboard.isSubscriptionError
        ) && (

          <div
            role="alert"
            className="flex items-start gap-3 rounded-lg border border-amber-500/20 bg-amber-500/10 p-4"
          >

            <AlertTriangle

              size={20}

              className="shrink-0 text-amber-400"

            />

            <div>

              <p className="text-sm font-medium text-amber-400">

                Some live market data is unavailable

              </p>

              <p className="mt-1 text-xs text-text-secondary">

                Portfolio valuation may use available
                REST quotes or previously received
                market prices.

              </p>

            </div>

          </div>

        )}

      {/* ==============================
    SUBSCRIPTION CAPACITY WARNING
============================== */}

      {dashboard.subscriptionCapacityExceeded && (

        <div
          role="alert"
          className="flex items-start gap-3 rounded-lg border border-amber-500/20 bg-amber-500/10 p-4"
        >

          <AlertTriangle

            size={20}

            className="shrink-0 text-amber-400"

          />

          <div>

            <p className="text-sm font-medium text-amber-400">

              Portfolio live capacity reached

            </p>

            <p className="mt-1 text-xs text-text-secondary">

              Live market data requested for{' '}

              {dashboard.selectedSymbolCount}

              {' '}of{' '}

              {dashboard.requestedSymbolCount}

              {' '}portfolio stocks.

              Remaining holdings use available
              backend valuation data.

            </p>

          </div>

        </div>

      )}

      {/* ==============================
    LIVE PORTFOLIO STATUS
============================== */}

      <PortfolioLiveStatus

        portfolio={portfolio}

        marketSession={marketSession}

        isConnected={dashboard.isMarketConnected}

      />


      {/* ==============================
          FINANCIAL STATISTICS
      ============================== */}

      <DashboardStats

        wallet={dashboard.wallet}

        portfolio={dashboard.portfolio}

        isWalletLoading={
          dashboard.isWalletLoading
        }

        isPortfolioLoading={
          dashboard.isPortfolioLoading
        }

      />


      {/* ==============================
          MARKET CHART AND WATCHLIST
      ============================== */}

      <div className="grid items-start gap-6 xl:grid-cols-[minmax(0,1fr)_340px]">

        <div className="min-w-0">

          <ChartPanel />

        </div>


        <div className="min-w-0">

          <Watchlist />

        </div>

      </div>


      {/* ==============================
          MARKET MOVERS AND PERFORMANCE
      ============================== */}

      <div className="grid items-start gap-6 xl:grid-cols-2">

        <MarketMovers />


        <TradingPerformance

          summary={dashboard.tradeSummary}

          openOrderCount={
            dashboard.openOrderCount
          }

          isSummaryLoading={
            dashboard.isTradeSummaryLoading
          }

          isOpenOrdersLoading={
            dashboard.isOpenOrdersLoading
          }

        />

      </div>

      {/* ==============================
    PORTFOLIO ALLOCATION
============================== */}

      <PortfolioAllocation

        portfolio={portfolio}

        isLoading={dashboard.isPortfolioLoading}

      />


      {/* ==============================
          RECENT ORDERS
      ============================== */}

      <Card className="overflow-hidden">

        <div className="flex items-center justify-between gap-4 border-b border-border p-5">

          <div>

            <h2 className="font-semibold">

              Recent Orders

            </h2>

            <p className="mt-1 text-xs text-text-secondary">

              Your latest paper trading orders

            </p>

          </div>


          <Link

            to={ROUTES.ORDERS}

            className="flex items-center gap-1 text-xs text-primary"

          >

            View All

            <ArrowUpRight size={14} />

          </Link>

        </div>


        {dashboard.isOrdersError ? (

          <div className="p-6 text-center text-sm text-red-400">

            Recent orders could not be loaded.

          </div>

        ) : (

          <PaperOrdersTable

            orders={dashboard.recentOrders}

            isLoading={dashboard.isOrdersLoading}

          />

        )}

      </Card>


      {/* ==============================
          RECENT EXECUTED TRADES
      ============================== */}

      <RecentTrades

        trades={dashboard.recentTrades}

        isLoading={dashboard.isTradesLoading}

        isError={dashboard.isTradesError}

      />


      {/* ==============================
          SIMULATION DISCLAIMER
      ============================== */}

      <div className="flex items-center gap-2 text-xs text-text-secondary">

        <ShieldCheck

          size={16}

          className="shrink-0 text-primary"

        />

        TradeX is a paper trading platform.
        All funds, orders and trades are simulated.

      </div>

    </div>

  );
}