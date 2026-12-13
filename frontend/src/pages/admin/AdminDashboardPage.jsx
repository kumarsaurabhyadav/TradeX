import { useState } from 'react';

import {
  Users,
  UserCheck,
  UserX,
  TrendingUp,
  ChartCandlestick,
  ClipboardList,
  Clock,
  CheckCircle2,
  Wallet,
  LockKeyhole,
  IndianRupee,
  RefreshCw,
  ShieldCheck,
  AlertTriangle,
} from 'lucide-react';

import {
  useAdminDashboard,
  useAdminAnalytics,
  useAdminMarketStatus,
  useAdminSystemHealth,
} from '../../features/admin/useAdminData';

import {
  formatAdminNumber,
  formatAdminCurrency,
  formatAdminCompactCurrency,
  formatAdminDateTime,
} from '../../features/admin/adminUtils';

import AdminStatCard from '../../features/admin/components/AdminStatCard';

import AdminActivityChart from '../../features/admin/components/AdminActivityChart';

import AdminMarketStatus from '../../features/admin/components/AdminMarketStatus';

import AdminSystemHealth from '../../features/admin/components/AdminSystemHealth';

export default function AdminDashboardPage() {
  const [analyticsDays, setAnalyticsDays] =
    useState(7);

  const dashboardQuery = useAdminDashboard();

  const analyticsQuery =
    useAdminAnalytics(analyticsDays);

  const marketQuery = useAdminMarketStatus();

  const systemQuery = useAdminSystemHealth();

  const dashboard = dashboardQuery.data;

  const users = dashboard?.users;

  const stocks = dashboard?.stocks;

  const orders = dashboard?.orders;

  const trades = dashboard?.trades;

  const wallets = dashboard?.wallets;

  const queries = [
    dashboardQuery,
    analyticsQuery,
    marketQuery,
    systemQuery,
  ];

  const isRefreshing = queries.some(
    (query) => query.isFetching
  );

  const hasError = queries.some(
    (query) => query.isError
  );

  async function refreshDashboard() {
    await Promise.allSettled(
      queries.map((query) => query.refetch())
    );
  }

  const platformStats = [
    {
      title: 'Total Users',
      value: formatAdminNumber(users?.totalUsers),
      description: 'All registered platform accounts',
      icon: Users,
      color: 'blue',
    },
    {
      title: 'Active Traders',
      value: formatAdminNumber(users?.activeTraders),
      description: 'Active trader accounts',
      icon: UserCheck,
      color: 'green',
    },
    {
      title: 'Suspended Traders',
      value: formatAdminNumber(users?.suspendedTraders),
      description: 'Restricted trader accounts',
      icon: UserX,
      color: 'red',
    },
    {
      title: 'New Traders Today',
      value: formatAdminNumber(users?.newTradersToday),
      description: 'Registrations since midnight IST',
      icon: TrendingUp,
      color: 'purple',
    },
    {
      title: 'Market Instruments',
      value: formatAdminNumber(stocks?.marketInstruments),
      description: 'Registered Angel One instruments',
      icon: ChartCandlestick,
      color: 'blue',
    },
    {
      title: 'Total Orders',
      value: formatAdminNumber(orders?.totalOrders),
      description: 'All paper trading orders',
      icon: ClipboardList,
      color: 'purple',
    },
    {
      title: 'Open Orders',
      value: formatAdminNumber(orders?.openOrders),
      description: 'Orders awaiting execution',
      icon: Clock,
      color: 'amber',
    },
    {
      title: 'Executed Trades',
      value: formatAdminNumber(trades?.totalTrades),
      description: 'Successfully executed paper trades',
      icon: CheckCircle2,
      color: 'green',
    },
  ];

  const financialStats = [
    {
      title: 'Total Virtual Funds',
      value: formatAdminCompactCurrency(
        wallets?.totalWalletBalance
      ),
      description: 'Available and locked wallet funds',
      icon: Wallet,
      color: 'green',
    },
    {
      title: 'Available Funds',
      value: formatAdminCompactCurrency(
        wallets?.totalAvailableBalance
      ),
      description: 'Available virtual wallet balance',
      icon: IndianRupee,
      color: 'blue',
    },
    {
      title: 'Locked Funds',
      value: formatAdminCompactCurrency(
        wallets?.totalLockedBalance
      ),
      description: 'Reserved virtual wallet funds',
      icon: LockKeyhole,
      color: 'amber',
    },
    {
      title: 'Total Trading Value',
      value: formatAdminCompactCurrency(
        trades?.totalTradeValue
      ),
      description: 'Lifetime executed paper trade value',
      icon: TrendingUp,
      color: 'purple',
    },
  ];

  const orderBreakdown = [
    ['Pending', orders?.pendingOrders],
    ['Open', orders?.openOrders],
    ['Filled', orders?.filledOrders],
    ['Cancelled', orders?.cancelledOrders],
    ['Rejected', orders?.rejectedOrders],
  ];

  const stockBreakdown = [
    ['Total stocks', stocks?.totalStocks],
    ['Active', stocks?.activeStocks],
    ['Inactive', stocks?.inactiveStocks],
    ['Halted', stocks?.haltedStocks],
    ['Delisted', stocks?.delistedStocks],
  ];

  return (
    <div className="space-y-6">

      {/* PAGE HEADER */}

      <div className="flex flex-wrap items-center justify-between gap-4">

        <div>

          <div className="flex items-center gap-2">

            <ShieldCheck
              size={24}
              className="text-primary"
            />

            <h1 className="text-2xl font-bold tracking-tight">
              Admin Dashboard
            </h1>

          </div>

          <p className="mt-2 text-sm text-text-secondary">
            Monitor and manage the TradeX paper trading platform.
          </p>

        </div>

        <button
          type="button"
          onClick={refreshDashboard}
          disabled={isRefreshing}
          className="flex items-center gap-2 rounded-lg border border-border bg-surface px-4 py-2.5 text-sm font-medium hover:bg-surface-hover disabled:opacity-50"
        >

          <RefreshCw
            size={16}
            className={
              isRefreshing ? 'animate-spin' : ''
            }
          />

          {isRefreshing ? 'Refreshing...' : 'Refresh'}

        </button>

      </div>

      {/* SIMULATION NOTICE */}

      <div className="flex items-center gap-3 rounded-xl border border-primary/20 bg-primary/5 p-4">

        <ShieldCheck
          size={20}
          className="shrink-0 text-primary"
        />

        <div>

          <p className="text-sm font-medium">
            Paper Trading Environment
          </p>

          <p className="mt-1 text-xs text-text-secondary">
            All balances and executed trades are virtual.
            No real-money transactions are performed.
          </p>

        </div>

      </div>

      {/* PARTIAL API FAILURE */}

      {hasError && (

        <div
          role="alert"
          className="flex items-center gap-3 rounded-lg border border-amber-500/20 bg-amber-500/5 p-4 text-sm text-amber-400"
        >

          <AlertTriangle
            size={18}
            className="shrink-0"
          />

          Some dashboard information could not be loaded.
          Refresh to try again.

        </div>

      )}

      {/* PLATFORM STATISTICS */}

      <section>

        <h2 className="mb-4 text-lg font-semibold">
          Platform Overview
        </h2>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">

          {platformStats.map((stat) => (

            <AdminStatCard
              key={stat.title}
              {...stat}
              isLoading={dashboardQuery.isLoading}
              isError={dashboardQuery.isError}
            />

          ))}

        </div>

      </section>

      {/* FINANCIAL STATISTICS */}

      <section>

        <h2 className="mb-4 text-lg font-semibold">
          Financial Overview
        </h2>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">

          {financialStats.map((stat) => (

            <AdminStatCard
              key={stat.title}
              {...stat}
              isLoading={dashboardQuery.isLoading}
              isError={dashboardQuery.isError}
            />

          ))}

        </div>

      </section>

      {/* PLATFORM ANALYTICS */}

      <AdminActivityChart
        data={analyticsQuery.data}
        days={analyticsDays}
        onDaysChange={setAnalyticsDays}
        isLoading={analyticsQuery.isLoading}
        isError={analyticsQuery.isError}
      />

      {/* ORDER AND STOCK BREAKDOWN */}

      <div className="grid grid-cols-1 gap-4 xl:grid-cols-2">

        {[
          ['Order Distribution', orderBreakdown],
          ['Stock Distribution', stockBreakdown],
        ].map(([title, items]) => (

          <section
            key={title}
            className="rounded-xl border border-border bg-surface p-5"
          >

            <h2 className="font-semibold">
              {title}
            </h2>

            <div className="mt-4 divide-y divide-border">

              {items.map(([label, value]) => (

                <div
                  key={label}
                  className="flex items-center justify-between py-3 text-sm"
                >

                  <span className="text-text-secondary">
                    {label}
                  </span>

                  <span className="font-semibold">
                    {dashboardQuery.isError
                      ? '—'
                      : formatAdminNumber(value)}
                  </span>

                </div>

              ))}

            </div>

          </section>

        ))}

      </div>

      {/* MARKET AND SYSTEM MONITORING */}

      <div className="grid grid-cols-1 gap-4 xl:grid-cols-2">

        <AdminMarketStatus
          data={marketQuery.data}
          isLoading={marketQuery.isLoading}
          isError={marketQuery.isError}
        />

        <AdminSystemHealth
          data={systemQuery.data}
          isLoading={systemQuery.isLoading}
          isError={systemQuery.isError}
        />

      </div>

      {/* TODAY'S ACTIVITY */}

      <section className="rounded-xl border border-border bg-surface p-5">

        <h2 className="font-semibold">
          Today's Activity
        </h2>

        <div className="mt-4 grid grid-cols-1 gap-5 sm:grid-cols-3">

          <div>

            <p className="text-xs text-text-muted">
              Orders Today
            </p>

            <p className="mt-2 text-xl font-semibold">
              {formatAdminNumber(orders?.ordersToday)}
            </p>

          </div>

          <div>

            <p className="text-xs text-text-muted">
              Trades Today
            </p>

            <p className="mt-2 text-xl font-semibold">
              {formatAdminNumber(trades?.tradesToday)}
            </p>

          </div>

          <div>

            <p className="text-xs text-text-muted">
              Trading Value Today
            </p>

            <p className="mt-2 text-xl font-semibold">
              {formatAdminCurrency(trades?.todayTradeValue)}
            </p>

          </div>

        </div>

      </section>

      <p className="text-right text-xs text-text-muted">

        Dashboard generated at:{' '}
        {formatAdminDateTime(dashboard?.generatedAt)}

      </p>

    </div>
  );
}