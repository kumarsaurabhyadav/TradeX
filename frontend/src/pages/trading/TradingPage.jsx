import { Link, useParams } from 'react-router-dom';

import { useQuery } from '@tanstack/react-query';

import {
  ArrowLeft,
  RefreshCw,
  Activity,
} from 'lucide-react';

import PageHeader from '../../components/common/PageHeader';

import Card from '../../components/ui/Card';

import {
  getMarketQuote,
  getMarketInstrument,
} from '../../features/marketdata/marketDataApi';

import PaperOrderForm from '../../features/papertrading/PaperOrderForm';

import {
  formatCurrency,
  isRegularMarketSession,
} from '../../features/papertrading/paperTradingUtils';

import {
  getApiErrorMessage,
} from '../../services/api/apiError';

import { ROUTES } from '../../constants/routes';
import ChartPanel from '../../features/trading/ChartPanel';
import RecentPaperOrders from '../../features/papertrading/RecentPaperOrders';


export default function TradingPage() {

  const { symbol: routeSymbol } = useParams();

  const symbol = routeSymbol
    ?.trim()
    .toUpperCase()
    .replace(/-EQ$/, '');

  const validSymbol =
    /^[A-Z0-9&-]{1,20}$/.test(symbol ?? '');


  const instrumentQuery = useQuery({

    queryKey: ['trading-instrument', symbol],

    queryFn: ({ signal }) =>
      getMarketInstrument(symbol, signal),

    enabled: validSymbol,

    staleTime: 300000,

    retry: false,
  });


  const quoteQuery = useQuery({

    queryKey: ['trading-quote', symbol],

    queryFn: ({ signal }) =>
      getMarketQuote(symbol, signal),

    enabled: validSymbol,

    staleTime: 5000,

    refetchInterval: () =>
      isRegularMarketSession()
        ? 15000
        : false,

    refetchOnWindowFocus: false,

    retry: false,
  });


  const instrument = instrumentQuery.data;

  const quote = quoteQuery.data;

  const marketPrice = quote?.ltp;

  const fetchedAt = Date.parse(
    quote?.fetchedAt ?? ''
  );

  const quoteAge = Date.now() - fetchedAt;

  const quoteStale =

    !quote ||

    quote.stale === true ||

    quoteQuery.isError ||

    !Number.isFinite(fetchedAt) ||

    quoteAge < 0 ||

    quoteAge > 15000 ||

    !Number.isFinite(Number(marketPrice)) ||

    Number(marketPrice) <= 0;


  const marketOpen = isRegularMarketSession();


  if (!validSymbol) {

    return (

      <Card className="space-y-4 p-6">

        <h2 className="text-lg font-semibold">

          Invalid stock symbol

        </h2>

        <Link
          to={ROUTES.MARKET}
          className="text-primary"
        >

          Return to Markets

        </Link>

      </Card>
    );
  }


  return (

    <div className="space-y-6">

      <Link

        to={ROUTES.MARKET}

        className="inline-flex items-center gap-2 text-sm text-text-secondary hover:text-primary"

      >

        <ArrowLeft size={16} />

        Back to Markets

      </Link>


      <PageHeader

        title={`${symbol} Trading Terminal`}

        description={
          instrument?.name ??
          instrument?.companyName ??
          'NSE Equity · Paper Trading'
        }

      >

        <div className={`rounded-full px-3 py-1 text-xs ${marketOpen
            ? 'bg-emerald-500/10 text-emerald-400'
            : 'bg-amber-500/10 text-amber-400'
          }`}>

          {marketOpen
            ? 'Regular Session'
            : 'Market Closed'}

        </div>

      </PageHeader>


      <div className="grid items-start gap-6 xl:grid-cols-[minmax(0,1fr)_360px]">

        <div className="min-w-0 space-y-6">

          {/* Market quote */}

          <Card className="space-y-5 p-5">

            <div className="flex items-center justify-between gap-4">

              <div>

                <p className="text-sm text-text-secondary">

                  Last Traded Price

                </p>

                <h2 className="mt-2 text-3xl font-bold">

                  {quoteQuery.isPending

                    ? 'Loading...'

                    : formatCurrency(marketPrice)}

                </h2>

              </div>


              <button

                type="button"

                disabled={quoteQuery.isFetching}

                onClick={() =>
                  quoteQuery.refetch()
                }

                className="flex items-center gap-2 rounded-lg border border-border px-3 py-2 text-sm disabled:opacity-50"

              >

                <RefreshCw

                  size={15}

                  className={
                    quoteQuery.isFetching
                      ? 'animate-spin'
                      : ''
                  }

                />

                Refresh

              </button>

            </div>


            <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">

              {[

                ['Open', quote?.open],

                ['High', quote?.high],

                ['Low', quote?.low],

                ['Previous Close', quote?.close],

              ].map(([label, value]) => (

                <div

                  key={label}

                  className="rounded-lg border border-border bg-background p-3"

                >

                  <p className="text-xs text-text-secondary">

                    {label}

                  </p>

                  <p className="mt-2 font-medium">

                    {formatCurrency(value)}

                  </p>

                </div>

              ))}

            </div>


            <div className="flex flex-wrap items-center gap-3 text-xs text-text-secondary">

              <Activity
                size={15}
                className="text-primary"
              />

              <span>

                Angel One · NSE

              </span>

              <span className={
                quoteStale
                  ? 'text-amber-400'
                  : 'text-emerald-400'
              }>

                {quoteStale
                  ? 'Stale / Unavailable'
                  : 'Recently Fetched'}

              </span>

              {Number.isFinite(fetchedAt) && (

                <span>

                  Updated: {

                    new Date(fetchedAt)
                      .toLocaleTimeString('en-IN', {

                        timeZone: 'Asia/Kolkata',

                      })

                  } IST

                </span>

              )}

            </div>


            {quoteQuery.isError && (

              <p className="text-sm text-red-400">

                {getApiErrorMessage(
                  quoteQuery.error
                )}

              </p>

            )}

          </Card>


          {/* Chart integration */}

          <ChartPanel
            key={symbol}
            selectedSymbol={symbol}
          />

        </div>


        {/* Order entry panel */}

        <PaperOrderForm

          key={symbol}

          symbol={symbol}

          marketPrice={marketPrice}

          quoteStale={quoteStale}

        />

      </div>
          <RecentPaperOrders />
    </div>
  );
}