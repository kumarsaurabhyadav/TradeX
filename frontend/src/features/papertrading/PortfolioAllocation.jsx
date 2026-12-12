import { useState } from 'react';

import {
  PieChart,
  AlertTriangle,
} from 'lucide-react';

import Card from '../../components/ui/Card';

import {
  formatCurrency,
} from './paperTradingUtils';

import {
  ALLOCATION_MODES,
  calculatePortfolioAllocation,
} from './portfolioAllocationUtils';


// ==========================================
// ALLOCATION COLORS
// ==========================================

const ALLOCATION_COLORS = [

  '#3b82f6',

  '#10b981',

  '#f59e0b',

  '#8b5cf6',

  '#ec4899',

  '#06b6d4',

  '#f97316',

  '#64748b',

];


// ==========================================
// PORTFOLIO ALLOCATION
// ==========================================

export default function PortfolioAllocation({

  portfolio,

  isLoading = false,

}) {

  const [mode, setMode] = useState(

    ALLOCATION_MODES.INVESTED

  );


  const allocation = calculatePortfolioAllocation(

    portfolio?.holdings,

    mode

  );


  const isMarketMode =
    mode === ALLOCATION_MODES.MARKET;


  return (

    <Card className="space-y-5 p-5">

      {/* HEADER */}

      <div className="flex flex-wrap items-center justify-between gap-4">

        <div className="flex items-center gap-3">

          <div className="rounded-lg bg-primary/10 p-3 text-primary">

            <PieChart size={20} />

          </div>

          <div>

            <h2 className="font-semibold">

              Portfolio Allocation

            </h2>

            <p className="mt-1 text-xs text-text-secondary">

              Distribution of your stock investments

            </p>

          </div>

        </div>


        {/* MODE SELECTOR */}

        <div className="flex gap-1 rounded-lg border border-border bg-background p-1">

          <button

            type="button"

            aria-pressed={!isMarketMode}

            onClick={() =>
              setMode(ALLOCATION_MODES.INVESTED)
            }

            className={`rounded-md px-3 py-2 text-xs font-medium ${
              !isMarketMode

                ? 'bg-primary/10 text-primary'

                : 'text-text-secondary'
            }`}

          >

            Invested

          </button>

          <button

            type="button"

            aria-pressed={isMarketMode}

            onClick={() =>
              setMode(ALLOCATION_MODES.MARKET)
            }

            className={`rounded-md px-3 py-2 text-xs font-medium ${
              isMarketMode

                ? 'bg-primary/10 text-primary'

                : 'text-text-secondary'
            }`}

          >

            Market Value

          </button>

        </div>

      </div>


      {/* LOADING STATE */}

      {isLoading ? (

        <div className="space-y-4 animate-pulse">

          <div className="h-8 w-40 rounded bg-background" />

          <div className="h-5 rounded bg-background" />

          <div className="h-12 rounded bg-background" />

          <div className="h-12 rounded bg-background" />

        </div>


      /* UNAVAILABLE STATE */

      ) : !portfolio || !allocation.isComplete ? (

        <div className="flex items-start gap-3 rounded-lg border border-amber-500/20 bg-amber-500/10 p-4">

          <AlertTriangle
            size={18}
            className="shrink-0 text-amber-400"
          />

          <div>

            <p className="text-sm font-medium text-amber-400">

              Allocation unavailable

            </p>

            <p className="mt-1 text-xs text-text-secondary">

              Complete holding values are required
              to calculate portfolio allocation.

            </p>

          </div>

        </div>


      /* EMPTY PORTFOLIO */

      ) : allocation.items.length === 0 ? (

        <div className="space-y-3 py-8 text-center">

          <PieChart

            size={32}

            className="mx-auto text-text-secondary"

          />

          <p className="text-sm text-text-secondary">

            No investments to display yet.

          </p>

        </div>

      ) : (

        <>

          {/* TOTAL VALUE */}

          <div>

            <p className="text-xs text-text-secondary">

              {isMarketMode
                ? 'Total Market Value'
                : 'Total Invested Value'}

            </p>

            <p className="mt-1 text-2xl font-semibold tabular-nums">

              {formatCurrency(
                allocation.totalValue
              )}

            </p>

          </div>


          {/* STALE VALUATION WARNING */}

          {isMarketMode &&
            portfolio.containsStaleQuotes && (

              <p className="text-xs text-amber-400">

                Allocation includes last available
                market prices.

              </p>

          )}


          {/* ALLOCATION DISTRIBUTION BAR */}

          <div

            aria-label="Portfolio allocation distribution"

            className="flex h-4 overflow-hidden rounded-full bg-background"

          >

            {allocation.items.map((item, index) => (

              <div

                key={item.holdingId}

                title={`${item.symbol}: ${item.percentage.toFixed(2)}%`}

                style={{

                  width: `${item.percentage}%`,

                  backgroundColor:
                    ALLOCATION_COLORS[
                      index % ALLOCATION_COLORS.length
                    ],

                }}

              />

            ))}

          </div>


          {/* INDIVIDUAL STOCK ALLOCATION */}

          <div className="max-h-80 divide-y divide-border overflow-y-auto">

            {allocation.items.map((item, index) => (

              <div

                key={item.holdingId}

                className="flex items-center justify-between gap-4 py-3"

              >

                <div className="flex min-w-0 items-center gap-3">

                  <span

                    className="h-3 w-3 shrink-0 rounded-full"

                    style={{

                      backgroundColor:
                        ALLOCATION_COLORS[
                          index % ALLOCATION_COLORS.length
                        ],

                    }}

                  />

                  <div className="min-w-0">

                    <p className="text-sm font-medium">

                      {item.symbol}

                    </p>

                    <p className="truncate text-xs text-text-secondary">

                      {item.companyName}

                    </p>

                  </div>

                </div>


                <div className="shrink-0 text-right">

                  <p className="text-sm font-medium tabular-nums">

                    {formatCurrency(item.value)}

                  </p>

                  <p className="mt-1 text-xs tabular-nums text-text-secondary">

                    {item.percentage.toFixed(2)}%

                  </p>

                </div>

              </div>

            ))}

          </div>


          {/* LARGEST HOLDING */}

          {allocation.largestAllocation && (

            <div className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-border bg-background p-4">

              <div>

                <p className="text-xs text-text-secondary">

                  Largest Allocation

                </p>

                <p className="mt-1 text-sm font-semibold">

                  {allocation.largestAllocation.symbol}

                </p>

              </div>

              <span className="text-lg font-semibold tabular-nums text-primary">

                {allocation.largestAllocation.percentage.toFixed(2)}%

              </span>

            </div>

          )}

        </>

      )}

    </Card>

  );

}