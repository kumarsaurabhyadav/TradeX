import { useMemo, useState } from 'react';

import { Link } from 'react-router-dom';

import {
  RefreshCw,
  AlertTriangle,
  ShieldCheck,
  Search,
  ArrowUpRight,
  Clock,
} from 'lucide-react';

import PageHeader from '../../components/common/PageHeader';

import Card from '../../components/ui/Card';

import PortfolioSummary from '../../features/papertrading/PortfolioSummary';

import HoldingsTable from '../../features/papertrading/HoldingsTable';

import {
  usePaperPortfolio,
} from '../../features/papertrading/usePaperPortfolio';

import {
  usePaperWallet,
} from '../../features/papertrading/usePaperTrading';

import {
  formatCurrency,
  isRegularMarketSession,
} from '../../features/papertrading/paperTradingUtils';

import {
  getApiErrorMessage,
} from '../../services/api/apiError';

import {
  ROUTES,
} from '../../constants/routes';


// ==========================================
// SORTING OPTIONS
// ==========================================

const SORT_OPTIONS = [

  { label: 'Stock Name', value: 'SYMBOL' },

  { label: 'Highest Investment', value: 'INVESTED' },

  { label: 'Highest Market Value', value: 'VALUE' },

  { label: 'Highest Profit', value: 'PROFIT' },

  { label: 'Lowest Profit', value: 'LOSS' },

];


// ==========================================
// PORTFOLIO PAGE
// ==========================================

