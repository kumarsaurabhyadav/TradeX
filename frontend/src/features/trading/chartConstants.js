export const CHART_SYMBOLS = [
  'RELIANCE',
  'TCS',
  'INFY',
  'HDFCBANK',
  'SBIN',
];

export const DEFAULT_CHART_SYMBOL = 'HDFCBANK';

export const DEFAULT_CHART_TIMEFRAME = '5m';

export const CHART_TIMEFRAMES = [
  {
    label: '1m',
    interval: 'ONE_MINUTE',
    seconds: 60,
    lookbackDays: 3,
  },
  {
    label: '5m',
    interval: 'FIVE_MINUTE',
    seconds: 300,
    lookbackDays: 7,
  },
  {
    label: '15m',
    interval: 'FIFTEEN_MINUTE',
    seconds: 900,
    lookbackDays: 15,
  },
  {
    label: '30m',
    interval: 'THIRTY_MINUTE',
    seconds: 1800,
    lookbackDays: 30,
  },
  {
    label: '1H',
    interval: 'ONE_HOUR',
    seconds: 3600,
    lookbackDays: 60,
  },
  {
    label: '1D',
    interval: 'ONE_DAY',
    seconds: 86400,
    lookbackDays: 365,
  },
];

export const CHART_COLORS = {
  background: '#161a1d',
  text: '#89939f',
  grid: '#22282e',
  border: '#30363d',
  bullish: '#00c896',
  bearish: '#ef5350',
  bullishVolume: 'rgba(0, 200, 150, 0.35)',
  bearishVolume: 'rgba(239, 83, 80, 0.35)',
};

export const MARKET_SESSION = {
  OPEN_HOUR: 9,
  OPEN_MINUTE: 15,
  CLOSE_HOUR: 15,
  CLOSE_MINUTE: 30,
};

export const IST_OFFSET_SECONDS = 19800;

export const MAX_LIVE_TICK_AGE_MS = 30000;

export const MARKET_TIMEZONE = 'Asia/Kolkata';