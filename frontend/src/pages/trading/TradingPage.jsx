import { Link, useParams } from 'react-router-dom';

import {
  ArrowLeft,
  RefreshCw,
  Activity,
  Radio,
} from 'lucide-react';

import PageHeader from '../../components/common/PageHeader';
import Card from '../../components/ui/Card';

import {
  useLiveMarketPrice,
} from '../../features/marketdata/useLiveMarketPrice';

import {
  useMarketQuote,
} from '../../features/marketdata/useMarketData';

import {
  getMarketSession,
} from '../../features/marketdata/marketSessionUtils';

import PaperOrderForm from '../../features/papertrading/PaperOrderForm';

import {
  formatCurrency,
} from '../../features/papertrading/paperTradingUtils';

import {
  getApiErrorMessage,
} from '../../services/api/apiError';

import { ROUTES } from '../../constants/routes';

import ChartPanel from '../../features/trading/ChartPanel';

import RecentPaperOrders from '../../features/papertrading/RecentPaperOrders';


export default function TradingPage() {

  const { symbol: routeSymbol } = useParams();

  const symbol = routeSymbol
    ?.trim()
    .toUpperCase()
    .replace(/-EQ$/, '');

  const validSymbol =
    /^[A-Z0-9&-]{1,20}$/.test(symbol ?? '');

  const activeSymbol =
    validSymbol ? symbol : '';

  const liveMarket =
    useLiveMarketPrice(activeSymbol);

  const quoteQuery =
    useMarketQuote(activeSymbol);

  const {
    instrument,
    quote,
    tick,
    price: marketPrice,
    source,
    isFreshTick,
    isConnected,
    isLoading,
    changePercent,
    error,
  } = liveMarket;

  const marketSession = getMarketSession();

  const marketOpen =
    marketSession === 'OPEN';

  const isLive =
    marketOpen &&
    isConnected &&
    isFreshTick &&
    source === 'WEBSOCKET';

  const fetchedAt = Date.parse(
    quote?.fetchedAt ?? ''
  );

  const quoteAge = Date.now() - fetchedAt;

  const restQuoteFresh =
    Boolean(quote) &&
    quote.stale === false &&
    !quoteQuery.isError &&
    Number.isFinite(fetchedAt) &&
    quoteAge >= 0 &&
    quoteAge <= 15000;

  const validPrice =
    marketPrice != null &&
    Number.isFinite(Number(marketPrice)) &&
    Number(marketPrice) > 0;

  const quoteStale =
    !marketOpen ||
    !validPrice ||
    (
      source === 'WEBSOCKET'
        ? !isFreshTick
        : !restQuoteFresh
    );

  const updatedAt =
    source === 'WEBSOCKET'
      ? Date.parse(tick?.exchangeTimestamp ?? '')
      : fetchedAt;

  const sourceLabel =
    isLive
      ? 'Live WebSocket'
      : source === 'REST'
        ? restQuoteFresh
          ? 'REST Quote'
          : 'Cached REST Quote'
        : source === 'WEBSOCKET'
          ? 'Last Received Tick'
          : 'Unavailable';

  if (!validSymbol) {
    return (
      <Card className="space-y-4 p-6">

        <h2 className="text-lg font-semibold">
          Invalid stock symbol
        </h2>

        <Link
          to={ROUTES.MARKET}
          className="text-primary"
        >
          Return to Markets
        </Link>

      </Card>
    );
  }

  return (
    <div className="space-y-6">

      <Link
        to={ROUTES.MARKET}
        className="inline-flex items-center gap-2 text-sm text-text-secondary hover:text-primary"
      >
        <ArrowLeft size={16} />
        Back to Markets
      </Link>

      <PageHeader
        title={`${symbol} Trading Terminal`}
        description={
          instrument?.name ??
          instrument?.companyName ??
          'NSE Equity · Paper Trading'
        }
      >

        <div
          className={`rounded-full px-3 py-1 text-xs ${
            marketOpen
              ? 'bg-emerald-500/10 text-emerald-400'
              : 'bg-amber-500/10 text-amber-400'
          }`}
        >
          {marketOpen
            ? 'Regular Session'
            : marketSession === 'PRE_MARKET'
              ? 'Pre-Market'
              : 'Market Closed'}
        </div>

      </PageHeader>

      <div className="grid items-start gap-6 xl:grid-cols-[minmax(0,1fr)_360px]">

        <div className="min-w-0 space-y-6">

          <Card className="space-y-5 p-5">

            <div className="flex items-center justify-between gap-4">

              <div>

                <div className="flex items-center gap-2">

                  <p className="text-sm text-text-secondary">
                    Last Traded Price
                  </p>

                  {isLive && (
                    <span className="flex items-center gap-1 rounded-full bg-emerald-500/10 px-2 py-1 text-xs text-emerald-400">

                      <Radio
                        size={12}
                        className="animate-pulse"
                      />

                      LIVE

                    </span>
                  )}

                </div>

                <h2 className="mt-2 text-3xl font-bold tabular-nums">

                  {isLoading && !validPrice
                    ? 'Loading...'
                    : formatCurrency(marketPrice)}

                </h2>

                {changePercent != null && (

                  <p
                    className={`mt-2 text-sm font-medium ${
                      changePercent > 0
                        ? 'text-emerald-400'
                        : changePercent < 0
                          ? 'text-red-400'
                          : 'text-text-secondary'
                    }`}
                  >

                    {changePercent > 0 ? '+' : ''}
                    {Number(changePercent).toFixed(2)}%

                  </p>

                )}

              </div>

              <button
                type="button"
                disabled={quoteQuery.isFetching}
                onClick={() => quoteQuery.refetch()}
                className="flex items-center gap-2 rounded-lg border border-border px-3 py-2 text-sm disabled:opacity-50"
              >

                <RefreshCw
                  size={15}
                  className={
                    quoteQuery.isFetching
                      ? 'animate-spin'
                      : ''
                  }
                />

                Refresh

              </button>

            </div>

            {/* Session OHLC from REST quote */}

            <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">

              {[
                ['Open', quote?.open],
                ['High', quote?.high],
                ['Low', quote?.low],
                ['Previous Close', quote?.close],
              ].map(([label, value]) => (

                <div
                  key={label}
                  className="rounded-lg border border-border bg-background p-3"
                >

                  <p className="text-xs text-text-secondary">
                    {label}
                  </p>

                  <p className="mt-2 font-medium">
                    {formatCurrency(value)}
                  </p>

                </div>

              ))}

            </div>

            {/* Market data source */}

            <div className="flex flex-wrap items-center gap-3 text-xs text-text-secondary">

              <Activity
                size={15}
                className="text-primary"
              />

              <span>Angel One · NSE</span>

              <span
                className={
                  isLive
                    ? 'text-emerald-400'
                    : 'text-amber-400'
                }
              >
                {sourceLabel}
              </span>

              {Number.isFinite(updatedAt) && (

                <span>

                  Updated: {
                    new Date(updatedAt)
                      .toLocaleTimeString('en-IN', {
                        timeZone: 'Asia/Kolkata',
                      })
                  } IST

                </span>

              )}

            </div>

            {/* Connection and freshness warning */}

            {marketOpen && !isLive && (

              <div className="rounded-lg border border-amber-500/20 bg-amber-500/5 p-3 text-xs text-amber-400">

                {quoteStale
                  ? 'Fresh market data unavailable. Market order submission is restricted.'
                  : 'Live stream unavailable. Using REST market quotes.'}

              </div>

            )}

            {!marketOpen && (

              <div className="rounded-lg border border-border p-3 text-xs text-text-secondary">

                Market is closed. Displaying the latest available market data.

              </div>

            )}

            {error && !validPrice && (

              <p className="text-sm text-red-400">

                {getApiErrorMessage(error)}

              </p>

            )}

          </Card>

          {/* Real-time chart */}

          <ChartPanel
            key={symbol}
            selectedSymbol={symbol}
          />

        </div>

        {/* Shared live market price */}

        <PaperOrderForm
          key={symbol}
          symbol={symbol}
          marketPrice={marketPrice}
          quoteStale={quoteStale}
        />

      </div>

      <RecentPaperOrders />

    </div>
  );
}