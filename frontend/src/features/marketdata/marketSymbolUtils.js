export const MAX_BATCH_QUOTE_SYMBOLS = 50;


// ==========================================
// NORMALIZE SINGLE MARKET SYMBOL
// ==========================================

export function normalizeMarketSymbol(symbol) {

  if (typeof symbol !== 'string') {

    return '';
  }

  return symbol

    .trim()

    .toUpperCase()

    .replace(/-EQ$/, '');
}


// ==========================================
// NORMALIZE MULTIPLE MARKET SYMBOLS
// ==========================================

export function normalizeMarketSymbols(symbols = []) {

  if (!Array.isArray(symbols)) {

    return [];
  }

  return [

    ...new Set(

      symbols

        .map(normalizeMarketSymbol)

        .filter(Boolean)

    ),

  ].sort();
}


// ==========================================
// VALIDATE BATCH SYMBOLS
// ==========================================

export function validateBatchSymbols(symbols) {

  if (!Array.isArray(symbols) || symbols.length === 0) {

    throw new Error(
      'At least one market symbol is required'
    );
  }

  if (symbols.length > MAX_BATCH_QUOTE_SYMBOLS) {

    throw new Error(
      'Maximum 50 market symbols are allowed'
    );
  }

  for (const symbol of symbols) {

    if (
      typeof symbol !== 'string' ||
      !normalizeMarketSymbol(symbol) ||
      symbol.trim().length > 100
    ) {

      throw new Error('Invalid market symbol');
    }
  }
}