export default function PortfolioPage() {

  const [search, setSearch] = useState('');

  const [sortBy, setSortBy] = useState('SYMBOL');


  const portfolioQuery = usePaperPortfolio();

  const walletQuery = usePaperWallet();


  const portfolio = portfolioQuery.data;

  const wallet = walletQuery.data;

  const marketOpen = isRegularMarketSession();


  const isRefreshing =

    portfolioQuery.isFetching ||

    walletQuery.isFetching;


  // ==========================================
  // SEARCH AND SORT HOLDINGS
  // ==========================================

  const filteredHoldings = useMemo(() => {

    const holdings = portfolio?.holdings ?? [];

    const keyword = search.trim().toUpperCase();


    const result = holdings.filter(holding => {

      return (

        holding.symbol
          ?.toUpperCase()
          .includes(keyword)

        ||

        holding.companyName
          ?.toUpperCase()
          .includes(keyword)

      );
    });


    return result.sort((first, second) => {

      if (sortBy === 'INVESTED') {

        return Number(second.investedValue) -
               Number(first.investedValue);
      }


      if (sortBy === 'VALUE') {

        if (first.currentValue == null) {
          return second.currentValue == null ? 0 : 1;
        }

        if (second.currentValue == null) {
          return -1;
        }

        return Number(second.currentValue) -
               Number(first.currentValue);
      }


      if (
        sortBy === 'PROFIT' ||
        sortBy === 'LOSS'
      ) {

        if (first.unrealizedPnl == null) {
          return second.unrealizedPnl == null ? 0 : 1;
        }

        if (second.unrealizedPnl == null) {
          return -1;
        }

        const difference =
          Number(first.unrealizedPnl) -
          Number(second.unrealizedPnl);

        return sortBy === 'PROFIT'
          ? -difference
          : difference;
      }


      return first.symbol.localeCompare(
        second.symbol
      );

    });

  }, [portfolio, search, sortBy]);


  // ==========================================
  // REFRESH PORTFOLIO
  // ==========================================

  function handleRefresh() {

    portfolioQuery.refetch();

    walletQuery.refetch();
  }


  const calculatedAt = portfolio?.calculatedAt

    ? new Date(
        portfolio.calculatedAt
      ).toLocaleString('en-IN', {

        timeZone: 'Asia/Kolkata',

      })

    : null;


  return (

    <div className="space-y-6">

      <PageHeader

        title="Portfolio"

        description="Monitor your investments, holdings and paper trading performance."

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

          Explore Markets

          <ArrowUpRight size={16} />

        </Link>

      </PageHeader>


      {/* Market and valuation information */}

      <div className="flex flex-wrap items-center gap-4 text-xs text-text-secondary">

        <span className={`rounded-full px-3 py-1 ${
          marketOpen
            ? 'bg-emerald-500/10 text-emerald-400'
            : 'bg-amber-500/10 text-amber-400'
        }`}>

          {marketOpen
            ? 'Regular Market Session'
            : 'Market Closed'}

        </span>


        {calculatedAt && (

          <span className="flex items-center gap-2">

            <Clock size={14} />

            Calculated: {calculatedAt} IST

          </span>

        )}

      </div>


      {/* Portfolio API error */}

      {portfolioQuery.isError && (

        <div

          role="alert"

          className="flex items-start gap-3 rounded-lg border border-red-500/20 bg-red-500/10 p-4"

        >

          <AlertTriangle
            size={20}
            className="shrink-0 text-red-400"
          />

          <div>

            <p className="text-sm font-medium text-red-400">

              Unable to refresh portfolio

            </p>

            <p className="mt-1 text-xs text-text-secondary">

              {getApiErrorMessage(
                portfolioQuery.error
              )}

            </p>

          </div>

        </div>

      )}


      {/* Wallet API error */}

      {walletQuery.isError && (

        <p className="rounded-lg bg-red-500/10 p-4 text-sm text-red-400">

          Wallet balance unavailable. Please refresh.

        </p>

      )}


      {/* Incomplete valuation */}

      {portfolio?.valuationComplete === false && (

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

              Market prices are unavailable for {

                portfolio.unavailableHoldings

              } holding(s). Aggregate valuation and
              unrealized profit or loss are unavailable.

            </p>

          </div>

        </div>

      )}


      {/* Stale quote warning */}

      {portfolio?.containsStaleQuotes && (

        <div className="flex items-start gap-3 rounded-lg border border-amber-500/20 bg-amber-500/10 p-4">

          <Clock
            size={20}
            className="shrink-0 text-amber-400"
          />

          <div>

            <p className="text-sm font-medium text-amber-400">

              Portfolio contains stale market prices

            </p>

            <p className="mt-1 text-xs text-text-secondary">

              Valuation includes last available prices
              for {portfolio.staleHoldings} holding(s).
              Actual market prices may differ.

            </p>

          </div>

        </div>

      )}


      {/* Summary cards */}

      <PortfolioSummary

        portfolio={portfolio}

        wallet={wallet}

        isLoading={portfolioQuery.isPending}

        isWalletLoading={walletQuery.isPending}

      />


      {/* Wallet information */}

      <Card className="flex flex-wrap items-center justify-between gap-4 p-5">

        <div>

          <p className="text-sm text-text-secondary">

            Locked Funds

          </p>

          <p className="mt-2 text-xl font-semibold text-amber-400">

            {formatCurrency(
              wallet?.lockedBalance
            )}

          </p>

        </div>

        <p className="max-w-md text-xs text-text-secondary">

          These funds are reserved for pending orders
          and cannot be used for new purchases until
          released or settled.

        </p>

      </Card>


      {/* Holdings */}

      <Card className="overflow-hidden">

        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-border p-5">

          <div>

            <h2 className="text-lg font-semibold">

              Your Holdings

            </h2>

            <p className="mt-1 text-xs text-text-secondary">

              {filteredHoldings.length} of {

                portfolio?.totalHoldings ?? 0

              } stocks

            </p>

          </div>


          <div className="flex flex-wrap items-center gap-3">

            {/* Search */}

            <div className="relative">

              <Search

                size={16}

                className="absolute left-3 top-1/2 -translate-y-1/2 text-text-secondary"

              />

              <input

                type="search"

                aria-label="Search holdings"

                value={search}

                onChange={event =>
                  setSearch(event.target.value)
                }

                placeholder="Search holdings..."

                className="rounded-lg border border-border bg-background py-2.5 pl-9 pr-4 text-sm outline-none focus:border-primary"

              />

            </div>


            {/* Sorting */}

            <select

              aria-label="Sort holdings"

              value={sortBy}

              onChange={event =>
                setSortBy(event.target.value)
              }

              className="rounded-lg border border-border bg-background px-3 py-2.5 text-sm outline-none focus:border-primary"

            >

              {SORT_OPTIONS.map(option => (

                <option

                  key={option.value}

                  value={option.value}

                >

                  {option.label}

                </option>

              ))}

            </select>

          </div>

        </div>


        {portfolioQuery.isError && !portfolio ? (

          <div className="p-8 text-center text-sm text-text-secondary">

            Holdings could not be loaded.

          </div>

        ) : search.trim() &&
            filteredHoldings.length === 0 &&
            !portfolioQuery.isPending ? (

          <div className="p-8 text-center text-sm text-text-secondary">

            No holdings match your search.

          </div>

        ) : (

          <HoldingsTable

            holdings={filteredHoldings}

            isLoading={portfolioQuery.isPending}

          />

        )}

      </Card>


      {/* Simulation disclaimer */}

      <div className="flex items-center gap-2 text-xs text-text-secondary">

        <ShieldCheck
          size={16}
          className="shrink-0 text-primary"
        />

        All holdings and funds are virtual.
        Market valuations are indicative.

      </div>

    </div>

  );
}