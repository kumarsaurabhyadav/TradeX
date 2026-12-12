import {
  normalizeMarketSymbol,
} from '../marketdata/marketSymbolUtils';


// ==========================================
// CONFIGURATION
// ==========================================

const MAX_QUOTE_AGE_MS = 30_000;

const MAX_FUTURE_OFFSET_MS = 5_000;


// ==========================================
// NUMBER VALIDATION
// ==========================================

function toNumber(value) {

  if (
    value == null ||
    typeof value === 'boolean' ||
    (
      typeof value === 'string' &&
      value.trim() === ''
    )
  ) {
    return null;
  }

  const number = Number(value);

  return Number.isFinite(number)
    ? number
    : null;
}


function toValidPrice(value) {

  const price = toNumber(value);

  return price !== null && price > 0
    ? price
    : null;
}


function roundMoney(value) {

  return Math.round(value * 100) / 100;
}


// ==========================================
// INSTRUMENT IDENTITY
// ==========================================

function createInstrumentKey(exchange, token) {

  if (!exchange || token == null) {
    return null;
  }

  return `${exchange}:${token}`;
}


// ==========================================
// TIMESTAMP VALIDATION
// ==========================================

function getValidTimestamp(value, now) {

  if (!value) {
    return null;
  }

  const timestamp = Date.parse(value);

  if (!Number.isFinite(timestamp)) {
    return null;
  }

  if (timestamp > now + MAX_FUTURE_OFFSET_MS) {
    return null;
  }

  return timestamp;
}


// ==========================================
// QUOTE FRESHNESS
// ==========================================

function isFreshTimestamp(timestamp, now) {

  if (timestamp === null) {
    return false;
  }

  const age = now - timestamp;

  return (
    age >= -MAX_FUTURE_OFFSET_MS &&
    age <= MAX_QUOTE_AGE_MS
  );
}


// ==========================================
// SNAPSHOT PRICE CANDIDATE
// ==========================================

function createSnapshotCandidate(
  holding,
  now,
  marketOpen
) {

  const price = toValidPrice(
    holding.currentPrice
  );

  if (price === null) {
    return null;
  }

  const timestamp = getValidTimestamp(
    holding.quoteFetchedAt,
    now
  );

  const isFresh = Boolean(

    marketOpen &&

    holding.staleQuote === false &&

    isFreshTimestamp(timestamp, now)

  );

  return {

    price,

    timestamp,

    source: 'SNAPSHOT',

    isFresh,

    isLive: false,

    quoteFetchedAt:
      timestamp !== null
        ? holding.quoteFetchedAt
        : null,

  };

}


// ==========================================
// MARKET PRICE CANDIDATE
// ==========================================

function createMarketCandidate(
  marketStock,
  now,
  marketOpen
) {

  const price = toValidPrice(
    marketStock?.price
  );

  if (price === null) {
    return null;
  }

  const source = marketStock.source;

  if (
    source !== 'WEBSOCKET' &&
    source !== 'REST'
  ) {
    return null;
  }

  const quoteFetchedAt =
    source === 'WEBSOCKET'

      ? marketStock.exchangeTimestamp

      : marketStock.fetchedAt;

  const timestamp = getValidTimestamp(
    quoteFetchedAt,
    now
  );

  const isFresh = Boolean(

    marketOpen &&

    marketStock.isStale === false &&

    isFreshTimestamp(timestamp, now) &&

    (
      source !== 'WEBSOCKET' ||
      marketStock.isFreshTick === true
    )

  );

  return {

    price,

    timestamp,

    source,

    isFresh,

    isLive:
      isFresh &&
      source === 'WEBSOCKET',

    quoteFetchedAt:
      timestamp !== null
        ? quoteFetchedAt
        : null,

  };

}


// ==========================================
// SELECT BEST AVAILABLE PRICE
// ==========================================

