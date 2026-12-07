import { LoaderCircle } from 'lucide-react';

import {
  formatMarketPrice,
  formatMarketChange,
  getMarketChangeClass,
} from '../marketdata/marketDisplayUtils';


export default function MarketQuoteCells({
  quote = null,
  unavailable = null,
  isLoading = false,
  isFetching = false,
  isError = false,
}) {

  const price = quote?.ltp ?? null;

  const previousClose = quote?.close ?? null;

  const change = quote?.netChange ?? null;

  const changePercent = quote?.percentChange ?? null;

  const isStale = quote?.stale === true;

  const fetchedAt = quote?.fetchedAt

    ? new Date(quote.fetchedAt).toLocaleTimeString(
        'en-IN',
        {
          timeZone: 'Asia/Kolkata',
          hour: '2-digit',
          minute: '2-digit',
          second: '2-digit',
        }
      )

    : null;


  return (

    <>

      {/* Current market price */}

      <td className="px-5 py-4 text-right">

        {isLoading && !quote ? (

          <div className="flex items-center justify-end gap-2">

            <LoaderCircle
              size={14}
              className="animate-spin text-primary"
            />

            <span className="text-xs text-text-muted">

              Loading...

            </span>

          </div>

        ) : quote ? (

          <div>

            <p className="font-semibold tabular-nums">

              {formatMarketPrice(price)}

            </p>

            <p className="mt-1 text-xs text-text-muted">

              REST Quote

            </p>

          </div>

        ) : (

          <span className="text-text-muted">

            —

          </span>

        )}

      </td>


      {/* Price change */}

      <td className="px-5 py-4 text-right">

        <div
          className={`tabular-nums ${getMarketChangeClass(
            changePercent
          )}`}
        >

          <p className="font-medium">

            {formatMarketChange(changePercent)}

          </p>

          {change != null && (

            <p className="mt-1 text-xs">

              {Number(change) > 0 ? '+' : ''}

              {formatMarketPrice(change)}

            </p>

          )}

        </div>

      </td>


      {/* Previous closing price */}

      <td className="px-5 py-4 text-right tabular-nums text-text-secondary">

        {formatMarketPrice(previousClose)}

      </td>


      {/* Quote status */}

      <td className="px-5 py-4 text-right">

        <div className="flex flex-col items-end gap-1.5">

          {isLoading && !quote ? (

            <span className="text-xs text-text-muted">

              Fetching quote

            </span>

          ) : quote ? (

            <>

              {isStale ? (

                <span className="rounded-md bg-amber-500/10 px-2 py-1 text-xs font-medium text-amber-400">

                  Stale Quote

                </span>

              ) : isError ? (

                <span className="rounded-md bg-amber-500/10 px-2 py-1 text-xs font-medium text-amber-400">

                  Refresh failed

                </span>

              ) : (

                <span className="rounded-md bg-primary/10 px-2 py-1 text-xs font-medium text-primary">

                  Quote Available

                </span>

              )}

              {fetchedAt && (

                <span className="text-[10px] text-text-muted">

                  Fetched {fetchedAt} IST

                </span>

              )}

              {isFetching && (

                <span className="flex items-center gap-1 text-[10px] text-text-muted">

                  <LoaderCircle
                    size={11}
                    className="animate-spin"
                  />

                  Refreshing

                </span>

              )}

            </>

          ) : unavailable || isError ? (

            <span
              title={
                unavailable?.reason ??
                'Unable to retrieve market quote'
              }
              className="rounded-md bg-red-500/10 px-2 py-1 text-xs font-medium text-loss"
            >

              Unavailable

            </span>

          ) : (

            <span className="text-xs text-text-muted">

              No quote

            </span>

          )}

        </div>

      </td>

    </>

  );
}