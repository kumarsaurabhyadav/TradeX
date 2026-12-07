import {

  ArrowLeftRight,

  IndianRupee,

  TrendingUp,

  TrendingDown,

} from 'lucide-react';

import Card from '../../components/ui/Card';

import {
  formatCurrency,
} from './paperTradingUtils';

import {

  formatTradePnl,

  getTradePnlColor,

} from './paperTradeUtils';


// ==========================================
// SUMMARY CARD
// ==========================================

function TradeSummaryCard({

  title,

  value,

  icon: Icon,

  description,

  valueClassName = 'text-text-primary',

  isLoading = false,

}) {

  return (

    <Card className="space-y-4 p-5">

      <div className="flex items-center justify-between gap-3">

        <p className="text-sm text-text-secondary">

          {title}

        </p>

        <div className="rounded-lg bg-primary/10 p-2.5">

          <Icon
            size={20}
            className="text-primary"
          />

        </div>

      </div>


      {isLoading ? (

        <div className="h-8 w-32 animate-pulse rounded bg-background" />

      ) : (

        <p className={`break-words text-2xl font-semibold ${valueClassName}`}>

          {value}

        </p>

      )}


      <p className="text-xs text-text-secondary">

        {description}

      </p>

    </Card>

  );
}


// ==========================================
// TRADE SUMMARY
// ==========================================

export default function TradeSummary({

  summary,

  isLoading = false,

}) {

  const realizedPnl = summary?.realizedPnl;


  return (

    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">

      <TradeSummaryCard

        title="Total Trades"

        value={
          summary?.totalTrades != null

            ? Number(summary.totalTrades)
                .toLocaleString('en-IN')

            : '—'
        }

        icon={ArrowLeftRight}

        description="Successfully executed paper trades"

        isLoading={isLoading}

      />


      <TradeSummaryCard

        title="Total Traded Value"

        value={formatCurrency(
          summary?.totalTradedValue
        )}

        icon={IndianRupee}

        description="Combined value of executed buys and sells"

        isLoading={isLoading}

      />


      <TradeSummaryCard

        title="Realized P&L"

        value={formatTradePnl(
          realizedPnl
        )}

        icon={
          Number(realizedPnl) < 0
            ? TrendingDown
            : TrendingUp
        }

        valueClassName={
          getTradePnlColor(realizedPnl)
        }

        description="Profit or loss from completed sales"

        isLoading={isLoading}

      />

    </div>

  );
}