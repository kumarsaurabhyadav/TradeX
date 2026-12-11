import { Activity } from 'lucide-react';

import { useLiveWatchlist } from '../../features/marketdata/useLiveWatchlist';

import { DEFAULT_WATCHLIST } from '../../features/marketdata/marketDataConstants';

import {
  formatMarketPrice,
  formatMarketChange,
  getMarketChangeClass,
  getMarketSourceLabel,
} from '../../features/marketdata/marketDisplayUtils';

export default function MarketTicker() {
  const {
    stocks,
    isLoading,
    isConnected,
    marketSession,
    hasLiveData,
  } = useLiveWatchlist(DEFAULT_WATCHLIST);

  const isMarketLive =
    marketSession === 'OPEN' &&
    isConnected &&
    hasLiveData;

  const marketStatus =
    marketSession === 'CLOSED'
      ? 'Market Closed'
      : marketSession === 'PRE_MARKET'
        ? 'Pre-Market'
        : isMarketLive
          ? 'Live'
          : 'Waiting for live data';

  return (
    <div className="flex shrink-0 items-center overflow-x-auto border-b border-border bg-background">

      {/* Market feed status */}
      <div className="flex shrink-0 items-center gap-2 border-r border-border px-4 py-3">

        <Activity
          size={15}
          className="text-primary"
        />

        <span
          className={`h-2 w-2 rounded-full ${isMarketLive
            ? 'animate-pulse bg-emerald-500'
            : marketSession === 'OPEN'
              ? 'bg-amber-500'
              : 'bg-gray-500'
            }`}
          title={marketStatus}
        />

        <span className="text-[10px] text-text-muted">
          {marketStatus}
        </span>

        <span
          className={`h-2 w-2 rounded-full ${isConnected
            ? 'bg-emerald-500'
            : 'bg-amber-500'
            }`}
          title={
            isConnected
              ? 'WebSocket connected'
              : 'WebSocket disconnected'
          }
        />

      </div>

      {/* Initial loading */}
      {isLoading && stocks.every((stock) => stock.price == null) ? (

        <span className="px-4 py-3 text-xs text-text-secondary">
          Loading market prices...
        </span>

      ) : (

        stocks.map((stock) => (

          <div
            key={stock.symbol}
            className="flex shrink-0 items-center gap-3 border-r border-border px-5 py-3 text-xs"
          >

            {/* Stock symbol */}
            <span className="font-semibold">
              {stock.symbol}
            </span>

            {/* Stock price */}
            <span className="tabular-nums">
              {formatMarketPrice(stock.price)}
            </span>

            {/* Percentage change */}
            <span
              className={`font-medium tabular-nums ${getMarketChangeClass(stock.changePercent)
                }`}
            >
              {formatMarketChange(stock.changePercent)}
            </span>

            {/* Market data source */}
            <span className="text-[10px] text-text-muted">
              {getMarketSourceLabel(stock)}
            </span>

          </div>

        ))

      )}

    </div>
  );
}