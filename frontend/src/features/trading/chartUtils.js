import {
  CHART_COLORS,
  MARKET_TIMEZONE,
  MARKET_SESSION,
  IST_OFFSET_SECONDS,
  MAX_LIVE_TICK_AGE_MS,
} from './chartConstants';


// Convert date into Angel One request format

export function formatMarketDate(date) {
  const formatter = new Intl.DateTimeFormat('en-GB', {
    timeZone: MARKET_TIMEZONE,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  });

  const parts = Object.fromEntries(
    formatter
      .formatToParts(date)
      .map(({ type, value }) => [type, value])
  );

  return (
    `${parts.year}-${parts.month}-${parts.day}T` +
    `${parts.hour}:${parts.minute}`
  );
}


// Generate dynamic historical date range

export function getHistoricalDateRange(lookbackDays) {
  const CACHE_WINDOW_MS = 5 * 60 * 1000;

  const currentTime = Date.now();

  const normalizedTime =
    Math.floor(currentTime / CACHE_WINDOW_MS) *
    CACHE_WINDOW_MS;

  const to = new Date(normalizedTime);

  const from = new Date(
    normalizedTime - lookbackDays * 86400000
  );

  return {
    from: formatMarketDate(from),
    to: formatMarketDate(to),
  };
}


// Convert backend timestamp into Unix seconds

export function toChartTimestamp(timestamp) {
  const milliseconds = Date.parse(timestamp);

  if (!Number.isFinite(milliseconds)) {
    return null;
  }

  return Math.floor(milliseconds / 1000);
}


// Normalize backend historical candles

export function normalizeHistoricalCandles(candles = []) {
  if (!Array.isArray(candles)) {
    return [];
  }

  const uniqueCandles = new Map();

  for (const candle of candles) {
    const time = toChartTimestamp(candle.timestamp);

    const open = Number(candle.open);
    const high = Number(candle.high);
    const low = Number(candle.low);
    const close = Number(candle.close);
    const volume = Number(candle.volume);

    if (
      time === null ||
      ![open, high, low, close, volume].every(Number.isFinite) ||
      Math.min(open, high, low, close) <= 0 ||
      high < Math.max(open, close, low) ||
      low > Math.min(open, close) ||
      volume < 0
    ) {
      continue;
    }

    uniqueCandles.set(time, {
      time,
      open,
      high,
      low,
      close,
      volume,
    });
  }

  return Array.from(uniqueCandles.values()).sort(
    (a, b) => a.time - b.time
  );
}


// Convert OHLCV data into histogram data

export function createVolumeData(candles) {
  return candles
    .filter((candle) => Number.isFinite(candle.volume))
    .map((candle) => ({
      time: candle.time,
      value: candle.volume,
      color:
        candle.close >= candle.open
          ? CHART_COLORS.bullishVolume
          : CHART_COLORS.bearishVolume,
    }));
}


// Format chart timestamps in Indian market timezone

export function formatChartTime(time) {
  return new Intl.DateTimeFormat('en-IN', {
    timeZone: MARKET_TIMEZONE,
    day: '2-digit',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }).format(new Date(time * 1000));
}


export function formatTickAge(ageMs) {

  if (
    !Number.isFinite(ageMs) ||
    ageMs < 0
  ) {
    return null;
  }

  if (ageMs < 1000) {
    return `${Math.round(ageMs)}ms`;
  }

  return `${(ageMs / 1000).toFixed(1)}s`;

}

export function getCandleStartTime(
  timestamp,
  intervalSeconds
) {
  const tickTime = toChartTimestamp(timestamp);

  if (
    tickTime === null ||
    !Number.isFinite(intervalSeconds) ||
    intervalSeconds <= 0
  ) {
    return null;
  }

  const localTime = tickTime + IST_OFFSET_SECONDS;

  const dayStart =
    Math.floor(localTime / 86400) * 86400;

  const sessionStart =
    dayStart +
    MARKET_SESSION.OPEN_HOUR * 3600 +
    MARKET_SESSION.OPEN_MINUTE * 60;

  const sessionEnd =
    dayStart +
    MARKET_SESSION.CLOSE_HOUR * 3600 +
    MARKET_SESSION.CLOSE_MINUTE * 60;

  const day = new Date(localTime * 1000).getUTCDay();

  // Regular weekday trading sessions only.
  if (
    day === 0 ||
    day === 6 ||
    localTime < sessionStart ||
    localTime >= sessionEnd
  ) {
    return null;
  }

  // Daily candle.
  if (intervalSeconds === 86400) {
    return dayStart - IST_OFFSET_SECONDS;
  }

  const elapsedSeconds = localTime - sessionStart;

  const bucket =
    Math.floor(elapsedSeconds / intervalSeconds);

  return (
    sessionStart +
    bucket * intervalSeconds -
    IST_OFFSET_SECONDS
  );
}

export function isValidLiveTick(tick) {
  if (!tick) {
    return false;
  }

  const price = Number(tick.lastTradedPrice);

  const timestamp = Date.parse(
    tick.exchangeTimestamp
  );

  if (
    !Number.isFinite(price) ||
    price <= 0 ||
    !Number.isFinite(timestamp)
  ) {
    return false;
  }

  const age = Date.now() - timestamp;

  return (
    age >= -5000 &&
    age <= MAX_LIVE_TICK_AGE_MS
  );
}

export function aggregateLiveCandle(
  previousCandle,
  tick,
  intervalSeconds
) {
  if (!isValidLiveTick(tick)) {
    return null;
  }

  const candleTime = getCandleStartTime(
    tick.exchangeTimestamp,
    intervalSeconds
  );

  if (candleTime === null) {
    return null;
  }

  const price = Number(tick.lastTradedPrice);

  // Ignore ticks belonging to older candles.
  if (
    previousCandle &&
    candleTime < previousCandle.time
  ) {
    return null;
  }

  // Update existing candle.
  if (
    previousCandle &&
    candleTime === previousCandle.time
  ) {
    return {
      ...previousCandle,

      high: Math.max(
        previousCandle.high,
        price
      ),

      low: Math.min(
        previousCandle.low,
        price
      ),

      close: price,
    };
  }

  // Create a new candle.
  return {
    time: candleTime,
    open: price,
    high: price,
    low: price,
    close: price,

    // LTP feed does not provide actual traded volume.
    volume: null,
  };
}