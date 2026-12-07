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


export default function CandlestickChart({
  candles = [],
  liveCandle = null,
  height = 420,
  showTime = true,
}) {

  const containerRef = useRef(null);

  const chartRef = useRef(null);

  const candleSeriesRef = useRef(null);

  const volumeSeriesRef = useRef(null);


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

        tickMarkFormatter: (time, type) => {

          const date = new Date(time * 1000);

          const options = type >= 3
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


    // Candlestick series

    const candleSeries = chart.addSeries(
      CandlestickSeries,
      {
        upColor: CHART_COLORS.bullish,

        downColor: CHART_COLORS.bearish,

        borderUpColor: CHART_COLORS.bullish,

        borderDownColor: CHART_COLORS.bearish,

        wickUpColor: CHART_COLORS.bullish,

        wickDownColor: CHART_COLORS.bearish,
      }
    );


    // Volume histogram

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


    // Store chart references

    chartRef.current = chart;

    candleSeriesRef.current = candleSeries;

    volumeSeriesRef.current = volumeSeries;


    // Responsive chart

    const resizeObserver = new ResizeObserver(
      ([entry]) => {

        chart.applyOptions({
          width: Math.floor(
            entry.contentRect.width
          ),
        });

      }
    );

    resizeObserver.observe(container);


    // Cleanup

    return () => {

      resizeObserver.disconnect();

      chart.remove();

      chartRef.current = null;

      candleSeriesRef.current = null;

      volumeSeriesRef.current = null;

    };

  }, [height, showTime]);


  // ==========================================
  // 2. Load historical candles
  // ==========================================

  useEffect(() => {

    if (
      !candleSeriesRef.current ||
      !volumeSeriesRef.current
    ) {
      return;
    }

    candleSeriesRef.current.setData(
      candles.map(
        ({ time, open, high, low, close }) => ({
          time,
          open,
          high,
          low,
          close,
        })
      )
    );

    volumeSeriesRef.current.setData(
      createVolumeData(candles)
    );

    if (candles.length > 0) {

      chartRef.current?.timeScale().fitContent();

    }

  }, [candles, height, showTime]);


  // ==========================================
  // 3. Update live candle
  // ==========================================

  useEffect(() => {

    if (
      !candleSeriesRef.current ||
      !liveCandle
    ) {
      return;
    }

    const {
      time,
      open,
      high,
      low,
      close,
    } = liveCandle;


    // Validate candle values

    if (
      ![time, open, high, low, close]
        .every(Number.isFinite)
    ) {
      return;
    }


    const series = candleSeriesRef.current;

    const existingData = series.data();

    const lastCandle =
      existingData[existingData.length - 1];


    // Ignore older candles

    if (
      lastCandle &&
      time < lastCandle.time
    ) {
      return;
    }


    // Update current candle or create new candle

    series.update({
      time,
      open,
      high,
      low,
      close,
    });

  }, [
    liveCandle,
    candles,
    height,
    showTime,
  ]);


  // ==========================================
  // 4. Render chart container
  // ==========================================

  return (

    <div
      ref={containerRef}
      className="w-full min-w-0 overflow-hidden"
      style={{ height }}
    />

  );

}