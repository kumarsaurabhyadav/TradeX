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

import PortfolioLiveStatus from '../../features/papertrading/PortfolioLiveStatus';

import PortfolioAllocation from '../../features/papertrading/PortfolioAllocation';

import {
  useLivePaperPortfolio,
} from '../../features/papertrading/useLivePaperPortfolio';

import {
  usePaperWallet,
} from '../../features/papertrading/usePaperTrading';

import {
  formatCurrency,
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
// TIMESTAMP FORMATTING
// ==========================================

function formatTimestamp(value) {

  if (!value) {
    return null;
  }

  const timestamp = new Date(value);

  if (!Number.isFinite(timestamp.getTime())) {
    return null;
  }

  return timestamp.toLocaleString('en-IN', {

    timeZone: 'Asia/Kolkata',

  });
}


// ==========================================
// SAFE NUMBER COMPARISON
// ==========================================

function compareNumbers(
  first,
  second,
  descending = true
) {

  const a =
    first == null || first === ''
      ? NaN
      : Number(first);

  const b =
    second == null || second === ''
      ? NaN
      : Number(second);

  const validA = Number.isFinite(a);

  const validB = Number.isFinite(b);

  // Unavailable values remain at the bottom.

  if (!validA && !validB) {
    return 0;
  }

  if (!validA) {
    return 1;
  }

  if (!validB) {
    return -1;
  }

  return descending
    ? b - a
    : a - b;
}


// ==========================================
// PORTFOLIO PAGE
// ==========================================

export default function PortfolioPage() {

  // ==========================================
  // LOCAL STATE
  // ==========================================

  const [search, setSearch] = useState('');

  const [sortBy, setSortBy] = useState('SYMBOL');


  // ==========================================
  // PORTFOLIO AND WALLET QUERIES
  // ==========================================

  const portfolioQuery = useLivePaperPortfolio();

  const walletQuery = usePaperWallet();

  const portfolio = portfolioQuery.data;

  const wallet = walletQuery.data;


  // ==========================================
  // MARKET SESSION
  // ==========================================

  const marketOpen = portfolioQuery.isMarketOpen;

  const marketSession = portfolioQuery.marketSession;

  const marketSessionLabel =

    marketSession === 'OPEN'

      ? 'Regular Market Session'

      : marketSession === 'PRE_MARKET'

        ? 'Pre-Market Session'

        : 'Market Closed';


  // ==========================================
  // REFRESH STATE
  // ==========================================

  const isRefreshing =

    portfolioQuery.isFetching ||

    walletQuery.isFetching;


  // ==========================================
  // SEARCH AND SORT HOLDINGS
  // ==========================================

  const filteredHoldings = useMemo(() => {

    const holdings = portfolio?.holdings ?? [];

    const keyword = search.trim().toUpperCase();


    // Filter holdings by symbol or company name.

    const result = holdings.filter((holding) => {

      const symbol = String(
        holding.symbol ?? ''
      ).toUpperCase();

      const companyName = String(
        holding.companyName ?? ''
      ).toUpperCase();

      return (

        symbol.includes(keyword) ||

        companyName.includes(keyword)

      );

    });


    // Sort filtered holdings.

    return result.sort((first, second) => {

      switch (sortBy) {

        case 'INVESTED':

          return compareNumbers(

            first.investedValue,

            second.investedValue

          );


        case 'VALUE':

          return compareNumbers(

            first.currentValue,

            second.currentValue

          );


        case 'PROFIT':

          return compareNumbers(

            first.unrealizedPnl,

            second.unrealizedPnl

          );


        case 'LOSS':

          return compareNumbers(

            first.unrealizedPnl,

            second.unrealizedPnl,

            false

          );


        case 'SYMBOL':
          return String(

            first.symbol ?? ''

          ).localeCompare(

            String(second.symbol ?? '')

          );

        default:

          return String(

            first.symbol ?? ''

          ).localeCompare(

            String(second.symbol ?? '')

          );

      }

    });

  }, [
    portfolio?.holdings,
    search,
    sortBy,
  ]);


  // ==========================================
  // REFRESH PORTFOLIO AND WALLET
  // ==========================================

  async function handleRefresh() {

    if (isRefreshing) {
      return;
    }

    await Promise.allSettled([

      portfolioQuery.refetch(),

      walletQuery.refetch(),

    ]);

  }


  // ==========================================
  // VALUATION TIMESTAMPS
  // ==========================================

  const calculatedAt = formatTimestamp(

    portfolio?.calculatedAt

  );

  const liveCalculatedAt = formatTimestamp(

    portfolio?.clientCalculatedAt

  );


  // ==========================================
  // RENDER PORTFOLIO PAGE
  // ==========================================

  return (

    <div className="space-y-6">

      {/* =====================================
          PAGE HEADER
      ====================================== */}

      <PageHeader

        title="Portfolio"

        description="Monitor your investments, holdings and paper trading performance."

      >

        <button

          type="button"

          disabled={isRefreshing}

          onClick={handleRefresh}

          className="flex items-center gap-2 rounded-lg border border-border px-4 py-2 text-sm transition-colors hover:bg-surface-hover disabled:cursor-not-allowed disabled:opacity-50"

        >

          <RefreshCw

            size={16}

            className={
              isRefreshing
                ? 'animate-spin'
                : ''
            }

          />

          {isRefreshing
            ? 'Refreshing...'
            : 'Refresh'}

        </button>


        <Link

          to={ROUTES.MARKET}

          className="flex items-center gap-2 rounded-lg bg-primary/10 px-4 py-2 text-sm font-medium text-primary"

        >

          Explore Markets

          <ArrowUpRight size={16} />

        </Link>

      </PageHeader>


      {/* =====================================
          MARKET AND VALUATION INFORMATION
      ====================================== */}

      <div className="flex flex-wrap items-center gap-4 text-xs text-text-secondary">

        {/* Market session badge */}

        <span
          className={`rounded-full px-3 py-1 ${marketOpen
            ? 'bg-emerald-500/10 text-emerald-400'
            : 'bg-amber-500/10 text-amber-400'
            }`}
        >

          {marketSessionLabel}

        </span>


        {/* Backend portfolio snapshot timestamp */}

        {calculatedAt && (

          <span className="flex items-center gap-2">

            <Clock size={14} />

            Snapshot: {calculatedAt} IST

          </span>

        )}


        {/* Frontend live valuation timestamp */}

        {portfolio?.hasLiveValuation &&
          liveCalculatedAt && (

            <span className="flex items-center gap-2 text-emerald-400">

              <Clock size={14} />

              Valuation calculated: {liveCalculatedAt} IST

            </span>

          )}

      </div>


      {/* =====================================
          PORTFOLIO API ERROR
      ====================================== */}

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

            {portfolio && (

              <p className="mt-2 text-xs text-text-secondary">

                Showing holdings from the last
                available portfolio snapshot.

              </p>

            )}

          </div>

        </div>

      )}


      {/* =====================================
          WALLET API ERROR
      ====================================== */}

      {walletQuery.isError && (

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

              Unable to refresh wallet

            </p>

            <p className="mt-1 text-xs text-text-secondary">

              {wallet
                ? 'Showing the last available wallet balance. Please refresh.'
                : 'Wallet balance unavailable. Please refresh.'}

            </p>

          </div>

        </div>

      )}


      {/* =====================================
          MARKET DATA API ERROR
      ====================================== */}

      {marketOpen &&
        portfolioQuery.isMarketDataError && (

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

                Market data temporarily unavailable

              </p>

              <p className="mt-1 text-xs text-text-secondary">

                Market quotes could not be refreshed.
                Portfolio valuation may use the latest
                available market data.

              </p>

            </div>

          </div>

        )}

      {/* =====================================
    SUBSCRIPTION CAPACITY WARNING
====================================== */}

      {portfolioQuery.subscriptionCapacityExceeded && (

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
              Live market data capacity reached
            </p>

            <p className="mt-1 text-xs text-text-secondary">

              Live market data has been requested for{' '}

              {portfolioQuery.selectedSymbolCount ?? 0}

              {' '}of{' '}

              {portfolioQuery.requestedSymbolCount ?? 0}

              {' '}portfolio stocks. Remaining stocks use
              available backend valuation data.

            </p>

            {portfolioQuery.overflowSymbols?.length > 0 && (

              <p className="mt-2 break-words text-xs text-text-secondary">

                Stocks outside live capacity:{' '}

                {portfolioQuery.overflowSymbols.join(', ')}

              </p>

            )}

          </div>

        </div>

      )}

      {/* =====================================
    MARKET SUBSCRIPTION ERROR
====================================== */}

      {marketOpen &&
        portfolioQuery.isSubscriptionError && (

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

                Some live subscriptions are unavailable

              </p>

              <p className="mt-1 text-xs text-text-secondary">

                TradeX may use available REST quotes or
                cached portfolio prices until live market
                subscriptions recover.

              </p>

            </div>

          </div>

        )}


      {/* =====================================
          INCOMPLETE VALUATION WARNING
      ====================================== */}

      {portfolio?.valuationComplete === false && (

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

              Portfolio valuation is incomplete

            </p>

            <p className="mt-1 text-xs text-text-secondary">

              Market prices are unavailable for {

                portfolio.unavailableHoldings ?? 0

              } holding(s). Aggregate valuation and
              unrealized profit or loss are unavailable.

            </p>

          </div>

        </div>

      )}


      {/* =====================================
          STALE MARKET PRICE WARNING
      ====================================== */}

      {marketOpen &&
        portfolio?.containsStaleQuotes && (

          <div

            role="alert"

            className="flex items-start gap-3 rounded-lg border border-amber-500/20 bg-amber-500/10 p-4"

          >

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
                for {portfolio.staleHoldings ?? 0} holding(s).
                Actual market prices may differ.

              </p>

            </div>

          </div>

        )}


      {/* =====================================
          LIVE PORTFOLIO STATUS
      ====================================== */}

      <PortfolioLiveStatus

        portfolio={portfolio}

        marketSession={marketSession}

        isConnected={portfolioQuery.isConnected}

      />


      {/* =====================================
          PORTFOLIO SUMMARY CARDS
      ====================================== */}

      <PortfolioSummary

        portfolio={portfolio}

        wallet={wallet}

        isLoading={portfolioQuery.isPending}

        isWalletLoading={walletQuery.isPending}

      />

      {/* =====================================
          PORTFOLIO ALLOCATION ANALYTICS
        ====================================== */}

      <PortfolioAllocation

        portfolio={portfolio}

        isLoading={portfolioQuery.isPending}

      />


      {/* =====================================
          LOCKED WALLET FUNDS
      ====================================== */}

      <Card className="flex flex-wrap items-center justify-between gap-4 p-5">

        <div>

          <p className="text-sm text-text-secondary">

            Locked Funds

          </p>

          {walletQuery.isPending ? (

            <div className="mt-2 h-7 w-32 animate-pulse rounded bg-background" />

          ) : (

            <p className="mt-2 text-xl font-semibold tabular-nums text-amber-400">

              {wallet?.lockedBalance == null

                ? '—'

                : formatCurrency(
                  wallet.lockedBalance
                )}

            </p>

          )}

        </div>

        <p className="max-w-md text-xs text-text-secondary">

          These funds are reserved for pending orders
          and cannot be used for new purchases until
          released or settled.

        </p>

      </Card>


      {/* =====================================
          PORTFOLIO HOLDINGS
      ====================================== */}

      <Card className="overflow-hidden">

        {/* Holdings header */}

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


          {/* Search and sorting controls */}

          <div className="flex flex-wrap items-center gap-3">

            {/* Search holdings */}

            <div className="relative">

              <Search

                size={16}

                className="absolute left-3 top-1/2 -translate-y-1/2 text-text-secondary"

              />

              <input

                type="search"

                aria-label="Search holdings"

                value={search}

                onChange={(event) =>
                  setSearch(event.target.value)
                }

                placeholder="Search holdings..."

                className="rounded-lg border border-border bg-background py-2.5 pl-9 pr-4 text-sm outline-none focus:border-primary"

              />

            </div>


            {/* Sort holdings */}

            <select

              aria-label="Sort holdings"

              value={sortBy}

              onChange={(event) =>
                setSortBy(event.target.value)
              }

              className="rounded-lg border border-border bg-background px-3 py-2.5 text-sm outline-none focus:border-primary"

            >

              {SORT_OPTIONS.map((option) => (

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


        {/* =====================================
            HOLDINGS ERROR STATE
        ====================================== */}

        {portfolioQuery.isError && !portfolio ? (

          <div className="space-y-3 p-8 text-center">

            <AlertTriangle

              size={28}

              className="mx-auto text-amber-400"

            />

            <p className="text-sm text-text-secondary">

              Holdings could not be loaded.

            </p>

            <button

              type="button"

              disabled={isRefreshing}

              onClick={handleRefresh}

              className="rounded-lg bg-primary/10 px-4 py-2 text-sm font-medium text-primary disabled:opacity-50"

            >

              Try Again

            </button>

          </div>


          /* =====================================
             EMPTY SEARCH RESULTS
          ====================================== */

        ) : search.trim() &&
          filteredHoldings.length === 0 &&
          !portfolioQuery.isPending ? (

          <div className="space-y-3 p-8 text-center">

            <Search

              size={28}

              className="mx-auto text-text-secondary"

            />

            <p className="text-sm text-text-secondary">

              No holdings match your search.

            </p>

            <button

              type="button"

              onClick={() => setSearch('')}

              className="text-sm font-medium text-primary hover:underline"

            >

              Clear Search

            </button>

          </div>


          /* =====================================
             HOLDINGS TABLE
          ====================================== */

        ) : (

          <HoldingsTable

            holdings={filteredHoldings}

            isLoading={portfolioQuery.isPending}

          />

        )}

      </Card>


      {/* =====================================
          PAPER TRADING DISCLAIMER
      ====================================== */}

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