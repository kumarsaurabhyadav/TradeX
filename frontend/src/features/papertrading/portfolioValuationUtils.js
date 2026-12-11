import {
  normalizeMarketSymbol,
} from '../marketdata/marketSymbolUtils';

const MAX_QUOTE_AGE_MS = 30_000;


// ==========================================
// NUMBER VALIDATION
// ==========================================

function toNumber(value) {

  if (value == null || value === '') {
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
// QUOTE FRESHNESS
// ==========================================

function isSnapshotStale(holding, now, marketOpen) {

  if (!marketOpen || holding.staleQuote !== false) {
    return true;
  }

  const timestamp = Date.parse(
    holding.quoteFetchedAt ?? ''
  );

  if (!Number.isFinite(timestamp)) {
    return true;
  }

  const age = now - timestamp;

  return age < -5000 || age > MAX_QUOTE_AGE_MS;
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

  const marketPrice = toValidPrice(
    marketStock?.price
  );

  const snapshotPrice = toValidPrice(
    holding.currentPrice
  );

  const snapshotStale = isSnapshotStale(
    holding,
    now,
    marketOpen
  );

  const useMarketPrice =
    marketPrice !== null &&
    (
      marketStock.isStale === false ||
      snapshotPrice === null ||
      snapshotStale
    );

  const currentPrice = useMarketPrice
    ? marketPrice
    : snapshotPrice;

  const valuationAvailable =
    currentPrice !== null &&
    quantity !== null &&
    quantity >= 0 &&
    investedValue !== null &&
    investedValue >= 0;

  const valuationSource = useMarketPrice
    ? marketStock.source
    : snapshotPrice !== null
      ? 'SNAPSHOT'
      : null;

  const staleQuote =
    valuationAvailable &&
    (
      !marketOpen ||
      (
        useMarketPrice
          ? marketStock.isStale !== false
          : snapshotStale
      )
    );

  const currentValue = valuationAvailable
    ? roundMoney(currentPrice * quantity)
    : null;

  const unrealizedPnl = valuationAvailable
    ? roundMoney(currentValue - investedValue)
    : null;

  const returnPercentage =
    valuationAvailable && investedValue > 0
      ? roundMoney(
          (unrealizedPnl / investedValue) * 100
        )
      : null;

  const isLive =
    valuationAvailable &&
    marketOpen &&
    useMarketPrice &&
    marketStock.source === 'WEBSOCKET' &&
    marketStock.isFreshTick === true &&
    !staleQuote;

  return {

    ...holding,

    currentPrice,

    currentValue,

    unrealizedPnl,

    returnPercentage,

    valuationAvailable,

    staleQuote,

    valuationSource,

    isLive,

    quoteFetchedAt: useMarketPrice
      ? marketStock.source === 'WEBSOCKET'
        ? marketStock.exchangeTimestamp
        : marketStock.fetchedAt
      : holding.quoteFetchedAt,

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

  const marketStockMap = new Map();

  marketStocks.forEach((stock) => {

    const key = createInstrumentKey(
      stock.instrument?.exchange,
      stock.instrument?.token
    );

    if (key) {
      marketStockMap.set(key, stock);
    }

  });

  const holdings = (snapshot.holdings ?? [])
    .map((holding) => {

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

    });

  const totalHoldings = holdings.length;

  const valuedHoldings = holdings.filter(
    (holding) => holding.valuationAvailable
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

  const valuationComplete =
    unavailableHoldings === 0;

  const totalInvestedValue = toNumber(
    snapshot.totalInvestedValue
  );

  const totalRealizedPnl = toNumber(
    snapshot.totalRealizedPnl
  );

  const totalCurrentValue = valuationComplete

    ? roundMoney(
        holdings.reduce(
          (total, holding) =>
            total + holding.currentValue,
          0
        )
      )

    : null;

  const totalUnrealizedPnl = valuationComplete

    ? roundMoney(
        holdings.reduce(
          (total, holding) =>
            total + holding.unrealizedPnl,
          0
        )
      )

    : null;

  const totalPnl =
    totalRealizedPnl !== null &&
    totalUnrealizedPnl !== null

      ? roundMoney(
          totalRealizedPnl +
          totalUnrealizedPnl
        )

      : null;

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

  return {

    ...snapshot,

    holdings,

    totalHoldings,

    valuedHoldings,

    unavailableHoldings,

    staleHoldings,

    liveHoldings,

    totalInvestedValue,

    totalCurrentValue,

    totalUnrealizedPnl,

    totalRealizedPnl,

    totalPnl,

    returnPercentage,

    valuationComplete,

    containsStaleQuotes: staleHoldings > 0,

    hasLiveValuation: liveHoldings > 0,

    isFullyLive:
      totalHoldings > 0 &&
      liveHoldings === totalHoldings,

    clientCalculatedAt:
      new Date(now).toISOString(),

  };
}


// ==========================================
// EXTRACT PORTFOLIO SYMBOLS
// ==========================================

export function getPortfolioSymbols(snapshot) {

  return [

    ...new Set(

      (snapshot?.holdings ?? [])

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