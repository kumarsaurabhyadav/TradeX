import { Link } from 'react-router-dom';

import {
  Activity,
  ArrowUpRight,
  ArrowLeftRight,
  IndianRupee,
  TrendingUp,
  ClipboardList,
} from 'lucide-react';

import Card from '../../components/ui/Card';

import {
  formatCurrency,
} from '../papertrading/paperTradingUtils';

import {
  formatTradePnl,
  getTradePnlColor,
} from '../papertrading/paperTradeUtils';

import {
  ROUTES,
} from '../../constants/routes';


// ==========================================
// PERFORMANCE METRIC
// ==========================================

function PerformanceMetric({

  label,

  value,

  icon: Icon,

  isLoading = false,

  valueClassName = 'text-text-primary',

}) {

  return (

    <div className="flex items-center justify-between gap-4 border-b border-border/60 py-4 last:border-0">

      <div className="flex items-center gap-3">

        <div className="rounded-lg bg-primary/10 p-2.5">

          <Icon
            size={18}
            className="text-primary"
          />

        </div>

        <span className="text-sm text-text-secondary">

          {label}

        </span>

      </div>


      {isLoading ? (

        <div className="h-5 w-20 animate-pulse rounded bg-background" />

      ) : (

        <span className={`text-right font-semibold ${valueClassName}`}>

          {value}

        </span>

      )}

    </div>

  );
}


// ==========================================
// FORMAT COUNT
// ==========================================

function formatCount(value) {

  if (value == null) {
    return '—';
  }

  const number = Number(value);

  return Number.isFinite(number)
    ? number.toLocaleString('en-IN')
    : '—';
}


// ==========================================
// TRADING PERFORMANCE
// ==========================================

export default function TradingPerformance({

  summary,

  openOrderCount,

  isSummaryLoading = false,

  isOpenOrdersLoading = false,

}) {

  return (

    <Card className="p-5">

      {/* Header */}

      <div className="flex items-center justify-between gap-3">

        <div className="flex items-center gap-2">

          <Activity
            size={20}
            className="text-primary"
          />

          <h2 className="font-semibold">

            Trading Performance

          </h2>

        </div>


        <Link

          to={ROUTES.TRADES}

          className="flex items-center gap-1 text-xs text-primary"

        >

          View Trades

          <ArrowUpRight size={14} />

        </Link>

      </div>


      {/* Metrics */}

      <div className="mt-4">

        <PerformanceMetric

          label="Executed Trades"

          value={formatCount(
            summary?.totalTrades
          )}

          icon={ArrowLeftRight}

          isLoading={isSummaryLoading}

        />


        <PerformanceMetric

          label="Total Traded Value"

          value={formatCurrency(
            summary?.totalTradedValue
          )}

          icon={IndianRupee}

          isLoading={isSummaryLoading}

        />


        <PerformanceMetric

          label="Realized P&L"

          value={formatTradePnl(
            summary?.realizedPnl
          )}

          icon={TrendingUp}

          valueClassName={
            getTradePnlColor(
              summary?.realizedPnl
            )
          }

          isLoading={isSummaryLoading}

        />


        <PerformanceMetric

          label="Open Orders"

          value={formatCount(openOrderCount)}

          icon={ClipboardList}

          valueClassName="text-amber-400"

          isLoading={isOpenOrdersLoading}

        />

      </div>


      <Link

        to={ROUTES.ORDERS}

        className="mt-4 flex items-center justify-center gap-2 rounded-lg border border-border py-2.5 text-sm hover:border-primary hover:text-primary"

      >

        Manage Orders

        <ArrowUpRight size={15} />

      </Link>

    </Card>

  );
}