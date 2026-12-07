export const REALTIME_EVENTS = Object.freeze({
  STOCK_PRICE_UPDATED: 'STOCK_PRICE_UPDATED',

  ORDER_BOOK_UPDATED: 'ORDER_BOOK_UPDATED',

  TRADE_EXECUTED: 'TRADE_EXECUTED',

  ORDER_UPDATED: 'ORDER_UPDATED',

  WALLET_UPDATED: 'WALLET_UPDATED',

  PORTFOLIO_UPDATED: 'PORTFOLIO_UPDATED',
});

export const MARKET_CHANNELS = Object.freeze({
  PRICE: 'price',
  ORDER_BOOK: 'orderbook',
  TRADES: 'trades',
});

export const PRIVATE_CHANNELS = Object.freeze({
  ORDERS: 'orders',
  WALLET: 'wallet',
  PORTFOLIO: 'portfolio',
});