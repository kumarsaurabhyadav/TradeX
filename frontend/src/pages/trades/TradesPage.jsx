import { useState } from 'react';

import { Link } from 'react-router-dom';

import {

  RefreshCw,

  ChevronLeft,

  ChevronRight,

  ArrowUpRight,

  AlertTriangle,

  ShieldCheck,

} from 'lucide-react';

import PageHeader from '../../components/common/PageHeader';

import Card from '../../components/ui/Card';

import TradeSummary from '../../features/papertrading/TradeSummary';

import PaperTradesTable from '../../features/papertrading/PaperTradesTable';

import {

  usePaperTrades,

  usePaperTradeSummary,

} from '../../features/papertrading/usePaperTrading';

import {

  TRADE_FILTERS,

} from '../../features/papertrading/paperTradeUtils';

import {

  getApiErrorMessage,

} from '../../services/api/apiError';

import {
  ROUTES,
} from '../../constants/routes';


// ==========================================
// CONFIGURATION
// ==========================================

const PAGE_SIZE = 20;


// ==========================================
// TRADES PAGE
// ==========================================

export default function TradesPage() {

  const [side, setSide] = useState('');

  const [page, setPage] = useState(0);


  // Trade history.

  const tradesQuery = usePaperTrades({

    page,

    size: PAGE_SIZE,

    side: side || undefined,

  });


  // Account-wide trade summary.

  const summaryQuery =
    usePaperTradeSummary();


  const trades =
    tradesQuery.data?.content ?? [];


  const totalPages =

    tradesQuery.data?.totalPages ??

    tradesQuery.data?.page?.totalPages ??

    0;


  const totalElements =

    tradesQuery.data?.totalElements ??

    tradesQuery.data?.page?.totalElements ??

    0;


  const isRefreshing =

    tradesQuery.isFetching ||

    summaryQuery.isFetching;


  // ==========================================
  // FILTER HANDLER
  // ==========================================

  function handleFilterChange(value) {

    setSide(value);

    setPage(0);
  }


  // ==========================================
  // REFRESH HANDLER
  // ==========================================

  function handleRefresh() {

    tradesQuery.refetch();

    summaryQuery.refetch();
  }


  // ==========================================
  // PAGINATION
  // ==========================================

  function handlePreviousPage() {

    setPage(current =>
      Math.max(0, current - 1)
    );
  }


  function handleNextPage() {

    if (page + 1 < totalPages) {

      setPage(current => current + 1);
    }
  }


  return (

    <div className="space-y-6">

      {/* Page header */}

      <PageHeader

        title="Trade History"

        description="Review executed trades and analyze your paper trading performance."

      >

        <button

          type="button"

          disabled={isRefreshing}

          onClick={handleRefresh}

          className="flex items-center gap-2 rounded-lg border border-border px-4 py-2 text-sm disabled:opacity-50"

        >

          <RefreshCw

            size={16}

            className={
              isRefreshing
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

          New Trade

          <ArrowUpRight size={16} />

        </Link>

      </PageHeader>


      {/* Summary error */}

      {summaryQuery.isError && (

        <div

          role="alert"

          className="flex items-center gap-3 rounded-lg bg-red-500/10 p-4 text-sm text-red-400"

        >

          <AlertTriangle size={18} />

          Trade summary could not be refreshed.

        </div>

      )}


      {/* Summary cards */}

      <TradeSummary

        summary={summaryQuery.data}

        isLoading={summaryQuery.isPending}

      />


      {/* Trade history */}

      <Card className="overflow-hidden">

        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-border p-5">

          <div>

            <h2 className="font-semibold">

              Executed Trades

            </h2>

            <p className="mt-1 text-xs text-text-secondary">

              Your completed BUY and SELL transactions

            </p>

          </div>


          {/* Side filters */}

          <div className="flex flex-wrap gap-2">

            {TRADE_FILTERS.map(filter => (

              <button

                key={filter.label}

                type="button"

                aria-pressed={
                  side === filter.value
                }

                onClick={() =>
                  handleFilterChange(filter.value)
                }

                className={`rounded-lg px-4 py-2 text-sm transition-colors ${

                  side === filter.value

                    ? 'bg-primary/10 font-medium text-primary'

                    : 'text-text-secondary hover:bg-background'

                }`}

              >

                {filter.label}

              </button>

            ))}

          </div>

        </div>


        {/* Trades table */}

        {tradesQuery.isError ? (

          <div className="space-y-3 p-6">

            <p className="text-sm text-red-400">

              {getApiErrorMessage(
                tradesQuery.error
              )}

            </p>

            <button

              type="button"

              onClick={handleRefresh}

              className="text-sm text-primary"

            >

              Try Again

            </button>

          </div>

        ) : (

          <PaperTradesTable

            trades={trades}

            isLoading={tradesQuery.isPending}

          />

        )}


        {/* Pagination */}

        <div className="flex flex-wrap items-center justify-between gap-4 border-t border-border p-4">

          <p className="text-xs text-text-secondary">

            {tradesQuery.isPending

              ? 'Loading trades...'

              : totalElements === 0

                ? 'No matching trades'

                : trades.length === 0

                  ? `${totalElements} matching trades`

                  : `Showing ${page * PAGE_SIZE + 1}–${page * PAGE_SIZE + trades.length} of ${totalElements} trades`

            }

          </p>


          <div className="flex items-center gap-3">

            <button

              type="button"

              aria-label="Previous page"

              disabled={
                page === 0 ||
                tradesQuery.isFetching
              }

              onClick={handlePreviousPage}

              className="rounded-lg border border-border p-2 disabled:opacity-40"

            >

              <ChevronLeft size={16} />

            </button>


            <span className="text-xs text-text-secondary">

              Page {totalPages === 0 ? 0 : page + 1}

              {' of '}

              {totalPages}

            </span>


            <button

              type="button"

              aria-label="Next page"

              disabled={
                page + 1 >= totalPages ||
                tradesQuery.isFetching
              }

              onClick={handleNextPage}

              className="rounded-lg border border-border p-2 disabled:opacity-40"

            >

              <ChevronRight size={16} />

            </button>

          </div>

        </div>

      </Card>


      {/* Simulation disclaimer */}

      <div className="flex items-center gap-2 text-xs text-text-secondary">

        <ShieldCheck

          size={16}

          className="shrink-0 text-primary"

        />

        All trades are simulated using virtual funds.
        No real stock exchange transactions are placed.

      </div>

    </div>

  );
}