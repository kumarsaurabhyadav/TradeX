import {
  Wallet,
  BriefcaseBusiness,
  TrendingUp,
  TrendingDown,
  ChartNoAxesCombined,
  IndianRupee,
  Layers,
  Percent,
} from 'lucide-react';

import Card from '../../components/ui/Card';

import {
  formatCurrency,
} from './paperTradingUtils';


// ==========================================
// FORMATTING
// ==========================================

function formatSignedCurrency(value) {

  if (value == null) {
    return '—';
  }

  const amount = Number(value);

  if (!Number.isFinite(amount)) {
    return '—';
  }

  return `${amount > 0 ? '+' : ''}${formatCurrency(amount)}`;
}


function formatPercentage(value) {

  if (value == null) {
    return '—';
  }

  const amount = Number(value);

  if (!Number.isFinite(amount)) {
    return '—';
  }

  return `${amount > 0 ? '+' : ''}${amount.toFixed(2)}%`;
}


function getPnlColor(value) {

  if (value == null) {
    return 'text-text-secondary';
  }

  const amount = Number(value);

  if (amount > 0) {
    return 'text-emerald-400';
  }

  if (amount < 0) {
    return 'text-red-400';
  }

  return 'text-text-primary';
}


// ==========================================
// SUMMARY CARD
// ==========================================

function SummaryCard({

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
            size={19}
            className="text-primary"
          />

        </div>

      </div>


      {isLoading ? (

        <div className="h-8 w-36 animate-pulse rounded bg-background" />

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
// PORTFOLIO SUMMARY
// ==========================================

export default function PortfolioSummary({

  portfolio,

  wallet,

  isLoading = false,

  isWalletLoading = false,

}) {

  const unrealizedPnl =
    portfolio?.totalUnrealizedPnl;

  const realizedPnl =
    portfolio?.totalRealizedPnl;

  const totalPnl =
    portfolio?.totalPnl;

  const returnPercentage =
    portfolio?.returnPercentage;


  return (

    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">

      <SummaryCard

        title="Invested Value"

        value={formatCurrency(
          portfolio?.totalInvestedValue
        )}

        icon={BriefcaseBusiness}

        description="Cost of current paper holdings"

        isLoading={isLoading}

      />


      <SummaryCard

        title="Current Value"

        value={formatCurrency(
          portfolio?.totalCurrentValue
        )}

        icon={ChartNoAxesCombined}

        description="Estimated market value of holdings"

        isLoading={isLoading}

      />


      <SummaryCard

        title="Unrealized P&L"

        value={formatSignedCurrency(
          unrealizedPnl
        )}

        icon={
          Number(unrealizedPnl) < 0
            ? TrendingDown
            : TrendingUp
        }

        valueClassName={
          getPnlColor(unrealizedPnl)
        }

        description="Profit or loss on current holdings"

        isLoading={isLoading}

      />


      <SummaryCard

        title="Realized P&L"

        value={formatSignedCurrency(
          realizedPnl
        )}

        icon={IndianRupee}

        valueClassName={
          getPnlColor(realizedPnl)
        }

        description="Profit or loss from completed sales"

        isLoading={isLoading}

      />


      <SummaryCard

        title="Total P&L"

        value={formatSignedCurrency(
          totalPnl
        )}

        icon={
          Number(totalPnl) < 0
            ? TrendingDown
            : TrendingUp
        }

        valueClassName={
          getPnlColor(totalPnl)
        }

        description="Realized and unrealized P&L"

        isLoading={isLoading}

      />


      <SummaryCard

        title="Holdings Return"

        value={formatPercentage(
          returnPercentage
        )}

        icon={Percent}

        valueClassName={
          getPnlColor(returnPercentage)
        }

        description="Unrealized return on invested capital"

        isLoading={isLoading}

      />


      <SummaryCard

        title="Available Funds"

        value={formatCurrency(
          wallet?.availableBalance
        )}

        icon={Wallet}

        description="Funds available for trading"

        isLoading={isWalletLoading}

      />


      <SummaryCard

        title="Total Holdings"

        value={portfolio?.totalHoldings ?? '—'}

        icon={Layers}

        description="Number of stocks currently held"

        isLoading={isLoading}

      />

    </div>

  );
}