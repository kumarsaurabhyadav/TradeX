// ==========================================
// PORTFOLIO ALLOCATION MODES
// ==========================================

export const ALLOCATION_MODES = Object.freeze({

  INVESTED: 'INVESTED',

  MARKET: 'MARKET',

});


// ==========================================
// AMOUNT VALIDATION
// ==========================================

function toValidAmount(value) {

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

  const amount = Number(value);

  return Number.isFinite(amount) &&
    amount >= 0

    ? amount

    : null;

}


// ==========================================
// EMPTY ALLOCATION RESULT
// ==========================================

function createEmptyAllocation(
  mode,
  isComplete = true
) {

  return {

    mode,

    isComplete,

    totalValue: isComplete ? 0 : null,

    items: [],

    largestAllocation: null,

    unavailableHoldings: 0,

  };

}


// ==========================================
// CALCULATE PORTFOLIO ALLOCATION
// ==========================================

export function calculatePortfolioAllocation(

  holdings = [],

  mode = ALLOCATION_MODES.INVESTED

) {

  const selectedMode =

    mode === ALLOCATION_MODES.MARKET

      ? ALLOCATION_MODES.MARKET

      : ALLOCATION_MODES.INVESTED;


  if (!Array.isArray(holdings)) {

    return createEmptyAllocation(
      selectedMode,
      false
    );

  }


  // ==========================================
  // SELECT VALUATION FIELD
  // ==========================================

  const valueField =

    selectedMode === ALLOCATION_MODES.MARKET

      ? 'currentValue'

      : 'investedValue';


  // ==========================================
  // NORMALIZE HOLDINGS
  // ==========================================

  const normalizedHoldings = holdings.map(

    (holding, index) => {

      const value =

        selectedMode === ALLOCATION_MODES.MARKET &&
        holding?.valuationAvailable === false

          ? null

          : toValidAmount(
              holding?.[valueField]
            );


      return {

        holdingId:
          holding?.holdingId ?? index,

        symbol:
          holding?.symbol ?? 'UNKNOWN',

        companyName:
          holding?.companyName ??
          holding?.symbol ??
          'Unknown Stock',

        value,

        staleQuote:
          holding?.staleQuote === true,

      };

    }

  );


  // ==========================================
  // CHECK INCOMPLETE VALUATION
  // ==========================================

  const unavailableHoldings =
    normalizedHoldings.filter(

      (holding) => holding.value === null

    ).length;


  if (unavailableHoldings > 0) {

    return {

      ...createEmptyAllocation(
        selectedMode,
        false
      ),

      unavailableHoldings,

    };

  }


  // ==========================================
  // CALCULATE TOTAL VALUE
  // ==========================================

  const totalValue = normalizedHoldings.reduce(

    (total, holding) =>
      total + holding.value,

    0

  );


  if (!Number.isFinite(totalValue)) {

    return createEmptyAllocation(
      selectedMode,
      false
    );

  }


  if (totalValue === 0) {

    return createEmptyAllocation(
      selectedMode
    );

  }


  // ==========================================
  // CALCULATE INDIVIDUAL ALLOCATIONS
  // ==========================================

  const items = normalizedHoldings

    .filter(
      (holding) => holding.value > 0
    )

    .map((holding) => ({

      ...holding,

      percentage:

        (holding.value / totalValue) * 100,

    }))

    .sort(

      (first, second) =>
        second.value - first.value

    );


  // ==========================================
  // RETURN ALLOCATION SUMMARY
  // ==========================================

  return {

    mode: selectedMode,

    isComplete: true,

    totalValue,

    items,

    largestAllocation:
      items[0] ?? null,

    unavailableHoldings: 0,

  };

}