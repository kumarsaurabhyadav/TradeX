import { apiClient } from '../../services/api/apiClient';

import { ENDPOINTS } from '../../constants/endpoints';

import { DEFAULT_CANDLE_INTERVAL } from './marketDataConstants';
import {
  normalizeMarketSymbols,
  validateBatchSymbols,
} from './marketSymbolUtils';


function normalizeSymbol(symbol) {

  if (typeof symbol !== 'string' || !symbol.trim()) {

    throw new Error('Stock symbol is required');

  }

  return symbol.trim().toUpperCase();
}


// ==============================
// GET STOCK QUOTE
// ==============================

export async function getMarketQuote(symbol, signal) {

  const response = await apiClient.get(

    ENDPOINTS.MARKET_DATA.QUOTE(
      normalizeSymbol(symbol)
    ),

    { signal }

  );

  return response.data;
}

// ==========================================
// GET BATCH MARKET QUOTES
// ==========================================

export async function getBatchMarketQuotes(

  symbols,

  signal

) {

  validateBatchSymbols(symbols);

  const normalizedSymbols =
    normalizeMarketSymbols(symbols);


  const response = await apiClient.post(

    ENDPOINTS.MARKET_DATA.BATCH_QUOTES,

    {

      symbols: normalizedSymbols,

    },

    {

      signal,

    }

  );


  return response.data;
}


// ==============================
// GET STOCK INSTRUMENT
// ==============================

export async function getMarketInstrument(symbol, signal) {

  const response = await apiClient.get(

    ENDPOINTS.MARKET_DATA.INSTRUMENT(
      normalizeSymbol(symbol)
    ),

    { signal }

  );

  return response.data;
}


// ==============================
// GET HISTORICAL CANDLES
// ==============================

export async function getHistoricalCandles({

  symbol,

  interval = DEFAULT_CANDLE_INTERVAL,

  from,

  to,

  signal,

}) {

  if (!from || !to) {

    throw new Error(
      'Historical date range is required'
    );

  }

  const response = await apiClient.get(

    ENDPOINTS.MARKET_DATA.HISTORY(
      normalizeSymbol(symbol)
    ),

    {

      params: {
        interval,
        from,
        to,
      },

      signal,

    }

  );

  return response.data;
}


// ==============================
// GET LATEST MARKET TICK
// ==============================

export async function getLatestMarketTick(symbol, signal) {

  const response = await apiClient.get(

    ENDPOINTS.MARKET_DATA.TICK(
      normalizeSymbol(symbol)
    ),

    { signal }

  );

  return response.data;
}


// ==============================
// GET ALL MARKET TICKS
// ==============================

export async function getAllMarketTicks(signal) {

  const response = await apiClient.get(

    ENDPOINTS.MARKET_DATA.ALL_TICKS,

    { signal }

  );

  return response.data;
}


// ==============================
// ADMIN STREAM MANAGEMENT
// ==============================

export async function connectMarketProvider() {

  const response = await apiClient.post(

    ENDPOINTS.MARKET_DATA.CONNECT_PROVIDER

  );

  return response.data;
}


export async function connectMarketStream() {

  const response = await apiClient.post(

    ENDPOINTS.MARKET_DATA.STREAM_CONNECT

  );

  return response.data;
}


export async function disconnectMarketStream() {

  const response = await apiClient.post(

    ENDPOINTS.MARKET_DATA.STREAM_DISCONNECT

  );

  return response.data;
}


export async function subscribeMarketInstrument(symbol) {

  const response = await apiClient.post(

    ENDPOINTS.MARKET_DATA.STREAM_SUBSCRIBE(
      normalizeSymbol(symbol)
    )

  );

  return response.data;
}


export async function unsubscribeMarketInstrument(symbol) {

  const response = await apiClient.post(

    ENDPOINTS.MARKET_DATA.STREAM_UNSUBSCRIBE(
      normalizeSymbol(symbol)
    )

  );

  return response.data;
}


// ==============================
// SEARCH MARKET INSTRUMENTS
// ==============================

export async function searchMarketInstruments({
  search = '',
  page = 0,
  size = 20,
  signal,
} = {}) {

  const response = await apiClient.get(

    ENDPOINTS.MARKET_DATA.INSTRUMENTS,

    {
      params: {
        search: search.trim(),
        page,
        size,
      },

      signal,
    }

  );

  return response.data;
}

// ==============================
// GET MARKET STREAM STATUS
// ==============================

export async function getMarketStreamStatus(signal) {

  const response = await apiClient.get(

    ENDPOINTS.MARKET_DATA.STREAM_STATUS,

    { signal }

  );

  return response.data;
}

export async function ensureMarketSubscription(
  symbol,
  signal
) {
  const normalizedSymbol = normalizeSymbol(symbol);

  const response = await apiClient.post(
    `/marketdata/stream/ensure/${encodeURIComponent(
      normalizedSymbol
    )}`,
    null,
    { signal }
  );

  return response.data;
}