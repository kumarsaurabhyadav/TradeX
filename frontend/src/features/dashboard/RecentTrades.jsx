import { Link } from 'react-router-dom';

import {
  ArrowUpRight,
  ArrowLeftRight,
  AlertTriangle,
} from 'lucide-react';

import Card from '../../components/ui/Card';

import {
  formatCurrency,
} from '../papertrading/paperTradingUtils';

import {
  formatTradeTime,
  formatTradePnl,
  getTradePnlColor,
  getTradeSideColor,
} from '../papertrading/paperTradeUtils';

import {
  ROUTES,
} from '../../constants/routes';


// ==========================================
// RECENT TRADES
// ==========================================

export default function RecentTrades({

  trades = [],

  isLoading = false,

  isError = false,

}) {

  return (

    <Card className="overflow-hidden">

      {/* Header */}

      <div className="flex items-center justify-between gap-3 border-b border-border p-5">

        <div>

          <h2 className="font-semibold">

            Recent Trades

          </h2>

          <p className="mt-1 text-xs text-text-secondary">

            Latest executed paper trades

          </p>

        </div>


        <Link

          to={ROUTES.TRADES}

          className="flex items-center gap-1 text-xs text-primary"

        >

          View All

          <ArrowUpRight size={14} />

        </Link>

      </div>


      {/* Loading */}

      {isLoading ? (

        <div className="space-y-3 p-5">

          {Array.from({ length: 5 }, (_, index) => (

            <div

              key={index}

              className="h-12 animate-pulse rounded-lg bg-background"

            />

          ))}

        </div>


      ) : isError ? (

        <div className="flex items-center justify-center gap-2 p-8 text-sm text-red-400">

          <AlertTriangle size={18} />

          Recent trades could not be loaded.

        </div>


      ) : trades.length === 0 ? (

        <div className="flex min-h-[200px] flex-col items-center justify-center gap-3 p-6 text-center">

          <div className="rounded-lg bg-primary/10 p-3">

            <ArrowLeftRight
              size={25}
              className="text-primary"
            />

          </div>

          <p className="text-sm font-medium">

            No Executed Trades

          </p>

          <p className="text-xs text-text-secondary">

            Your completed trades will appear here.

          </p>

          <Link

            to={ROUTES.MARKET}

            className="text-xs font-medium text-primary"

          >

            Explore Markets

          </Link>

        </div>


      ) : (

        <div className="overflow-x-auto">

          <table className="w-full whitespace-nowrap text-left text-sm">

            <thead className="border-b border-border bg-background text-xs text-text-secondary">

              <tr>

                {[
                  'Stock',
                  'Side',
                  'Quantity',
                  'Price',
                  'Value',
                  'Realized P&L',
                  'Executed At (IST)',
                ].map(header => (

                  <th

                    key={header}

                    className="px-4 py-3 font-medium"

                  >

                    {header}

                  </th>

                ))}

              </tr>

            </thead>


            <tbody className="divide-y divide-border">

              {trades.slice(0, 5).map(trade => (

                <tr

                  key={trade.tradeId}

                  className="hover:bg-surface-hover"

                >

                  <td className="px-4 py-4">

                    <Link

                      to={`/trading/${encodeURIComponent(trade.symbol)}`}

                      className="font-semibold hover:text-primary"

                    >

                      {trade.symbol}

                    </Link>

                  </td>


                  <td className="px-4 py-4">

                    <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${getTradeSideColor(trade.side)}`}>

                      {trade.side}

                    </span>

                  </td>


                  <td className="px-4 py-4">

                    {trade.quantity}

                  </td>


                  <td className="px-4 py-4">

                    {formatCurrency(
                      trade.executionPrice
                    )}

                  </td>


                  <td className="px-4 py-4 font-medium">

                    {formatCurrency(
                      trade.tradeValue
                    )}

                  </td>


                  <td className={`px-4 py-4 font-medium ${getTradePnlColor(trade.realizedPnl)}`}>

                    {formatTradePnl(
                      trade.realizedPnl
                    )}

                  </td>


                  <td className="px-4 py-4 text-xs text-text-secondary">

                    {formatTradeTime(
                      trade.executedAt
                    )}

                  </td>

                </tr>

              ))}

            </tbody>

          </table>

        </div>

      )}

    </Card>

  );
}