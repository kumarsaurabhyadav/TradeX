import { useEffect } from 'react';

import { createPortal } from 'react-dom';

import { Link } from 'react-router-dom';

import {

  X,

  CheckCircle2,

  ArrowUpRight,

} from 'lucide-react';

import {
  formatCurrency,
} from './paperTradingUtils';

import {

  formatTradeTime,

  formatTradePnl,

  getTradePnlColor,

  getTradeSideColor,

  formatQuoteSource,

} from './paperTradeUtils';


// ==========================================
// DETAIL ROW
// ==========================================

function DetailRow({

  label,

  value,

  valueClassName = 'text-text-primary',

}) {

  return (

    <div className="flex flex-wrap items-center justify-between gap-2 border-b border-border/60 py-3 last:border-0">

      <span className="text-sm text-text-secondary">

        {label}

      </span>

      <span className={`text-sm font-medium ${valueClassName}`}>

        {value ?? '—'}

      </span>

    </div>

  );
}


// ==========================================
// TRADE DETAILS DIALOG
// ==========================================

export default function TradeDetailsDialog({

  trade,

  onClose,

}) {

  useEffect(() => {

    function handleKeyDown(event) {

      if (event.key === 'Escape') {
        onClose();
      }
    }

    window.addEventListener(
      'keydown',
      handleKeyDown
    );

    return () => {

      window.removeEventListener(
        'keydown',
        handleKeyDown
      );
    };

  }, [onClose]);


  if (!trade) {
    return null;
  }


  return createPortal(

    <div

      className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-sm"

      onClick={onClose}

    >

      <div

        role="dialog"

        aria-modal="true"

        aria-labelledby="trade-details-title"

        className="max-h-[90vh] w-full max-w-lg overflow-y-auto rounded-xl border border-border bg-surface p-6 shadow-2xl"

        onClick={event =>
          event.stopPropagation()
        }

      >

        {/* Header */}

        <div className="flex items-start justify-between gap-4">

          <div className="flex items-center gap-3">

            <div className="rounded-lg bg-emerald-500/10 p-3">

              <CheckCircle2
                size={24}
                className="text-emerald-400"
              />

            </div>

            <div>

              <h2
                id="trade-details-title"
                className="text-lg font-semibold"
              >

                Trade Details

              </h2>

              <p className="mt-1 text-xs text-text-secondary">

                Successfully executed paper trade

              </p>

            </div>

          </div>


          <button

            type="button"

            autoFocus

            aria-label="Close trade details"

            onClick={onClose}

            className="rounded-lg border border-border p-2 hover:bg-background"

          >

            <X size={18} />

          </button>

        </div>


        {/* Instrument information */}

        <div className="my-5 flex items-center justify-between rounded-lg border border-border bg-background p-4">

          <div>

            <p className="text-xl font-semibold">

              {trade.symbol}

            </p>

            <p className="mt-1 text-xs text-text-secondary">

              Trade #{trade.tradeId}

            </p>

          </div>

          <span className={`rounded-full px-3 py-1.5 text-xs font-medium ${getTradeSideColor(trade.side)}`}>

            {trade.side}

          </span>

        </div>


        {/* Trade information */}

        <div>

          <DetailRow

            label="Trade ID"

            value={`#${trade.tradeId}`}

          />

          <DetailRow

            label="Order ID"

            value={`#${trade.orderId}`}

          />

          <DetailRow

            label="Quantity"

            value={trade.quantity}

          />

          <DetailRow

            label="Execution Price"

            value={formatCurrency(
              trade.executionPrice
            )}

          />

          <DetailRow

            label="Trade Value"

            value={formatCurrency(
              trade.tradeValue
            )}

          />

          <DetailRow

            label="Realized P&L"

            value={formatTradePnl(
              trade.realizedPnl
            )}

            valueClassName={
              getTradePnlColor(
                trade.realizedPnl
              )
            }

          />

          <DetailRow

            label="Quote Source"

            value={formatQuoteSource(
              trade.quoteSource
            )}

          />

          <DetailRow

            label="Quote Timestamp (IST)"

            value={formatTradeTime(
              trade.quoteTimestamp
            )}

          />

          <DetailRow

            label="Executed At (IST)"

            value={formatTradeTime(
              trade.executedAt
            )}

          />

        </div>


        {/* Simulation information */}

        <div className="mt-5 rounded-lg bg-primary/5 p-3 text-xs text-text-secondary">

          This trade was executed using virtual funds
          and market reference prices. No real stock
          exchange transaction was placed.

        </div>


        {/* Actions */}

        <div className="mt-5 grid grid-cols-2 gap-3">

          <button

            type="button"

            onClick={onClose}

            className="rounded-lg border border-border py-3 text-sm"

          >

            Close

          </button>


          <Link

            to={`/trading/${encodeURIComponent(trade.symbol)}`}

            onClick={onClose}

            className="flex items-center justify-center gap-2 rounded-lg bg-primary/10 py-3 text-sm font-medium text-primary"

          >

            Trade Again

            <ArrowUpRight size={16} />

          </Link>

        </div>

      </div>

    </div>,

    document.body

  );
}