export const ENDPOINTS = {
  AUTH: {
    LOGIN: '/auth/login',
    REGISTER: '/auth/register',
  },

  USER: {
    ME: '/users/me',
  },

  STOCKS: {
    ALL: '/stocks',

    BY_SYMBOL: (symbol) =>
      `/stocks/${encodeURIComponent(symbol)}`,

    BY_STATUS: (status) =>
      `/stocks/status/${encodeURIComponent(status)}`,
  },

  ORDERS: {
    ALL: '/orders',

    PLACE: '/orders',

    BY_ID: (id) => `/orders/${id}`,

    CANCEL: (id) => `/orders/${id}/cancel`,
  },

  WALLET: {
    ME: '/wallet',
  },

  PORTFOLIO: {
    ME: '/portfolio',

    HOLDINGS: '/portfolio/holdings',

    HOLDING: (stockId) =>
      `/portfolio/holdings/${stockId}`,
  },

  ORDER_BOOK: {
    BY_SYMBOL: (symbol) =>
      `/orderbook/${encodeURIComponent(symbol)}`,
  },

  TRADES: {
    ME: '/trades/me',

    BY_ID: (tradeId) =>
      `/trades/${tradeId}`,

    BY_ORDER: (orderId) =>
      `/trades/order/${orderId}`,

    MARKET: (symbol) =>
      `/trades/market/${encodeURIComponent(symbol)}`,
  },

  MARKET_DATA: {

  CONNECT_PROVIDER: '/marketdata/angelone/connect',

  QUOTE: (symbol) =>
    `/marketdata/quote/${encodeURIComponent(symbol)}`,

  INSTRUMENTS: '/marketdata/instruments',
  INSTRUMENT: (symbol) =>
    `/marketdata/instruments/${encodeURIComponent(symbol)}`,
  
  BATCH_QUOTES: '/marketdata/quotes/batch',
  INSTRUMENT_COUNT: '/marketdata/instruments/count',

  REFRESH_INSTRUMENTS: '/marketdata/instruments/refresh',

  HISTORY: (symbol) =>
    `/marketdata/history/${encodeURIComponent(symbol)}`,

  STREAM_CONNECT: '/marketdata/stream/connect',

  STREAM_DISCONNECT: '/marketdata/stream/disconnect',

  STREAM_STATUS: '/marketdata/stream/status',

  STREAM_SUBSCRIBE: (symbol) =>
    `/marketdata/stream/subscribe/${encodeURIComponent(symbol)}`,

  STREAM_UNSUBSCRIBE: (symbol) =>
    `/marketdata/stream/unsubscribe/${encodeURIComponent(symbol)}`,

  TICK: (symbol) =>
    `/marketdata/stream/tick/${encodeURIComponent(symbol)}`,

  ALL_TICKS: '/marketdata/stream/ticks',
},

  SYSTEM: {
    HEALTH: '/health',
    INFO: '/info',
  },
};