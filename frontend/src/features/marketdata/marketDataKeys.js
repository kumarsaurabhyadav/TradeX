import {
  normalizeMarketSymbols,
} from './marketSymbolUtils';

function normalizeSymbol(symbol) {

  return typeof symbol === 'string'

    ? symbol.trim().toUpperCase()

    : '';
}


export const marketDataKeys = {

  all: ['marketdata'],

  quotes: () => [
    ...marketDataKeys.all,
    'quotes',
  ],

  quote: (symbol) => [
    ...marketDataKeys.quotes(),
    normalizeSymbol(symbol),
  ],
  batchQuotes: (symbols = []) => [

  ...marketDataKeys.quotes(),

  'batch',

  normalizeMarketSymbols(symbols),

],

  instrument: (symbol) => [
    ...marketDataKeys.all,
    'instrument',
    normalizeSymbol(symbol),
  ],

  instruments: () => [
  ...marketDataKeys.all,
  'instruments',
],

instrumentSearch: (search, page, size) => [
  ...marketDataKeys.instruments(),
  {
    search: normalizeSymbol(search),
    page,
    size,
  },
],

  history: (symbol, interval, from, to) => [

    ...marketDataKeys.all,

    'history',

    normalizeSymbol(symbol),

    interval,

    from,

    to,

  ],

  tick: (symbol) => [
    ...marketDataKeys.all,
    'tick',
    normalizeSymbol(symbol),
  ],

  allTicks: () => [
    ...marketDataKeys.all,
    'ticks',
  ],

  streamStatus: () => [
    ...marketDataKeys.all,
    'stream-status',
  ],

};