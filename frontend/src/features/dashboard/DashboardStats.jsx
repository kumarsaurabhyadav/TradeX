import {
  Wallet,
  BriefcaseBusiness,
  TrendingUp,
  TrendingDown,
  LockKeyhole,
} from 'lucide-react';

import Card from '../../components/ui/Card';

import {
  formatCurrency,
} from '../papertrading/paperTradingUtils';

import {
  formatTradePnl,
  getTradePnlColor,
} from '../papertrading/paperTradeUtils';


// ==========================================
// STAT CARD
// ==========================================

function StatCard({

  title,

  value,

  description,

  icon: Icon,

  isLoading = false,

  valueClassName = 'text-text-primary',

}) {

  return (

    <Card className="space-y-4 p-5">

      <div className="flex items-center justify-between gap-3">

        <p className="text-sm text-text-secondary">
          {title}
        </p>

        <div className="rounded-lg bg-primary/10 p-3">

          <Icon
            size={21}
            className="text-primary"
          />

        </div>

      </div>


      {isLoading ? (

        <div className="h-8 w-36 animate-pulse rounded-lg bg-background" />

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
// DASHBOARD STATS
// ==========================================

export default function DashboardStats({

  wallet,

  portfolio,

  isWalletLoading = false,

  isPortfolioLoading = false,

}) {

  const totalPnl = portfolio?.totalPnl;

  const valuationComplete =
    portfolio?.valuationComplete !== false;


  const currentValue = valuationComplete
    ? portfolio?.currentValue
    : null;


  const pnlValue = valuationComplete
    ? totalPnl
    : null;


  return (

    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">

      <StatCard

        title="Portfolio Value"

        value={formatCurrency(currentValue)}

        icon={BriefcaseBusiness}

        description={
          !valuationComplete
            ? 'Market valuation currently incomplete'
            : portfolio?.containsStaleQuotes
              ? 'Includes last available market prices'
              : 'Current market value of holdings'
        }

        isLoading={isPortfolioLoading}

      />


      <StatCard

        title="Available Funds"

        value={formatCurrency(
          wallet?.availableBalance
        )}

        icon={Wallet}

        description="Available virtual trading balance"

        valueClassName="text-emerald-400"

        isLoading={isWalletLoading}

      />


      <StatCard

        title="Total P&L"

        value={formatTradePnl(pnlValue)}

        icon={
          Number(pnlValue) < 0
            ? TrendingDown
            : TrendingUp
        }

        description="Combined realized and unrealized P&L"

        valueClassName={
          getTradePnlColor(pnlValue)
        }

        isLoading={isPortfolioLoading}

      />


      <StatCard

        title="Locked Funds"

        value={formatCurrency(
          wallet?.lockedBalance
        )}

        icon={LockKeyhole}

        description="Funds reserved for pending orders"

        valueClassName="text-amber-400"

        isLoading={isWalletLoading}

      />

    </div>

  );
}