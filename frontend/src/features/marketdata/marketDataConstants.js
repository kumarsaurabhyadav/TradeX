export const CANDLE_INTERVALS = Object.freeze({

  ONE_MINUTE: 'ONE_MINUTE',

  THREE_MINUTE: 'THREE_MINUTE',

  FIVE_MINUTE: 'FIVE_MINUTE',

  TEN_MINUTE: 'TEN_MINUTE',

  FIFTEEN_MINUTE: 'FIFTEEN_MINUTE',

  THIRTY_MINUTE: 'THIRTY_MINUTE',

  ONE_HOUR: 'ONE_HOUR',

  ONE_DAY: 'ONE_DAY',

});


export const CHART_INTERVAL_OPTIONS = [

  { label: '1m', value: CANDLE_INTERVALS.ONE_MINUTE },

  { label: '3m', value: CANDLE_INTERVALS.THREE_MINUTE },

  { label: '5m', value: CANDLE_INTERVALS.FIVE_MINUTE },

  { label: '10m', value: CANDLE_INTERVALS.TEN_MINUTE },

  { label: '15m', value: CANDLE_INTERVALS.FIFTEEN_MINUTE },

  { label: '30m', value: CANDLE_INTERVALS.THIRTY_MINUTE },

  { label: '1H', value: CANDLE_INTERVALS.ONE_HOUR },

  { label: '1D', value: CANDLE_INTERVALS.ONE_DAY },

];


export const DEFAULT_MARKET_SYMBOL = 'RELIANCE';

export const DEFAULT_CANDLE_INTERVAL =
  CANDLE_INTERVALS.FIVE_MINUTE;


export const MARKET_EXCHANGE = 'NSE';

export const MARKET_TIMEZONE = 'Asia/Kolkata';


export const DEFAULT_WATCHLIST = [

  'RELIANCE',

  'TCS',

  'INFY',

  'HDFCBANK',

  'SBIN',

];