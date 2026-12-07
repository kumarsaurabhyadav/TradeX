import { useState } from 'react';

import {
  RefreshCw,
  Database,
  AlertCircle,
} from 'lucide-react';

import PageHeader from '../../components/common/PageHeader';

import ErrorState from '../../components/common/ErrorState';

import Card from '../../components/ui/Card';

import Button from '../../components/ui/Button';

import Badge from '../../components/ui/Badge';

import Skeleton from '../../components/ui/Skeleton';

import MarketStats from '../../features/market/MarketStats';

import MarketFilters from '../../features/market/MarketFilters';

import StockTable from '../../features/market/StockTable';

import StockTableSkeleton from '../../features/market/StockTableSkeleton';

import MarketMovers from '../../features/market/MarketMovers';

import MarketPagination from '../../features/market/MarketPagination';

import {
  useMarketInstruments,
  useBatchMarketQuotes,
} from '../../features/marketdata/useMarketData';

import { useDebounce } from '../../hooks/useDebounce';

import {
  getApiErrorMessage,
} from '../../services/api/apiError';


const PAGE_SIZE = 20;


export default function MarketPage() {

  const [search, setSearch] = useState('');

  const [page, setPage] = useState(0);


  // ==========================================
  // SEARCH NORMALIZATION
  // ==========================================

  const normalizedSearch = search
    .trim()
    .toUpperCase();

  const debouncedSearch = useDebounce(
    normalizedSearch,
    300
  );

  const isDebouncing =
    normalizedSearch !== debouncedSearch;


  // ==========================================
  // FETCH CURRENT PAGE INSTRUMENTS
  // ==========================================

  const instrumentsQuery = useMarketInstruments({

    search: debouncedSearch,

    page,

    size: PAGE_SIZE,

    enabled: !isDebouncing,

  });


  // ==========================================
  // FETCH TOTAL INSTRUMENT COUNT
  // ==========================================

  const totalInstrumentsQuery = useMarketInstruments({

    search: '',

    page: 0,

    size: 1,

  });


  const data = instrumentsQuery.data;

  const stocks = data?.instruments ?? [];

  const totalInstruments =
    totalInstrumentsQuery.data?.totalElements;


  const isLoading =
    isDebouncing || instrumentsQuery.isPending;


  // ==========================================
  // EXTRACT CURRENT PAGE SYMBOLS
  // ==========================================

  const visibleSymbols = stocks.map(
    (stock) => stock.symbol
  );


  const canFetchQuotes =

    !isDebouncing &&

    instrumentsQuery.isSuccess &&

    !instrumentsQuery.isPlaceholderData &&

    visibleSymbols.length > 0;


  // ==========================================
  // FETCH BATCH MARKET QUOTES
  // ==========================================

  const batchQuotesQuery = useBatchMarketQuotes(

    visibleSymbols,

    {

      enabled: canFetchQuotes,

      refreshInterval: false,

    }

  );


  const batchData = batchQuotesQuery.data;

  const quotes = batchData?.quotes ?? [];

  const unavailableQuotes =
    batchData?.unavailable ?? [];


  const staleCount = quotes.filter(
    (quote) => quote.stale === true
  ).length;


  const isQuoteLoading =

    canFetchQuotes &&

    batchQuotesQuery.isPending;


  const isQuoteFetching =

    canFetchQuotes &&

    batchQuotesQuery.isFetching;


  const isRefreshing =

    instrumentsQuery.isFetching ||

    totalInstrumentsQuery.isFetching ||

    isQuoteFetching;


  // ==========================================
  // SEARCH HANDLER
  // ==========================================

  function handleSearchChange(value) {

    setSearch(value);

    setPage(0);

  }


  // ==========================================
  // PAGINATION HANDLER
  // ==========================================

  function handlePageChange(nextPage) {

    if (
      nextPage < 0 ||
      nextPage >= (data?.totalPages ?? 0)
    ) {

      return;
    }

    setPage(nextPage);

  }


  // ==========================================
  // REFRESH HANDLERS
  // ==========================================

  function handleRefresh() {

    instrumentsQuery.refetch();

    totalInstrumentsQuery.refetch();

    if (canFetchQuotes) {

      batchQuotesQuery.refetch();
    }
  }


  function handleQuoteRefresh() {

    if (
      canFetchQuotes &&
      !batchQuotesQuery.isFetching
    ) {

      batchQuotesQuery.refetch();
    }
  }


  // ==========================================
  // PAGE UI
  // ==========================================

  return (

    <div className="space-y-6">

      {/* Page header */}

      <PageHeader
        title="Markets"
        description="Discover NSE equity instruments and explore paper trading opportunities."
      >

        <Badge
          variant={
            instrumentsQuery.isError
              ? 'danger'
              : 'primary'
          }
        >

          <Database size={13} />

          {instrumentsQuery.isError

            ? 'Instruments unavailable'

            : 'Angel One · NSE'}

        </Badge>


        <Button
          variant="outline"
          disabled={
            isDebouncing ||
            isRefreshing
          }
          onClick={handleRefresh}
        >

          <RefreshCw
            size={16}
            className={
              isRefreshing
                ? 'animate-spin'
                : ''
            }
          />

          Refresh

        </Button>

      </PageHeader>


      {/* Instrument statistics */}

      {isLoading ? (

        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">

          {Array.from(
            { length: 4 },
            (_, index) => (

              <Card
                key={index}
                className="space-y-4 p-5"
              >

                <Skeleton className="h-4 w-28" />

                <Skeleton className="h-8 w-24" />

                <Skeleton className="h-3 w-32" />

              </Card>

            )
          )}

        </div>

      ) : data ? (

        <MarketStats

          totalInstruments={totalInstruments}

          totalMatches={data.totalElements}

          visibleInstruments={stocks.length}

          refreshedAt={data.refreshedAt}

        />

      ) : null}


      {/* Instrument discovery table */}

      <Card className="overflow-hidden">

        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-border p-5">

          <div>

            <h2 className="font-semibold">

              NSE Equity Instruments

            </h2>

            <p className="mt-1 text-xs text-text-secondary">

              {isLoading

                ? 'Searching instruments...'

                : data

                  ? `${data.totalElements.toLocaleString('en-IN')} matching instruments`

                  : 'Instrument information unavailable'}

            </p>

          </div>


          <Badge variant="neutral">

            Batch Market Quotes

          </Badge>

        </div>


        {/* Search */}

        <MarketFilters

          search={search}

          onSearchChange={handleSearchChange}

          isSearching={
            isDebouncing ||
            instrumentsQuery.isFetching
          }

        />


        {/* Batch quote summary */}

        {!isLoading && stocks.length > 0 && (

          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-border bg-background/50 px-5 py-3">

            <div className="flex flex-wrap items-center gap-4 text-xs">

              {isQuoteLoading ? (

                <span className="text-text-secondary">

                  Loading market quotes...

                </span>

              ) : batchData ? (

                <>

                  <span className="text-text-secondary">

                    Quotes:{' '}

                    <span className="font-medium text-text-primary">

                      {quotes.length}/{stocks.length}

                    </span>

                  </span>


                  {staleCount > 0 && (

                    <span className="text-amber-400">

                      Stale: {staleCount}

                    </span>

                  )}


                  {unavailableQuotes.length > 0 && (

                    <span className="text-loss">

                      Unavailable: {unavailableQuotes.length}

                    </span>

                  )}

                </>

              ) : (

                <span className="text-text-muted">

                  Market quotes unavailable

                </span>

              )}

            </div>


            <Button
              variant="outline"
              size="sm"
              disabled={
                !canFetchQuotes ||
                isQuoteFetching
              }
              onClick={handleQuoteRefresh}
            >

              <RefreshCw
                size={14}
                className={
                  isQuoteFetching
                    ? 'animate-spin'
                    : ''
                }
              />

              Refresh Prices

            </Button>

          </div>

        )}


        {/* Quote request error */}

        {!isLoading &&
          canFetchQuotes &&
          batchQuotesQuery.isError && (

          <div className="flex items-start gap-3 border-b border-border bg-amber-500/5 px-5 py-4">

            <AlertCircle
              size={18}
              className="mt-0.5 shrink-0 text-amber-400"
            />

            <div>

              <p className="text-sm font-medium text-amber-400">

                Unable to refresh market quotes

              </p>

              <p className="mt-1 text-xs text-text-secondary">

                {getApiErrorMessage(
                  batchQuotesQuery.error
                )}

              </p>

              <p className="mt-1 text-xs text-text-muted">

                Previously available prices may still be displayed.
                Please wait before refreshing again.

              </p>

            </div>

          </div>

        )}


        {/* Table content */}

        {isLoading ? (

          <StockTableSkeleton />

        ) : instrumentsQuery.isError ? (

          <ErrorState

            title="Unable to load instruments"

            message={
              getApiErrorMessage(
                instrumentsQuery.error
              )
            }

            onRetry={() =>
              instrumentsQuery.refetch()
            }

          />

        ) : (

          <>

            <StockTable

              stocks={stocks}

              quotes={quotes}

              unavailableQuotes={unavailableQuotes}

              isQuoteLoading={isQuoteLoading}

              isQuoteFetching={isQuoteFetching}

              isQuoteError={batchQuotesQuery.isError}

            />


            {data && (

              <MarketPagination

                page={data.page}

                size={data.size}

                totalElements={data.totalElements}

                totalPages={data.totalPages}

                hasNext={data.hasNext}

                hasPrevious={data.hasPrevious}

                isFetching={instrumentsQuery.isFetching}

                onPageChange={handlePageChange}

              />

            )}

          </>

        )}

      </Card>


      {/* Existing real market watchlist movers */}

      <MarketMovers />

    </div>

  );
}