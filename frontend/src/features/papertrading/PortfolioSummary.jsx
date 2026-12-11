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

  if (value == null || value === '') {
    return '—';
  }

  const amount = Number(value);

  if (!Number.isFinite(amount)) {
    return '—';
  }

  return `${amount > 0 ? '+' : ''}${formatCurrency(amount)}`;
}


function formatPercentage(value) {

  if (value == null || value === '') {
    return '—';
  }

  const amount = Number(value);

  if (!Number.isFinite(amount)) {
    return '—';
  }

  return `${amount > 0 ? '+' : ''}${amount.toFixed(2)}%`;
}


function getPnlColor(value) {

  if (value == null || value === '') {
    return 'text-text-secondary';
  }

  const amount = Number(value);

  if (!Number.isFinite(amount)) {
    return 'text-text-secondary';
  }

  if (amount > 0) {
    return 'text-emerald-400';
  }

  if (amount < 0) {
    return 'text-red-400';
  }

  return 'text-text-primary';
}


// ==========================================
// VALUATION DESCRIPTION
// ==========================================

function getValuationDescription(portfolio) {

  if (!portfolio) {
    return 'Estimated market value of holdings';
  }

  if (portfolio.valuationComplete === false) {
    return 'Valuation unavailable for some holdings';
  }

  if (portfolio.isFullyLive) {
    return 'Live market valuation';
  }

  if (portfolio.hasLiveValuation) {
    return 'Live and snapshot market valuation';
  }

  if (portfolio.containsStaleQuotes) {
    return 'Based on last available market prices';
  }

  return 'Estimated market value of holdings';
}


// ==========================================
// UNREALIZED PNL DESCRIPTION
// ==========================================

