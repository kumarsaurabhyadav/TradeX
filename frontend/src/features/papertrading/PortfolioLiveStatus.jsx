import {
  Radio,
  Clock,
  AlertTriangle,
  Activity,
} from 'lucide-react';


export default function PortfolioLiveStatus({

  portfolio,

  marketSession,

  isConnected,

}) {

  if (!portfolio) {
    return null;
  }

  const totalHoldings =
    portfolio.totalHoldings ?? 0;

  const liveHoldings =
    portfolio.liveHoldings ?? 0;

  let label;

  let description;

  let Icon;

  let color;

  let animated = false;


  if (totalHoldings === 0) {

    label = 'No Active Holdings';

    description =
      'Purchase stocks to start tracking portfolio valuation.';

    Icon = Activity;

    color = 'text-text-secondary';

  } else if (marketSession !== 'OPEN') {

    label = 'Market Closed';

    description =
      'Showing the latest available portfolio valuation.';

    Icon = Clock;

    color = 'text-amber-400';

  } else if (portfolio.isFullyLive) {

    label = 'Live Portfolio';

    description =
      'All holdings are receiving fresh market ticks.';

    Icon = Radio;

    color = 'text-emerald-400';

    animated = true;

  } else if (portfolio.hasLiveValuation) {

    label = 'Partially Live';

    description =
      `${liveHoldings} of ${totalHoldings} holdings have live market prices.`;

    Icon = Radio;

    color = 'text-amber-400';

  } else if (portfolio.containsStaleQuotes) {

    label = 'Cached Valuation';

    description =
      'Some market prices are stale. Displayed values may differ from current prices.';

    Icon = AlertTriangle;

    color = 'text-amber-400';

  } else {

    label = isConnected
      ? 'Waiting for Live Prices'
      : 'REST Valuation';

    description =
      'Portfolio valuation is based on available market quotes.';

    Icon = Activity;

    color = 'text-text-secondary';

  }


  return (

    <div className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-border bg-surface p-4">

      <div className="flex items-start gap-3">

        <Icon

          size={20}

          className={`${color} ${
            animated ? 'animate-pulse' : ''
          }`}

        />

        <div>

          <p className={`text-sm font-semibold ${color}`}>

            {label}

          </p>

          <p className="mt-1 text-xs text-text-secondary">

            {description}

          </p>

        </div>

      </div>


      <div className="text-right">

        <p className="text-xs text-text-secondary">

          Live Holdings

        </p>

        <p className={`mt-1 font-semibold ${color}`}>

          {liveHoldings} / {totalHoldings}

        </p>

      </div>

    </div>

  );
}