import { useEffect, useRef } from 'react';

import {
  createChart,
  CandlestickSeries,
  HistogramSeries,
  ColorType,
  CrosshairMode,
} from 'lightweight-charts';

import { CHART_COLORS } from './chartConstants';

import {
  createVolumeData,
  formatChartTime,
} from './chartUtils';

const EMPTY_CANDLES = [];

function isValidCandle(candle) {
  if (!candle) {
    return false;
  }

  const { time, open, high, low, close } = candle;

  return (
    [time, open, high, low, close].every(Number.isFinite) &&
    open > 0 &&
    high > 0 &&
    low > 0 &&
    close > 0 &&
    high >= Math.max(open, close) &&
    low <= Math.min(open, close)
  );
}

function toChartCandle(candle) {
  return {
    time: candle.time,
    open: candle.open,
    high: candle.high,
    low: candle.low,
    close: candle.close,
  };
}

export default function CandlestickChart({
  candles = EMPTY_CANDLES,
  liveCandle = null,
  height = 420,
  showTime = true,
  resetViewSignal = 0,
  isHistoricalLoading = false,
}) {
  const containerRef = useRef(null);

  const chartRef = useRef(null);

  const candleSeriesRef = useRef(null);

  const volumeSeriesRef = useRef(null);

  const liveCandlesRef = useRef(new Map());

  const lastRenderedTimeRef = useRef(null);

  const initializedRef = useRef(false);

  const wasHistoricalLoadingRef = useRef(false);

  // ==========================================
  // 1. Initialize chart
  // ==========================================

  useEffect(() => {
    const container = containerRef.current;

    if (!container) {
      return;
    }

    const chart = createChart(container, {
      width: container.clientWidth,
      height,

      layout: {
        background: {
          type: ColorType.Solid,
          color: CHART_COLORS.background,
        },

        textColor: CHART_COLORS.text,
        fontSize: 12,
      },

      grid: {
        vertLines: {
          color: CHART_COLORS.grid,
        },

        horzLines: {
          color: CHART_COLORS.grid,
        },
      },

      crosshair: {
        mode: CrosshairMode.Normal,
      },

      rightPriceScale: {
        borderColor: CHART_COLORS.border,

        scaleMargins: {
          top: 0.08,
          bottom: 0.25,
        },
      },

      timeScale: {
        borderColor: CHART_COLORS.border,

        timeVisible: showTime,
        secondsVisible: false,
        rightOffset: 5,

        shiftVisibleRangeOnNewBar: true,

        tickMarkFormatter: (time, type) => {
          const date = new Date(time * 1000);

          const options =
            type >= 3
              ? {
                  hour: '2-digit',
                  minute: '2-digit',
                  hourCycle: 'h23',
                }
              : {
                  day: '2-digit',
                  month: 'short',
                };

          return new Intl.DateTimeFormat('en-IN', {
            timeZone: 'Asia/Kolkata',
            ...options,
          }).format(date);
        },
      },

      localization: {
        locale: 'en-IN',

        timeFormatter: formatChartTime,

        priceFormatter: (price) =>
          `₹${price.toFixed(2)}`,
      },

      handleScroll: true,
      handleScale: true,
    });

    const candleSeries = chart.addSeries(
      CandlestickSeries,
      {
        upColor: CHART_COLORS.bullish,
        downColor: CHART_COLORS.bearish,

        borderUpColor: CHART_COLORS.bullish,
        borderDownColor: CHART_COLORS.bearish,

        wickUpColor: CHART_COLORS.bullish,
        wickDownColor: CHART_COLORS.bearish,

        priceLineVisible: true,
        lastValueVisible: true,
      }
    );

    const volumeSeries = chart.addSeries(
      HistogramSeries,
      {
        priceFormat: {
          type: 'volume',
        },

        priceScaleId: '',

        priceLineVisible: false,
        lastValueVisible: false,
      }
    );

    volumeSeries.priceScale().applyOptions({
      scaleMargins: {
        top: 0.8,
        bottom: 0,
      },
    });

    chartRef.current = chart;

    candleSeriesRef.current = candleSeries;

    volumeSeriesRef.current = volumeSeries;

    initializedRef.current = false;

    lastRenderedTimeRef.current = null;

    const resizeObserver = new ResizeObserver(
      ([entry]) => {
        const width = Math.floor(
          entry.contentRect.width
        );

        if (width > 0) {
          chart.applyOptions({ width });
        }
      }
    );

    resizeObserver.observe(container);

    return () => {
      resizeObserver.disconnect();

      chart.remove();

      chartRef.current = null;

      candleSeriesRef.current = null;

      volumeSeriesRef.current = null;

      initializedRef.current = false;

      lastRenderedTimeRef.current = null;
    };
  }, [height, showTime]);

  // ==========================================
  // 2. Load and reconcile historical candles
  // ==========================================

  useEffect(() => {
    const chart = chartRef.current;

    const candleSeries = candleSeriesRef.current;

    const volumeSeries = volumeSeriesRef.current;

    if (!chart || !candleSeries || !volumeSeries) {
      return;
    }

    const historicalMap = new Map();

    for (const candle of candles) {
      if (isValidCandle(candle)) {
        historicalMap.set(
          candle.time,
          toChartCandle(candle)
        );
      }
    }

    const historicalTimes = [
      ...historicalMap.keys(),
    ];

    const latestHistoricalTime =
      historicalTimes.length > 0
        ? Math.max(...historicalTimes)
        : null;

    // Merge locally generated live candles.

    for (const [time, live] of liveCandlesRef.current) {
      const historical = historicalMap.get(time);

      if (
        historical &&
        latestHistoricalTime !== null &&
        time < latestHistoricalTime
      ) {
        // Completed historical candle is authoritative.

        liveCandlesRef.current.delete(time);

        continue;
      }

      if (historical) {
        historicalMap.set(time, {
          time,

          open: historical.open,

          high: Math.max(
            historical.high,
            live.high
          ),

          low: Math.min(
            historical.low,
            live.low
          ),

          close: live.close,
        });
      } else {
        historicalMap.set(time, live);
      }
    }

    const mergedCandles = [
      ...historicalMap.values(),
    ].sort((a, b) => a.time - b.time);

    const timeScale = chart.timeScale();

    const visibleRange = initializedRef.current
      ? timeScale.getVisibleRange()
      : null;

    const wasFollowingLatest =
      initializedRef.current &&
      timeScale.scrollPosition() <= 5;

    candleSeries.setData(mergedCandles);

    volumeSeries.setData(
      createVolumeData(candles)
    );

    lastRenderedTimeRef.current =
      mergedCandles.length > 0
        ? mergedCandles[
            mergedCandles.length - 1
          ].time
        : null;

    if (mergedCandles.length === 0) {
      return;
    }

    const wasHistoricalLoading =
      wasHistoricalLoadingRef.current;

    wasHistoricalLoadingRef.current =
      isHistoricalLoading;

    if (
      isHistoricalLoading &&
      mergedCandles.length === 1
    ) {

      timeScale.setVisibleLogicalRange({
        from: -10,
        to: 10,
      });

      initializedRef.current = true;

    } else if (
      wasHistoricalLoading &&
      !isHistoricalLoading &&
      mergedCandles.length > 1
    ) {

      timeScale.fitContent();

      timeScale.scrollToRealTime();

    } else if (!initializedRef.current) {
      timeScale.fitContent();

      initializedRef.current = true;
    } else if (visibleRange) {
      timeScale.setVisibleRange(visibleRange);

      if (wasFollowingLatest) {
        timeScale.scrollToRealTime();
      }
    }
  }, [
    candles,
    height,
    isHistoricalLoading,
    showTime,
  ]);

  // ==========================================
  // 3. Incremental real-time candle updates
  // ==========================================

  useEffect(() => {
    const series = candleSeriesRef.current;

    const chart = chartRef.current;

    if (
      !series ||
      !chart ||
      !isValidCandle(liveCandle)
    ) {
      return;
    }

    const candle = toChartCandle(liveCandle);

    const lastTime = lastRenderedTimeRef.current;

    // Ignore out-of-order candles.

    if (
      lastTime !== null &&
      candle.time < lastTime
    ) {
      return;
    }

    liveCandlesRef.current.set(
      candle.time,
      candle
    );

    // Bound memory usage.

    while (liveCandlesRef.current.size > 5000) {
      const oldestTime =
        liveCandlesRef.current.keys().next().value;

      liveCandlesRef.current.delete(oldestTime);
    }

    // Update existing candle or append a new candle.

    series.update(candle);

    lastRenderedTimeRef.current = candle.time;

    if (!initializedRef.current) {
      chart.timeScale().fitContent();

      initializedRef.current = true;
    }

    // Do not fabricate live trading volume.

  }, [liveCandle, candles, height, showTime]);


  // ==========================================
  // 4. Reset visible chart range
  // ==========================================

  useEffect(() => {

    if (resetViewSignal === 0) {
      return;
    }

    const chart = chartRef.current;

    if (!chart) {
      return;
    }

    chart.timeScale().fitContent();

    chart.timeScale().scrollToRealTime();

  }, [resetViewSignal]);

  // ==========================================
  // 5. Render chart container
  // ==========================================

  return (
    <div className="relative">

      <div
        ref={containerRef}
        className="w-full min-w-0 overflow-hidden"
        style={{ height }}
      />

      {isHistoricalLoading && (
        <div
          role="status"
          className="pointer-events-none absolute inset-x-0 top-3 mx-auto w-fit rounded-md bg-background/90 px-3 py-1.5 text-xs text-text-secondary shadow"
        >
          Loading historical candles...
        </div>
      )}

    </div>
  );
}