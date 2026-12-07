import { Link } from 'react-router-dom';

import {
  BriefcaseBusiness,
  ArrowUpRight,
} from 'lucide-react';

import {
  formatCurrency,
} from './paperTradingUtils';

import {
  ROUTES,
} from '../../constants/routes';


// ==========================================
// FORMATTING
// ==========================================

function formatQuantity(value) {

  if (value == null) {
    return '—';
  }

  return Number(value).toLocaleString('en-IN');
}


function formatPnl(value) {

  if (value == null) {
    return '—';
  }

  const amount = Number(value);

  return `${amount > 0 ? '+' : ''}${formatCurrency(amount)}`;
}


function formatReturn(value) {

  if (value == null) {
    return '—';
  }

  const amount = Number(value);

  return `${amount > 0 ? '+' : ''}${amount.toFixed(2)}%`;
}


function getPnlColor(value) {

  if (value == null) {
    return 'text-text-secondary';
  }

  if (Number(value) > 0) {
    return 'text-emerald-400';
  }

  if (Number(value) < 0) {
    return 'text-red-400';
  }

  return 'text-text-primary';
}


function formatQuoteTime(timestamp) {

  if (!timestamp) {
    return '—';
  }

  const date = new Date(timestamp);

  if (Number.isNaN(date.getTime())) {
    return '—';
  }

  return date.toLocaleString('en-IN', {

    timeZone: 'Asia/Kolkata',

    day: '2-digit',

    month: 'short',

    hour: '2-digit',

    minute: '2-digit',

    hour12: false,

  });
}


// ==========================================
// QUOTE STATUS
// ==========================================

function QuoteStatus({ holding }) {

  if (!holding.valuationAvailable) {

    return (

      <span className="rounded-full bg-red-500/10 px-2.5 py-1 text-xs text-red-400">

        Unavailable

      </span>

    );
  }


  if (holding.staleQuote) {

    return (

      <span className="rounded-full bg-amber-500/10 px-2.5 py-1 text-xs text-amber-400">

        Stale

      </span>

    );
  }


  return (

    <span className="rounded-full bg-emerald-500/10 px-2.5 py-1 text-xs text-emerald-400">

      Recent

    </span>

  );
}


// ==========================================
// HOLDINGS TABLE
// ==========================================

export default function HoldingsTable({

  holdings = [],

  isLoading = false,

}) {

  if (isLoading) {

    return (

      <div className="space-y-3 p-5">

        {Array.from({ length: 5 }, (_, index) => (

          <div

            key={index}

            className="h-14 animate-pulse rounded-lg bg-background"

          />

        ))}

      </div>

    );
  }


  if (holdings.length === 0) {

    return (

      <div className="flex min-h-[300px] flex-col items-center justify-center gap-4 p-6 text-center">

        <div className="rounded-xl bg-primary/10 p-4">

          <BriefcaseBusiness
            size={36}
            className="text-primary"
          />

        </div>

        <h3 className="text-lg font-semibold">

          No Holdings Yet

        </h3>

        <p className="max-w-sm text-sm text-text-secondary">

          Your stocks will appear here once your
          paper BUY orders are successfully executed.

        </p>

        <Link

          to={ROUTES.MARKET}

          className="flex items-center gap-2 rounded-lg bg-primary/10 px-4 py-2.5 text-sm font-medium text-primary"

        >

          Explore Markets

          <ArrowUpRight size={16} />

        </Link>

      </div>

    );
  }


  return (

    <div className="overflow-x-auto">

      <table className="w-full whitespace-nowrap text-left text-sm">

        <thead className="border-b border-border bg-background text-xs text-text-secondary">

          <tr>

            {[

              'Stock',

              'Quantity',

              'Available',

              'Locked',

              'Avg. Buy Price',

              'Market Price',

              'Invested Value',

              'Current Value',

              'Unrealized P&L',

              'Return',

              'Quote Status',

              'Action',

            ].map(header => (

              <th

                key={header}

                className="px-4 py-4 font-medium"

              >

                {header}

              </th>

            ))}

          </tr>

        </thead>


        <tbody className="divide-y divide-border">

          {holdings.map(holding => (

            <tr

              key={holding.holdingId}

              className="transition-colors hover:bg-surface-hover"

            >

              {/* Stock */}

              <td className="px-4 py-4">

                <div className="flex items-center gap-3">

                  <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-primary/10 text-xs font-bold text-primary">

                    {holding.symbol.slice(0, 2)}

                  </div>

                  <div>

                    <Link

                      to={`/trading/${encodeURIComponent(holding.symbol)}`}

                      className="font-semibold hover:text-primary"

                    >

                      {holding.symbol}

                    </Link>

                    <p className="mt-1 max-w-[180px] truncate text-xs text-text-secondary">

                      {holding.companyName}

                    </p>

                  </div>

                </div>

              </td>


              {/* Total quantity */}

              <td className="px-4 py-4 font-medium">

                {formatQuantity(
                  holding.totalQuantity
                )}

              </td>


              {/* Available quantity */}

              <td className="px-4 py-4">

                {formatQuantity(
                  holding.availableQuantity
                )}

              </td>


              {/* Locked quantity */}

              <td className="px-4 py-4 text-amber-400">

                {formatQuantity(
                  holding.lockedQuantity
                )}

              </td>


              {/* Average buy price */}

              <td className="px-4 py-4">

                {formatCurrency(
                  holding.averageBuyPrice
                )}

              </td>


              {/* Current market price */}

              <td className="px-4 py-4">

                {formatCurrency(
                  holding.currentPrice
                )}

              </td>


              {/* Invested value */}

              <td className="px-4 py-4">

                {formatCurrency(
                  holding.investedValue
                )}

              </td>


              {/* Current value */}

              <td className="px-4 py-4 font-medium">

                {formatCurrency(
                  holding.currentValue
                )}

              </td>


              {/* Unrealized P&L */}

              <td className={`px-4 py-4 font-medium ${getPnlColor(
                holding.unrealizedPnl
              )}`}>

                {formatPnl(
                  holding.unrealizedPnl
                )}

              </td>


              {/* Return */}

              <td className={`px-4 py-4 font-medium ${getPnlColor(
                holding.returnPercentage
              )}`}>

                {formatReturn(
                  holding.returnPercentage
                )}

              </td>


              {/* Quote status */}

              <td className="px-4 py-4">

                <QuoteStatus holding={holding} />

                <p className="mt-2 text-xs text-text-secondary">

                  {formatQuoteTime(
                    holding.quoteFetchedAt
                  )}

                </p>

              </td>


              {/* Trading action */}

              <td className="px-4 py-4">

                <Link

                  to={`/trading/${encodeURIComponent(holding.symbol)}`}

                  className="inline-flex rounded-lg border border-primary/30 bg-primary/10 px-3 py-2 text-xs font-medium text-primary hover:bg-primary/20"

                >

                  Trade

                </Link>

              </td>

            </tr>

          ))}

        </tbody>

      </table>

    </div>

  );
}