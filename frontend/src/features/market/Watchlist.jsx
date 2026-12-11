import { Star, Plus } from 'lucide-react';

import { Link } from 'react-router-dom';

import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import Skeleton from '../../components/ui/Skeleton';

import { ROUTES } from '../../constants/routes';

import { useLiveWatchlist } from '../marketdata/useLiveWatchlist';

import { DEFAULT_WATCHLIST } from '../marketdata/marketDataConstants';

import {
  getMarketFeedStatus,
} from '../marketdata/marketStatusUtils';

import {
  formatMarketPrice,
  formatMarketChange,
  getMarketChangeClass,
  getMarketSourceLabel,
} from '../marketdata/marketDisplayUtils';

export default function Watchlist() {

  const {
    stocks,
    isLoading,
    isConnected,
    marketSession,
    hasLiveData,
  } = useLiveWatchlist(DEFAULT_WATCHLIST);

  const feedStatus = getMarketFeedStatus({
    marketSession,
    isConnected,
    hasLiveData,
  });

  return (

    <Card className="overflow-hidden">

      {/* Watchlist header */}

      <div className="flex items-center justify-between border-b border-border p-4">

        <div className="flex items-center gap-2">

          <Star
            size={17}
            className="text-warning"
          />

          <h2 className="font-semibold">
            Watchlist
          </h2>

        </div>

        <Button
          size="icon"
          variant="ghost"
          disabled
          title="Custom watchlists coming soon"
          aria-label="Add stock, coming soon"
        >

          <Plus size={18} />

        </Button>

      </div>


      {/* Market feed information */}

      <div className="flex items-center justify-between border-b border-border px-4 py-2 text-xs text-text-muted">

        <span>
          NSE · Angel One
        </span>

        <div className="flex items-center gap-2">

          <span
            className={`h-2 w-2 rounded-full ${
              feedStatus.color
            } ${
              feedStatus.animated
                ? 'animate-pulse'
                : ''
            }`}
          />

          <span className={feedStatus.textColor}>

            {feedStatus.label}

          </span>

        </div>

      </div>


      {/* Initial loading */}

      {isLoading &&
      stocks.every((stock) => stock.price == null) ? (

        <div className="space-y-4 p-4">

          {Array.from({ length: 5 }, (_, index) => (

            <Skeleton
              key={index}
              className="h-10 w-full"
            />

          ))}

        </div>

      ) : (

        <div className="divide-y divide-border">

          {stocks.map((stock) => (

            <Link
              key={stock.symbol}
              to={`/trading/${encodeURIComponent(stock.symbol)}`}
              className="flex items-center justify-between gap-3 p-4 transition-colors hover:bg-surface-hover"
            >

              {/* Stock information */}

              <div className="min-w-0">

                <p className="text-sm font-semibold">

                  {stock.symbol}

                </p>

                <p className="mt-1 truncate text-xs text-text-secondary">

                  {stock.instrument?.name ?? 'NSE Equity'}

                </p>

                <p
                  className={`mt-1 text-[10px] ${
                    stock.source === 'WEBSOCKET' &&
                    !stock.isStale &&
                    marketSession === 'OPEN'
                      ? 'text-emerald-400'
                      : stock.isStale
                        ? 'text-amber-400'
                        : 'text-text-muted'
                  }`}
                >

                  {getMarketSourceLabel(stock)}

                </p>

              </div>


              {/* Stock price */}

              <div className="text-right">

                <p className="text-sm font-medium tabular-nums">

                  {formatMarketPrice(stock.price)}

                </p>

                <p
                  className={`mt-1 text-xs font-medium ${
                    getMarketChangeClass(stock.changePercent)
                  }`}
                >

                  {formatMarketChange(stock.changePercent)}

                </p>

              </div>

            </Link>

          ))}

        </div>

      )}


      {/* Explore market */}

      <div className="border-t border-border p-4 text-center">

        <Link
          to={ROUTES.MARKET}
          className="text-xs font-medium text-primary hover:underline"
        >

          Explore All Markets

        </Link>

      </div>

    </Card>
  );
}