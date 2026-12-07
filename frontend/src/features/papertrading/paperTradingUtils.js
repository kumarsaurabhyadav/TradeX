export const ORDER_SIDES = Object.freeze({
  BUY: 'BUY',
  SELL: 'SELL',
});

export const ORDER_TYPES = Object.freeze({
  MARKET: 'MARKET',
  LIMIT: 'LIMIT',
});

export const ORDER_STATUSES = Object.freeze({
  PENDING: 'PENDING',
  OPEN: 'OPEN',
  FILLED: 'FILLED',
  CANCELLED: 'CANCELLED',
  REJECTED: 'REJECTED',
});

export const MAX_ORDER_QUANTITY = 100000;


export function formatCurrency(value) {
  if (
    value === null ||
    value === undefined ||
    value === ''
  ) {
    return '—';
  }

  const amount = Number(value);

  if (!Number.isFinite(amount)) {
    return '—';
  }

  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(amount);
}


export function calculateOrderValue(price, quantity) {
  const numericPrice = Number(price);
  const numericQuantity = Number(quantity);

  if (
    !Number.isFinite(numericPrice) ||
    !Number.isSafeInteger(numericQuantity) ||
    numericPrice <= 0 ||
    numericQuantity <= 0
  ) {
    return null;
  }

  const value = numericPrice * numericQuantity;

  return Number.isFinite(value) ? value : null;
}


export function createClientOrderId() {
  return globalThis.crypto.randomUUID();
}


export function validateOrderForm({
  symbol,
  side,
  orderType,
  quantity,
  limitPrice,
}) {
  if (
    typeof symbol !== 'string' ||
    !/^[A-Z0-9&-]{1,20}$/.test(symbol)
  ) {
    return 'Invalid stock symbol.';
  }

  if (!Object.values(ORDER_SIDES).includes(side)) {
    return 'Invalid order side.';
  }

  if (!Object.values(ORDER_TYPES).includes(orderType)) {
    return 'Invalid order type.';
  }

  const numericQuantity = Number(quantity);

  if (
    !Number.isSafeInteger(numericQuantity) ||
    numericQuantity < 1 ||
    numericQuantity > MAX_ORDER_QUANTITY
  ) {
    return 'Quantity must be between 1 and 100,000.';
  }

  if (orderType === ORDER_TYPES.LIMIT) {
    const price = String(limitPrice).trim();

    if (
      !/^\d{1,17}(\.\d{1,2})?$/.test(price) ||
      Number(price) <= 0
    ) {
      return 'Enter a positive limit price with up to two decimal places.';
    }
  }

  return null;
}


export function isRegularMarketSession(date = new Date()) {
  const parts = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Asia/Kolkata',
    weekday: 'short',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(date);

  const values = Object.fromEntries(
    parts.map(({ type, value }) => [type, value])
  );

  if (
    values.weekday === 'Sat' ||
    values.weekday === 'Sun'
  ) {
    return false;
  }

  const minutes =
    Number(values.hour) * 60 +
    Number(values.minute);

  return minutes >= 555 && minutes < 930;
}
