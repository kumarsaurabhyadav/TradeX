import { useState } from 'react';

import { Link } from 'react-router-dom';

import {

  ArrowLeftRight,

  ArrowUpRight,

  Eye,

} from 'lucide-react';

import TradeDetailsDialog from './TradeDetailsDialog';

import {
  formatCurrency,
} from './paperTradingUtils';

import {

  formatTradeTime,

  formatTradePnl,

  getTradePnlColor,

  getTradeSideColor,

} from './paperTradeUtils';

import {
  ROUTES,
} from '../../constants/routes';


// ==========================================
// TABLE HEADERS
// ==========================================

const HEADERS = [

  'Trade ID',

  'Instrument',

  'Side',

  'Quantity',

  'Execution Price',

  'Trade Value',

  'Realized P&L',

  'Executed At (IST)',

  'Action',

];


// ==========================================
// PAPER TRADES TABLE
// ==========================================

export default function PaperTradesTable({

  trades = [],

  isLoading = false,

}) {

  const [selectedTrade, setSelectedTrade] =
    useState(null);


  // Loading state.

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


  // Empty state.

  if (trades.length === 0) {

    return (

      <div className="flex min-h-[280px] flex-col items-center justify-center gap-4 p-6 text-center">

        <div className="rounded-xl bg-primary/10 p-4">

          <ArrowLeftRight
            size={32}
            className="text-primary"
          />

        </div>

        <h3 className="font-semibold">

          No Trades Found

        </h3>

        <p className="max-w-sm text-sm text-text-secondary">

          Successfully executed paper trades matching
          your selected filter will appear here.

        </p>

        <Link

          to={ROUTES.MARKET}

          className="flex items-center gap-2 text-sm font-medium text-primary"

        >

          Explore Markets

          <ArrowUpRight size={16} />

        </Link>

      </div>

    );
  }


  return (

    <>

      <div className="overflow-x-auto">

        <table className="w-full whitespace-nowrap text-left text-sm">

          <thead className="border-b border-border bg-background text-xs text-text-secondary">

            <tr>

              {HEADERS.map(header => (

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

            {trades.map(trade => (

              <tr

                key={trade.tradeId}

                className="transition-colors hover:bg-surface-hover"

              >

                {/* Trade ID */}

                <td className="px-4 py-4 text-text-secondary">

                  #{trade.tradeId}

                </td>


                {/* Instrument */}

                <td className="px-4 py-4">

                  <Link

                    to={`/trading/${encodeURIComponent(trade.symbol)}`}

                    className="font-semibold hover:text-primary"

                  >

                    {trade.symbol}

                  </Link>

                  <p className="mt-1 text-xs text-text-secondary">

                    Order #{trade.orderId}

                  </p>

                </td>


                {/* Side */}

                <td className="px-4 py-4">

                  <span className={`rounded-full px-2.5 py-1 text-xs font-medium ${getTradeSideColor(trade.side)}`}>

                    {trade.side}

                  </span>

                </td>


                {/* Quantity */}

                <td className="px-4 py-4 font-medium">

                  {Number(trade.quantity)
                    .toLocaleString('en-IN')}

                </td>


                {/* Execution price */}

                <td className="px-4 py-4">

                  {formatCurrency(
                    trade.executionPrice
                  )}

                </td>


                {/* Trade value */}

                <td className="px-4 py-4 font-medium">

                  {formatCurrency(
                    trade.tradeValue
                  )}

                </td>


                {/* Realized PNL */}

                <td className={`px-4 py-4 font-medium ${getTradePnlColor(trade.realizedPnl)}`}>

                  {formatTradePnl(
                    trade.realizedPnl
                  )}

                </td>


                {/* Execution time */}

                <td className="px-4 py-4 text-xs text-text-secondary">

                  {formatTradeTime(
                    trade.executedAt
                  )}

                </td>


                {/* View details */}

                <td className="px-4 py-4">

                  <button

                    type="button"

                    onClick={() =>
                      setSelectedTrade(trade)
                    }

                    className="flex items-center gap-2 rounded-lg border border-border px-3 py-2 text-xs hover:border-primary hover:text-primary"

                  >

                    <Eye size={15} />

                    Details

                  </button>

                </td>

              </tr>

            ))}

          </tbody>

        </table>

      </div>


      {selectedTrade && (

        <TradeDetailsDialog

          trade={selectedTrade}

          onClose={() =>
            setSelectedTrade(null)
          }

        />

      )}

    </>

  );
}