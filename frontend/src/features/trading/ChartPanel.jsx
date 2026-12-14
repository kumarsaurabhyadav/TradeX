import {
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';

import {
  CandlestickChart as ChartIcon,
  RefreshCw,
  AlertCircle,
  Clock,
  Maximize2,
} from 'lucide-react';

import CandlestickChart from './CandlestickChart';

import {
  CHART_SYMBOLS,
  CHART_TIMEFRAMES,
  DEFAULT_CHART_SYMBOL,
  DEFAULT_CHART_TIMEFRAME,
} from './chartConstants';

import {
  getHistoricalDateRange,
  normalizeHistoricalCandles,
  formatTickAge,
} from './chartUtils';

import {
  useHistoricalCandles,
} from '../marketdata/useMarketData';

import { useLiveCandles } from './useLiveCandles';

import {
  useLiveMarketPrice,
} from '../marketdata/useLiveMarketPrice';

import {
  isMarketOpen,
} from '../marketdata/marketSessionUtils';


// ==========================================
// Configuration
// ==========================================

const REFRESH_COOLDOWN_MS = 10_000;

const RECONNECT_DELAY_MS = 3_000;

const EMPTY_CANDLES = [];


// ==========================================
// Helper functions
// ==========================================

function getErrorStatus(error) {

  return Number(
    error?.response?.status ??
    error?.status ??
    error?.statusCode ??
    0
  );

}


function getHistoricalErrorMessage(error) {

  const status = getErrorStatus(error);

  if (status === 429) {

    return (
      'Market data requests are temporarily limited. ' +
      'Please try again shortly.'
    );

  }

  if (status === 403) {

    return (
      'The market data request was denied. ' +
      'Please try again later.'
    );

  }

  if ([502, 503, 504].includes(status)) {

    return (
      'Historical market data is temporarily unavailable.'
    );

  }

  return 'Unable to load historical market data.';

}


function formatFetchTime(timestamp) {

  if (!timestamp) {
    return null;
  }

  const date = new Date(timestamp);

  if (Number.isNaN(date.getTime())) {
    return null;
  }

  return new Intl.DateTimeFormat('en-IN', {

    timeZone: 'Asia/Kolkata',

    hour: '2-digit',

    minute: '2-digit',

    second: '2-digit',

    hour12: false,

  }).format(date);

}


// ==========================================
// Chart Panel
// ==========================================

function ChartPanelWithLiveMarket({
  selectedSymbol,
}) {

  const liveMarket =
    useLiveMarketPrice(
      selectedSymbol ?? DEFAULT_CHART_SYMBOL
    );

  return (
    <ChartPanelContent
      selectedSymbol={selectedSymbol}
      liveMarket={liveMarket}
    />
  );

}


export default function ChartPanel({
  selectedSymbol,
  liveMarket,
}) {

  if (liveMarket) {
    return (
      <ChartPanelContent
        selectedSymbol={selectedSymbol}
        liveMarket={liveMarket}
      />
    );
  }

  return (
    <ChartPanelWithLiveMarket
      selectedSymbol={selectedSymbol}
    />
  );

}


function ChartPanelContent({
  selectedSymbol,
  liveMarket,
}) {

  // ========================================
  // Chart state
  // ========================================

  const [internalSymbol, setSymbol] = useState(
    DEFAULT_CHART_SYMBOL
  );

  const symbol = selectedSymbol ?? internalSymbol;

  const [timeframe, setTimeframe] = useState(
    DEFAULT_CHART_TIMEFRAME
  );

  const [dateRange, setDateRange] = useState(() => {

    const initialTimeframe = CHART_TIMEFRAMES.find(
      (item) =>
        item.label === DEFAULT_CHART_TIMEFRAME
    );

    return getHistoricalDateRange(
      initialTimeframe.lookbackDays
    );

  });


  // ========================================
  // Refresh state
  // ========================================

  const [cooldownRemaining, setCooldownRemaining] =
    useState(0);

  const [resetViewSignal, setResetViewSignal] =
    useState(0);

  const refreshBlockedUntilRef = useRef(0);

  const refreshTimerRef = useRef(null);

  const reconnectTimerRef = useRef(null);

  const previousConnectionRef = useRef(null);

  const hasConnectedOnceRef = useRef(false);


  // ========================================
  // Last successful historical response
  // ========================================

  const [lastSuccessfulHistory, setLastSuccessfulHistory] =
    useState(null);


  // ========================================
  // Timeframe configuration
  // ========================================

  const selectedTimeframe = CHART_TIMEFRAMES.find(
    (item) => item.label === timeframe
  );

  const chartIdentity =
    `${symbol}-${selectedTimeframe.interval}`;


  // ========================================
  // Historical market data
  // ========================================

  const {

    data,

    error,

    isPending,

    isFetching,

    isError,

    isPlaceholderData,

    dataUpdatedAt,

    refetch,

  } = useHistoricalCandles({

    symbol,

    interval: selectedTimeframe.interval,

    from: dateRange.from,

    to: dateRange.to,

  });


  // ========================================
  // Retain successful historical data
  // ========================================

  if (

    data &&

    !isPlaceholderData &&

    (

      lastSuccessfulHistory?.identity !== chartIdentity ||

      lastSuccessfulHistory?.data !== data ||

      lastSuccessfulHistory?.updatedAt !== dataUpdatedAt

    )

  ) {

    setLastSuccessfulHistory({

      identity: chartIdentity,

      data,

      updatedAt: dataUpdatedAt,

    });

  }


  // ========================================
  // Select safe historical response
  // ========================================

  const retainedHistory =

    lastSuccessfulHistory?.identity === chartIdentity

      ? lastSuccessfulHistory

      : null;


  const historicalData =
    (!isPlaceholderData ? data : null) ??
    retainedHistory?.data ??
    null;


  const isUsingRetainedHistory =

    !data && Boolean(retainedHistory);


  const isStaleHistory = Boolean(

    historicalData &&

    (

      historicalData.stale ||

      isPlaceholderData ||

      isUsingRetainedHistory ||

      isError

    )

  );


  // ========================================
  // Normalize historical candles
  // ========================================

  const candles = useMemo(() => {

    if (!historicalData) {

      return EMPTY_CANDLES;

    }

    return normalizeHistoricalCandles(
      historicalData.candles ?? []
    );

  }, [historicalData]);


  // ========================================
  // Real-time candle aggregation
  // ========================================

  const {

    liveCandle,

    latestCandle,

    isConnected,

    isFreshTick,

    price,

    source,

    tickAgeMs,

    isPriceStale,

  } = useLiveCandles({

    symbol,

    intervalSeconds: selectedTimeframe.seconds,

    historicalCandles: candles,

    liveMarket,

  });


  const isLive = isConnected && isFreshTick;
  const hasChartData =
    candles.length > 0 ||
    liveCandle !== null;

  // ========================================
  // Derived UI state
  // ========================================

  const isRateLimited =
    isError && getErrorStatus(error) === 429;


  const refreshDisabled =

    isFetching || cooldownRemaining > 0;


  const historicalErrorMessage =
    getHistoricalErrorMessage(error);


  const lastFetchTime = formatFetchTime(

    historicalData?.fetchedAt ??

    (

      isPlaceholderData || isUsingRetainedHistory

        ? retainedHistory?.updatedAt

        : dataUpdatedAt

    )

  );


  // ========================================
  // Refresh cooldown
  // ========================================

  function startRefreshCooldown() {

    const blockedUntil =
      Date.now() + REFRESH_COOLDOWN_MS;

    refreshBlockedUntilRef.current =
      blockedUntil;

    setCooldownRemaining(
      Math.ceil(REFRESH_COOLDOWN_MS / 1000)
    );


    if (refreshTimerRef.current !== null) {

      clearInterval(refreshTimerRef.current);

    }


    refreshTimerRef.current = setInterval(() => {

      const remaining = Math.max(

        0,

        Math.ceil(

          (
            refreshBlockedUntilRef.current -
            Date.now()
          ) / 1000

        )

      );

      setCooldownRemaining(remaining);


      if (remaining === 0) {

        clearInterval(refreshTimerRef.current);

        refreshTimerRef.current = null;

      }

    }, 250);

  }


  // ========================================
  // Manual historical refresh
  // ========================================

  function handleRefresh() {

    if (

      isFetching ||

      Date.now() < refreshBlockedUntilRef.current

    ) {

      return;

    }


    // Cancel pending reconnect recovery
    // when a manual refresh is requested.

    if (reconnectTimerRef.current !== null) {

      clearTimeout(reconnectTimerRef.current);

      reconnectTimerRef.current = null;

    }


    startRefreshCooldown();


    const nextRange = getHistoricalDateRange(
      selectedTimeframe.lookbackDays
    );


    if (

      nextRange.from === dateRange.from &&

      nextRange.to === dateRange.to

    ) {

      void refetch({

        cancelRefetch: false,

      });

    } else {

      setDateRange(nextRange);

    }

  }


  // ========================================
  // Stock symbol change
  // ========================================

  function handleSymbolChange(nextSymbol) {

    if (nextSymbol === symbol) {
      return;
    }


    if (reconnectTimerRef.current !== null) {

      clearTimeout(reconnectTimerRef.current);

      reconnectTimerRef.current = null;

    }


    setSymbol(nextSymbol);

    setDateRange(

      getHistoricalDateRange(
        selectedTimeframe.lookbackDays
      )

    );

  }


  // ========================================
  // Timeframe change
  // ========================================

  function handleTimeframeChange(nextTimeframe) {

    if (nextTimeframe === timeframe) {
      return;
    }


    const configuration = CHART_TIMEFRAMES.find(

      (item) => item.label === nextTimeframe

    );


    if (!configuration) {
      return;
    }


    if (reconnectTimerRef.current !== null) {

      clearTimeout(reconnectTimerRef.current);

      reconnectTimerRef.current = null;

    }


    setTimeframe(nextTimeframe);

    setDateRange(

      getHistoricalDateRange(
        configuration.lookbackDays
      )

    );

  }

  // ========================================
  // Automatic historical synchronization
  // ========================================

  useEffect(() => {
    function synchronizeHistory() {
      if (
        document.visibilityState !== 'visible'
      ) {
        return;
      }

      if (!isMarketOpen()) {
        return;
      }

      if (
        Date.now() <
        refreshBlockedUntilRef.current
      ) {
        return;
      }

      const nextRange =
        getHistoricalDateRange(
          selectedTimeframe.lookbackDays
        );

      setDateRange((previousRange) => {
        if (
          previousRange.from ===
          nextRange.from &&
          previousRange.to ===
          nextRange.to
        ) {
          return previousRange;
        }

        return nextRange;
      });
    }

    const timer = setInterval(
      synchronizeHistory,
      60_000
    );

    document.addEventListener(
      'visibilitychange',
      synchronizeHistory
    );

    window.addEventListener(
      'online',
      synchronizeHistory
    );

    return () => {
      clearInterval(timer);

      document.removeEventListener(
        'visibilitychange',
        synchronizeHistory
      );

      window.removeEventListener(
        'online',
        synchronizeHistory
      );
    };
  }, [
    symbol,
    selectedTimeframe.lookbackDays,
  ]);


  // ========================================
  // WebSocket reconnection recovery
  // ========================================

  useEffect(() => {

    const previousConnection =
      previousConnectionRef.current;

    previousConnectionRef.current =
      isConnected;


    if (!isConnected) {

      if (reconnectTimerRef.current !== null) {

        clearTimeout(reconnectTimerRef.current);

        reconnectTimerRef.current = null;

      }

      return;

    }


    // First connection is not a reconnection.

    if (!hasConnectedOnceRef.current) {

      hasConnectedOnceRef.current = true;

      return;

    }


    // Recover only after a real reconnection.

    if (previousConnection !== false) {

      return;

    }


    reconnectTimerRef.current = setTimeout(() => {

      reconnectTimerRef.current = null;


      // Avoid competing with manual refresh.

      if (

        Date.now() < refreshBlockedUntilRef.current

      ) {

        return;

      }


      const nextRange = getHistoricalDateRange(

        selectedTimeframe.lookbackDays

      );


      if (

        nextRange.from === dateRange.from &&

        nextRange.to === dateRange.to

      ) {

        void refetch({

          cancelRefetch: false,

        });

      } else {

        setDateRange(nextRange);

      }

    }, RECONNECT_DELAY_MS);


    return () => {

      if (reconnectTimerRef.current !== null) {

        clearTimeout(reconnectTimerRef.current);

        reconnectTimerRef.current = null;

      }

    };

  }, [

    isConnected,

    symbol,

    selectedTimeframe,

    dateRange.from,

    dateRange.to,

    refetch,

  ]);


  // ========================================
  // Timer cleanup
  // ========================================

  useEffect(() => {

    return () => {

      if (refreshTimerRef.current !== null) {

        clearInterval(refreshTimerRef.current);

        refreshTimerRef.current = null;

      }


      if (reconnectTimerRef.current !== null) {

        clearTimeout(reconnectTimerRef.current);

        reconnectTimerRef.current = null;

      }

    };

  }, []);


  // ========================================
  // Render
  // ========================================

  return (

    <section className="min-w-0 overflow-hidden rounded-xl border border-border bg-surface">


      {/* Chart header */}

      <div className="flex flex-wrap items-center justify-between gap-4 border-b border-border px-5 py-4">

        <div>

          <h2 className="flex items-center gap-2 text-base font-semibold">

            <ChartIcon size={19} />

            Market Overview

          </h2>

          <p className="mt-1 text-xs text-text-secondary">

            Angel One SmartAPI · NSE

          </p>

        </div>


        {/* Chart controls */}

        <div className="flex flex-wrap items-center gap-3">


          {/* Live market status */}

          <div

            className={`inline-flex items-center gap-2 rounded-md px-3 py-1.5 text-xs font-medium ${isLive

                ? 'bg-primary/10 text-primary'

                : 'bg-yellow-500/10 text-yellow-500'

              }`}

          >

            <span

              className={`h-2 w-2 rounded-full ${isLive

                  ? 'animate-pulse bg-primary'

                  : 'bg-yellow-500'

                }`}

            />

            {isLive
              ? `LIVE · ${formatTickAge(tickAgeMs) ?? 'NOW'}`
              : source === 'REST' && !isPriceStale
                ? 'REST FALLBACK'
                : 'HISTORICAL'}

          </div>


          {/* Stale historical data status */}

          {isStaleHistory && (

            <div className="inline-flex items-center gap-1.5 rounded-md bg-yellow-500/10 px-3 py-1.5 text-xs font-medium text-yellow-500">

              <Clock size={13} />

              STALE

            </div>

          )}


          {/* Rate-limit status */}

          {isRateLimited && (

            <div className="inline-flex items-center gap-1.5 rounded-md bg-red-500/10 px-3 py-1.5 text-xs font-medium text-red-500">

              <AlertCircle size={13} />

              RATE LIMITED

            </div>

          )}


          {/* Stock selector */}

          <select

            value={symbol}

            disabled={Boolean(selectedSymbol)}
            aria-label="Select stock"

            onChange={(event) =>

              handleSymbolChange(event.target.value)

            }

            className="rounded-lg border border-border bg-background px-3 py-2 text-sm"

          >

            {(selectedSymbol ? [selectedSymbol] : CHART_SYMBOLS).map((item) => (

              <option key={item} value={item}>

                {item}

              </option>

            ))}

          </select>


          {/* Reset chart view */}

          <button
            type="button"
            onClick={() =>
              setResetViewSignal(
                (current) => current + 1
              )
            }
            title="Reset chart view"
            aria-label="Reset chart view"
            className="inline-flex items-center gap-2 rounded-lg border border-border p-2 text-xs hover:bg-surface-hover"
          >

            <Maximize2 size={16} />

            Reset view

          </button>


          {/* Refresh button */}

          <button

            type="button"

            onClick={handleRefresh}

            disabled={refreshDisabled}

            title={

              cooldownRemaining > 0

                ? `Refresh available in ${cooldownRemaining}s`

                : 'Refresh historical data'

            }

            aria-label="Refresh historical data"

            className="inline-flex items-center gap-2 rounded-lg border border-border p-2 hover:bg-surface-hover disabled:cursor-not-allowed disabled:opacity-50"

          >

            <RefreshCw

              size={16}

              className={

                isFetching ? 'animate-spin' : ''

              }

            />

            {cooldownRemaining > 0 && (

              <span className="text-xs tabular-nums">

                {cooldownRemaining}s

              </span>

            )}

          </button>

        </div>

      </div>


      {/* Timeframe selector */}

      <div className="flex flex-wrap items-center gap-2 border-b border-border px-5 py-3">

        {CHART_TIMEFRAMES.map((item) => (

          <button

            key={item.label}

            type="button"

            aria-pressed={timeframe === item.label}

            onClick={() =>

              handleTimeframeChange(item.label)

            }

            className={`rounded-md px-3 py-1.5 text-xs font-medium ${timeframe === item.label

                ? 'bg-primary/10 text-primary'

                : 'text-text-secondary hover:bg-surface-hover'

              }`}

          >

            {item.label}

          </button>

        ))}

      </div>


      {/* Latest candle OHLC and LTP */}

      {latestCandle && (

        <div className="flex flex-wrap items-center gap-4 px-5 py-3 text-xs text-text-secondary">

          <span>

            O: ₹{latestCandle.open.toFixed(2)}

          </span>

          <span>

            H: ₹{latestCandle.high.toFixed(2)}

          </span>

          <span>

            L: ₹{latestCandle.low.toFixed(2)}

          </span>

          <span>

            C: ₹{latestCandle.close.toFixed(2)}

          </span>


          {/* Latest traded price */}

          {price != null &&

            Number.isFinite(Number(price)) && (

              <span className="font-semibold text-primary">

                LTP: ₹{Number(price).toFixed(2)}

              </span>

            )}

        </div>

      )}


      {/* Background refreshing indicator */}

      {isFetching && candles.length > 0 && (

        <div className="flex items-center gap-2 px-5 py-2 text-xs text-text-secondary">

          <RefreshCw

            size={12}

            className="animate-spin"

          />

          Refreshing historical market data...

        </div>

      )}


      {/* Chart states */}

      {isPending && !hasChartData ? (

        /* Initial loading state */

        <div className="flex h-[420px] items-center justify-center text-sm text-text-secondary">

          Loading historical market data...

        </div>

      ) : isError && !hasChartData ? (

        /* Error state without retained data */

        <div className="flex h-[420px] flex-col items-center justify-center gap-3 px-5 text-center">

          <AlertCircle

            size={28}

            className="text-red-500"

          />

          <p className="text-sm text-text-secondary">

            {historicalErrorMessage}

          </p>

          <button

            type="button"

            onClick={handleRefresh}

            disabled={refreshDisabled}

            className="rounded-lg bg-primary/10 px-4 py-2 text-sm text-primary disabled:cursor-not-allowed disabled:opacity-50"

          >

            {cooldownRemaining > 0

              ? `Retry in ${cooldownRemaining}s`

              : 'Retry'}

          </button>

        </div>

      ) : !hasChartData ? (

        /* Empty state */

        <div className="flex h-[420px] items-center justify-center text-sm text-text-secondary">

          No historical candles available.

        </div>

      ) : (

        /* Historical and real-time chart */

        <CandlestickChart

          key={`${symbol}-${timeframe}`}

          candles={candles}

          liveCandle={liveCandle}

          height={420}

          showTime={timeframe !== '1D'}

          resetViewSignal={resetViewSignal}

          isHistoricalLoading={isPending}

        />

      )}


      {/* Background refresh error */}

      {isError && candles.length > 0 && (

        <div className="flex items-center gap-2 border-t border-yellow-500/20 bg-yellow-500/5 px-5 py-2 text-xs text-yellow-500">

          <AlertCircle size={14} />

          {historicalErrorMessage}

          {' '}Showing last available data.

        </div>

      )}


      {/* Stale historical response */}

      {historicalData?.stale && !isError && (

        <div className="flex items-center gap-2 border-t border-yellow-500/20 bg-yellow-500/5 px-5 py-2 text-xs text-yellow-500">

          <Clock size={14} />

          Showing previously fetched historical data.

        </div>

      )}


      {/* Chart footer */}

      <div className="flex flex-wrap justify-between gap-2 border-t border-border px-5 py-3 text-xs text-text-secondary">

        <span>

          {symbol} · {timeframe} · {candles.length} historical candles

        </span>


        {lastFetchTime && (

          <span className="inline-flex items-center gap-1.5">

            <Clock size={12} />

            Last fetched: {lastFetchTime} IST

          </span>

        )}


        <span

          className={isLive ? 'text-primary' : ''}

        >

          {isLive

            ? `Live WebSocket · ${formatTickAge(tickAgeMs) ?? 'NOW'} · IST`

            : source === 'REST' && !isPriceStale

              ? 'REST quote fallback · IST'

              : 'Historical market data · IST'}

        </span>

      </div>

    </section>

  );

}