function selectBestPrice(
  snapshotCandidate,
  marketCandidate
) {

  if (!snapshotCandidate) {
    return marketCandidate;
  }

  if (!marketCandidate) {
    return snapshotCandidate;
  }


  // Prefer fresh data over stale data.

  if (
    snapshotCandidate.isFresh !==
    marketCandidate.isFresh
  ) {

    return marketCandidate.isFresh

      ? marketCandidate

      : snapshotCandidate;

  }


  // Prefer a fresh WebSocket price.

  if (marketCandidate.isLive) {

    return marketCandidate;

  }


  // Prefer candidates with valid timestamps.

  if (
    snapshotCandidate.timestamp === null &&
    marketCandidate.timestamp !== null
  ) {

    return marketCandidate;

  }

  if (
    marketCandidate.timestamp === null &&
    snapshotCandidate.timestamp !== null
  ) {

    return snapshotCandidate;

  }


  // When both timestamps are available,
  // select the newer candidate.

  if (
    snapshotCandidate.timestamp !== null &&
    marketCandidate.timestamp !== null &&
    marketCandidate.timestamp >
      snapshotCandidate.timestamp
  ) {

    return marketCandidate;

  }


  // Preserve backend snapshot when timestamps
  // are equal or unavailable.

  return snapshotCandidate;

}


// ==========================================
// SINGLE HOLDING VALUATION
// ==========================================

export function calculateLiveHolding(
  holding,
  marketStock,
  now,
  marketOpen
) {

  const quantity = toNumber(
    holding.totalQuantity
  );

  const investedValue = toNumber(
    holding.investedValue
  );


  const snapshotCandidate =
    createSnapshotCandidate(

      holding,

      now,

      marketOpen

    );


  const marketCandidate =
    createMarketCandidate(

      marketStock,

      now,

      marketOpen

    );


  const selectedPrice = selectBestPrice(

    snapshotCandidate,

    marketCandidate

  );


  const currentPrice =
    selectedPrice?.price ?? null;


  // ==========================================
  // VALIDATE HOLDING
  // ==========================================

  const validHolding =

    quantity !== null &&

    Number.isInteger(quantity) &&

    quantity >= 0 &&

    investedValue !== null &&

    investedValue >= 0;


  const valuationAvailable =

    validHolding &&

    (
      quantity === 0 ||
      currentPrice !== null
    );


  // ==========================================
  // FINANCIAL CALCULATIONS
  // ==========================================

  const currentValue = valuationAvailable

    ? quantity === 0

      ? 0

      : roundMoney(currentPrice * quantity)

    : null;


  const unrealizedPnl = valuationAvailable

    ? roundMoney(
        currentValue - investedValue
      )

    : null;


  const returnPercentage =

    valuationAvailable &&
    investedValue > 0

      ? roundMoney(

          (
            unrealizedPnl /
            investedValue
          ) * 100

        )

      : null;


  // ==========================================
  // VALUATION STATUS
  // ==========================================

  const staleQuote = Boolean(

    valuationAvailable &&

    quantity > 0 &&

    selectedPrice &&

    !selectedPrice.isFresh

  );


  const isLive = Boolean(

    valuationAvailable &&

    quantity > 0 &&

    selectedPrice?.isLive

  );


  return {

    ...holding,

    currentPrice,

    currentValue,

    unrealizedPnl,

    returnPercentage,

    valuationAvailable,

    staleQuote,

    valuationSource:
      selectedPrice?.source ?? null,

    isLive,

    quoteFetchedAt:
      selectedPrice?.quoteFetchedAt ?? null,

  };

}


// ==========================================
// COMPLETE PORTFOLIO VALUATION
// ==========================================