function getUnrealizedPnlDescription(portfolio) {

  if (portfolio?.valuationComplete === false) {
    return 'Waiting for complete market valuation';
  }

  if (portfolio?.isFullyLive) {
    return 'Updates with live market prices';
  }

  if (portfolio?.hasLiveValuation) {
    return 'Updates as market prices become available';
  }

  if (portfolio?.containsStaleQuotes) {
    return 'Estimated using last available prices';
  }

  return 'Profit or loss on current holdings';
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

  isLive = false,

}) {

  return (

    <Card className="space-y-4 p-5">

      <div className="flex items-center justify-between gap-3">

        <div className="flex flex-wrap items-center gap-2">

          <p className="text-sm text-text-secondary">

            {title}

          </p>

          {isLive && !isLoading && (

            <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/10 px-2 py-0.5 text-[10px] font-medium text-emerald-400">

              <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-emerald-500" />

              LIVE

            </span>

          )}

        </div>

        <div className="shrink-0 rounded-lg bg-primary/10 p-2.5">

          <Icon

            size={19}

            className="text-primary"

          />

        </div>

      </div>


      {/* Loading state */}

      {isLoading ? (

        <div className="h-8 w-36 animate-pulse rounded bg-background" />

      ) : (

        <p
          className={`break-words text-2xl font-semibold tabular-nums ${valueClassName}`}
        >

          {value}

        </p>

      )}


      {/* Card description */}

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

  // ==========================================
  // PORTFOLIO VALUES
  // ==========================================

  const investedValue =
    portfolio?.totalInvestedValue;

  const currentValue =
    portfolio?.totalCurrentValue;

  const unrealizedPnl =
    portfolio?.totalUnrealizedPnl;

  const realizedPnl =
    portfolio?.totalRealizedPnl;

  const totalPnl =
    portfolio?.totalPnl;

  const returnPercentage =
    portfolio?.returnPercentage;

  const totalHoldings =
    portfolio?.totalHoldings;


  // ==========================================
  // VALUATION STATUS
  // ==========================================

  const valuationComplete =
    portfolio?.valuationComplete !== false;

  const isFullyLive = Boolean(

    portfolio?.isFullyLive &&

    valuationComplete

  );

  const valuationDescription =
    getValuationDescription(portfolio);

  const unrealizedPnlDescription =
    getUnrealizedPnlDescription(portfolio);


  // ==========================================
  // RENDER SUMMARY CARDS
  // ==========================================

  return (

    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">

      {/* Invested Value */}

      <SummaryCard

        title="Invested Value"

        value={
          formatCurrency(investedValue)
        }

        icon={BriefcaseBusiness}

        description="Cost of current paper holdings"

        isLoading={isLoading}

      />


      {/* Current Market Value */}

      <SummaryCard

        title="Current Value"

        value={
          valuationComplete
            ? formatCurrency(currentValue)
            : '—'
        }

        icon={ChartNoAxesCombined}

        description={valuationDescription}

        isLoading={isLoading}

        isLive={
          isFullyLive &&
          currentValue != null
        }

      />


      {/* Unrealized Profit and Loss */}

      <SummaryCard

        title="Unrealized P&L"

        value={
          valuationComplete
            ? formatSignedCurrency(unrealizedPnl)
            : '—'
        }

        icon={
          Number(unrealizedPnl) < 0
            ? TrendingDown
            : TrendingUp
        }

        valueClassName={
          getPnlColor(
            valuationComplete
              ? unrealizedPnl
              : null
          )
        }

        description={unrealizedPnlDescription}

        isLoading={isLoading}

        isLive={
          isFullyLive &&
          unrealizedPnl != null
        }

      />


      {/* Realized Profit and Loss */}

      <SummaryCard

        title="Realized P&L"

        value={
          formatSignedCurrency(realizedPnl)
        }

        icon={IndianRupee}

        valueClassName={
          getPnlColor(realizedPnl)
        }

        description="Profit or loss from completed sales"

        isLoading={isLoading}

      />


      {/* Total Profit and Loss */}

      <SummaryCard

        title="Total P&L"

        value={
          valuationComplete
            ? formatSignedCurrency(totalPnl)
            : '—'
        }

        icon={
          Number(totalPnl) < 0
            ? TrendingDown
            : TrendingUp
        }

        valueClassName={
          getPnlColor(
            valuationComplete
              ? totalPnl
              : null
          )
        }

        description={
          !valuationComplete
            ? 'Waiting for complete portfolio valuation'
            : isFullyLive
              ? 'Realized P&L and live unrealized P&L'
              : 'Realized and unrealized P&L'
        }

        isLoading={isLoading}

        isLive={
          isFullyLive &&
          totalPnl != null
        }

      />


      {/* Holdings Return Percentage */}

      <SummaryCard

        title="Holdings Return"

        value={
          valuationComplete
            ? formatPercentage(returnPercentage)
            : '—'
        }

        icon={Percent}

        valueClassName={
          getPnlColor(
            valuationComplete
              ? returnPercentage
              : null
          )
        }

        description={
          !valuationComplete
            ? 'Waiting for complete market prices'
            : isFullyLive
              ? 'Live return on invested capital'
              : 'Unrealized return on invested capital'
        }

        isLoading={isLoading}

        isLive={
          isFullyLive &&
          returnPercentage != null
        }

      />


      {/* Available Wallet Balance */}

      <SummaryCard

        title="Available Funds"

        value={
          formatCurrency(
            wallet?.availableBalance
          )
        }

        icon={Wallet}

        description="Funds available for trading"

        isLoading={isWalletLoading}

      />


      {/* Total Active Holdings */}

      <SummaryCard

        title="Total Holdings"

        value={totalHoldings ?? '—'}

        icon={Layers}

        description={
          portfolio?.hasLiveValuation
            ? `${portfolio.liveHoldings ?? 0} of ${totalHoldings ?? 0} holdings receiving live prices`
            : 'Number of stocks currently held'
        }

        isLoading={isLoading}

      />

    </div>

  );
}