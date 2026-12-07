import { SearchX } from 'lucide-react';

import { Link } from 'react-router-dom';

import Badge from '../../components/ui/Badge';

import EmptyState from '../../components/common/EmptyState';

import MarketQuoteCells from './MarketQuoteCells';

import { useAppSelector } from '../../hooks/useAppSelector';

import {
  normalizeMarketSymbol,
} from '../marketdata/marketSymbolUtils';


// ==========================================
// INSTRUMENT IDENTIFICATION
// ==========================================

function createInstrumentKey(exchange, token) {

  return `${exchange}:${token}`;
}


// ==========================================
// STOCK TABLE
// ==========================================

export default function StockTable({

  stocks = [],

  quotes = [],

  unavailableQuotes = [],

  isQuoteLoading = false,

  isQuoteFetching = false,

  isQuoteError = false,

}) {

  // Get authenticated user role.

  const role = useAppSelector(
    (state) => state.auth.user?.role
  );

  const isTrader = role === 'TRADER';


  // Map successful quotes by exchange and token.

  const quoteMap = new Map(

    quotes.map((quote) => [

      createInstrumentKey(
        quote.exchange,
        quote.symbolToken
      ),

      quote,

    ])

  );


  // Map unavailable quotes by exchange and token.

  const unavailableMap = new Map(

    unavailableQuotes

      .filter((quote) => quote.symbolToken != null)

      .map((quote) => [

        createInstrumentKey(
          quote.exchange,
          quote.symbolToken
        ),

        quote,

      ])

  );


  // Empty state.

  if (stocks.length === 0) {

    return (

      <EmptyState
        icon={SearchX}
        title="No instruments found"
        description="Try searching with a different stock symbol or company name."
      />

    );
  }


  return (

    <div className="overflow-x-auto">

      <table className="w-full min-w-[1000px] text-left text-sm">

        <thead className="border-b border-border bg-background text-xs text-text-secondary">

          <tr>

            <th className="px-5 py-4 font-medium">

              Stock

            </th>

            <th className="px-5 py-4 font-medium">

              Exchange

            </th>

            <th className="px-5 py-4 font-medium">

              Trading Symbol

            </th>

            <th className="px-5 py-4 text-right font-medium">

              Current Price

            </th>

            <th className="px-5 py-4 text-right font-medium">

              Change

            </th>

            <th className="px-5 py-4 text-right font-medium">

              Previous Close

            </th>

            <th className="px-5 py-4 text-right font-medium">

              Market Quote

            </th>

            <th className="px-5 py-4 text-right font-medium">

              Action

            </th>

          </tr>

        </thead>


        <tbody className="divide-y divide-border">

          {stocks.map((stock) => {

            const symbol = normalizeMarketSymbol(
              stock.symbol
            );

            const instrumentKey = createInstrumentKey(
              stock.exchange,
              stock.token
            );

            const quote =
              quoteMap.get(instrumentKey) ?? null;

            const unavailable =
              unavailableMap.get(instrumentKey) ??

              unavailableQuotes.find(
                (item) =>

                  item.exchange === stock.exchange &&

                  normalizeMarketSymbol(
                    item.tradingSymbol
                  ) === symbol
              ) ??

              null;


            // Selected instrument trading route.

            const tradingPath =
              `/trading/${encodeURIComponent(symbol)}`;


            const isTradable =
              isTrader &&
              stock.exchange === 'NSE' &&
              /^[A-Z0-9&-]{1,20}$/.test(symbol);


            return (

              <tr
                key={instrumentKey}
                className="hover:bg-surface-hover"
              >

                {/* Stock information */}

                <td className="px-5 py-4">

                  <div className="flex items-center gap-3">

                    <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-primary/10 text-xs font-bold text-primary">

                      {symbol.slice(0, 2)}

                    </div>

                    <div>

                      {isTradable ? (

                        <Link

                          to={tradingPath}

                          className="font-semibold transition-colors hover:text-primary"

                        >

                          {symbol}

                        </Link>

                      ) : (

                        <p className="font-semibold">

                          {symbol}

                        </p>

                      )}

                      <p className="mt-1 text-xs text-text-secondary">

                        {stock.name || symbol}

                      </p>

                    </div>

                  </div>

                </td>


                {/* Exchange */}

                <td className="px-5 py-4">

                  <Badge variant="neutral">

                    {stock.exchange}

                  </Badge>

                </td>


                {/* Trading symbol */}

                <td className="px-5 py-4 text-text-secondary">

                  {stock.symbol}

                </td>


                {/* Automatically loaded market quote */}

                <MarketQuoteCells

                  quote={quote}

                  unavailable={unavailable}

                  isLoading={isQuoteLoading}

                  isFetching={isQuoteFetching}

                  isError={isQuoteError}

                />


                {/* Paper trading action */}

                <td className="px-5 py-4 text-right">

                  {isTradable ? (

                    <Link

                      to={tradingPath}

                      title={`Trade ${symbol}`}

                      className="inline-flex items-center justify-center rounded-lg border border-primary/30 bg-primary/10 px-4 py-2 text-xs font-medium text-primary transition-colors hover:bg-primary/20"

                    >

                      Trade

                    </Link>

                  ) : (

                    <span

                      title={
                        !isTrader
                          ? 'Trading is available to trader accounts only'
                          : 'Instrument is not supported for paper trading'
                      }

                      className="inline-flex cursor-not-allowed items-center justify-center rounded-lg border border-border px-4 py-2 text-xs text-text-secondary opacity-50"

                    >

                      {!isTrader
                        ? 'Trader only'
                        : 'Unavailable'}

                    </span>

                  )}

                </td>

              </tr>

            );

          })}

        </tbody>

      </table>

    </div>

  );
}