export function calculateLivePortfolio(
  snapshot,
  marketStocks = [],
  {
    now = Date.now(),
    marketOpen = false,
  } = {}
) {

  if (!snapshot) {
    return undefined;
  }


  // ==========================================
  // INDEX MARKET DATA
  // ==========================================

  const marketStockMap = new Map();

  const validMarketStocks =
    Array.isArray(marketStocks)
      ? marketStocks
      : [];


  validMarketStocks.forEach((stock) => {

    const key = createInstrumentKey(

      stock?.instrument?.exchange,

      stock?.instrument?.token

    );

    if (key) {

      marketStockMap.set(key, stock);

    }

  });


  // ==========================================
  // CALCULATE INDIVIDUAL HOLDINGS
  // ==========================================

  const snapshotHoldings =
    Array.isArray(snapshot.holdings)
      ? snapshot.holdings
      : [];


  const holdings = snapshotHoldings.map(

    (holding) => {

      const key = createInstrumentKey(

        holding.exchange,

        holding.symbolToken

      );


      const marketStock = key

        ? marketStockMap.get(key)

        : undefined;


      return calculateLiveHolding(

        holding,

        marketStock,

        now,

        marketOpen

      );

    }

  );


  // ==========================================
  // HOLDING COUNTS
  // ==========================================

  const totalHoldings =
    holdings.length;


  const valuedHoldings = holdings.filter(

    (holding) =>
      holding.valuationAvailable

  ).length;


  const unavailableHoldings =

    totalHoldings - valuedHoldings;


  const staleHoldings = holdings.filter(

    (holding) =>

      holding.valuationAvailable &&

      holding.staleQuote

  ).length;


  const liveHoldings = holdings.filter(

    (holding) => holding.isLive

  ).length;


  const activeHoldings = holdings.filter(

    (holding) =>
      Number(holding.totalQuantity) > 0

  ).length;


  const valuationComplete =

    Array.isArray(snapshot.holdings) &&

    unavailableHoldings === 0;


  // ==========================================
  // AUTHORITATIVE BACKEND VALUES
  // ==========================================

  const totalInvestedValue = toNumber(

    snapshot.totalInvestedValue

  );


  const totalRealizedPnl = toNumber(

    snapshot.totalRealizedPnl

  );


  // ==========================================
  // CURRENT PORTFOLIO VALUE
  // ==========================================

  const totalCurrentValue = valuationComplete

    ? roundMoney(

        holdings.reduce(

          (total, holding) =>

            total + holding.currentValue,

          0

        )

      )

    : null;


  // ==========================================
  // UNREALIZED PROFIT AND LOSS
  // ==========================================

  const totalUnrealizedPnl = valuationComplete

    ? roundMoney(

        holdings.reduce(

          (total, holding) =>

            total + holding.unrealizedPnl,

          0

        )

      )

    : null;


  // ==========================================
  // TOTAL PROFIT AND LOSS
  // ==========================================

  const totalPnl =

    totalRealizedPnl !== null &&

    totalUnrealizedPnl !== null

      ? roundMoney(

          totalRealizedPnl +

          totalUnrealizedPnl

        )

      : null;


  // ==========================================
  // HOLDINGS RETURN
  // ==========================================

  const returnPercentage =

    totalInvestedValue !== null &&

    totalInvestedValue > 0 &&

    totalUnrealizedPnl !== null

      ? roundMoney(

          (

            totalUnrealizedPnl /

            totalInvestedValue

          ) * 100

        )

      : null;


  // ==========================================
  // RETURN PORTFOLIO
  // ==========================================

  return {

    ...snapshot,

    holdings,

    totalHoldings,

    valuedHoldings,

    unavailableHoldings,

    staleHoldings,

    liveHoldings,

    activeHoldings,

    totalInvestedValue,

    totalCurrentValue,

    totalUnrealizedPnl,

    totalRealizedPnl,

    totalPnl,

    returnPercentage,

    valuationComplete,

    containsStaleQuotes:
      staleHoldings > 0,

    hasLiveValuation:
      liveHoldings > 0,

    isFullyLive:

      valuationComplete &&

      activeHoldings > 0 &&

      liveHoldings === activeHoldings,

    clientCalculatedAt:
      new Date(now).toISOString(),

  };

}


// ==========================================
// EXTRACT PORTFOLIO SYMBOLS
// ==========================================

export function getPortfolioSymbols(snapshot) {

  const holdings =
    Array.isArray(snapshot?.holdings)

      ? snapshot.holdings

      : [];


  return [

    ...new Set(

      holdings

        .filter(

          (holding) =>

            Number(holding.totalQuantity) > 0

        )

        .map(

          (holding) =>

            normalizeMarketSymbol(
              holding.symbol
            )

        )

        .filter(Boolean)

    ),

  ];

}