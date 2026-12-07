import {
  TrendingUp,
  TrendingDown,
} from 'lucide-react';

import { Link } from 'react-router-dom';

import Card from '../../components/ui/Card';

import Skeleton from '../../components/ui/Skeleton';

import EmptyState from '../../components/common/EmptyState';

import { ROUTES } from '../../constants/routes';

import { useLiveWatchlist } from '../marketdata/useLiveWatchlist';

import { DEFAULT_WATCHLIST } from '../marketdata/marketDataConstants';

import {
  formatMarketPrice,
  formatMarketChange,
  getMarketChangeClass,
  getMarketSourceLabel,
} from '../marketdata/marketDisplayUtils';


function MoversList({
  title,
  stocks,
  icon: Icon,
  color,
}) {
  return (
    <div>

      {/* Section heading */}

      <div className="flex items-center gap-2 border-b border-border p-4">

        <Icon
          size={17}
          className={color}
        />

        <h3 className="text-sm font-semibold">
          {title}
        </h3>

      </div>

      {/* Empty state */}

      {stocks.length === 0 ? (

        <EmptyState
          icon={Icon}
          title={`No ${title.toLowerCase()}`}
          description="No matching price movements available."
        />

      ) : (

        <div className="divide-y divide-border">

          {stocks.map((stock) => (

            <div
              key={stock.symbol}
              className="flex items-center justify-between gap-3 p-4"
            >

              {/* Stock details */}

              <div>

                <p className="text-sm font-semibold">
                  {stock.symbol}
                </p>

                <p className="mt-1 text-xs text-text-secondary">
                  {formatMarketPrice(stock.price)}
                </p>

                <p className="mt-1 text-[10px] text-text-muted">
                  {getMarketSourceLabel(stock)}
                </p>

              </div>

              {/* Price change */}

              <span
                className={`text-sm font-medium tabular-nums ${
                  getMarketChangeClass(stock.changePercent)
                }`}
              >

                {formatMarketChange(stock.changePercent)}

              </span>

            </div>

          ))}

        </div>

      )}

    </div>
  );
}


export default function MarketMovers() {
  const {
    stocks,
    isLoading,
  } = useLiveWatchlist(DEFAULT_WATCHLIST);


  // Only include stocks with valid market prices
  // and available percentage changes.

  const validStocks = stocks.filter((stock) => (

    stock.price != null &&

    Number.isFinite(Number(stock.price)) &&

    Number(stock.price) > 0 &&

    stock.changePercent != null &&

    Number.isFinite(Number(stock.changePercent))

  ));


  // Sort positive price movements.

  const topGainers = validStocks
    .filter((stock) => Number(stock.changePercent) > 0)
    .sort(
      (a, b) => Number(b.changePercent) - Number(a.changePercent)
    )
    .slice(0, 5);


  // Sort negative price movements.

  const topLosers = validStocks
    .filter((stock) => Number(stock.changePercent) < 0)
    .sort(
      (a, b) => Number(a.changePercent) - Number(b.changePercent)
    )
    .slice(0, 5);


  return (
    <Card className="overflow-hidden">

      {/* Header */}

      <div className="flex items-center justify-between gap-3 border-b border-border p-5">

        <div>

          <h2 className="font-semibold">
            Watchlist Movers
          </h2>

          <p className="mt-1 text-xs text-text-muted">
            Price movements among tracked NSE stocks
          </p>

        </div>

        <Link
          to={ROUTES.MARKET}
          className="text-xs font-medium text-primary hover:underline"
        >

          View Markets

        </Link>

      </div>


      {/* Loading state */}

      {isLoading && validStocks.length === 0 ? (

        <div className="space-y-4 p-5">

          {Array.from({ length: 5 }, (_, index) => (

            <Skeleton
              key={index}
              className="h-10 w-full"
            />

          ))}

        </div>

      ) : validStocks.length === 0 ? (

        <EmptyState
          icon={TrendingUp}
          title="Market movements unavailable"
          description="Waiting for market prices and previous closing prices."
        />

      ) : (

        <div className="grid divide-y divide-border md:grid-cols-2 md:divide-x md:divide-y-0">

          <MoversList
            title="Top Gainers"
            stocks={topGainers}
            icon={TrendingUp}
            color="text-profit"
          />

          <MoversList
            title="Top Losers"
            stocks={topLosers}
            icon={TrendingDown}
            color="text-loss"
          />

        </div>

      )}

    </Card>
  );
}