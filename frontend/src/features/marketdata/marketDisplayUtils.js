export function formatMarketPrice(price) {

  if (price == null || !Number.isFinite(Number(price))) {
    return '—';
  }

  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(Number(price));
}


export function formatMarketChange(value) {

  if (value == null || !Number.isFinite(Number(value))) {
    return '—';
  }

  const change = Number(value);

  return `${change > 0 ? '+' : ''}${change.toFixed(2)}%`;
}


export function getMarketChangeClass(value) {

  if (
    value == null ||
    !Number.isFinite(Number(value)) ||
    Number(value) === 0
  ) {

    return 'text-text-secondary';
  }

  return Number(value) > 0
    ? 'text-profit'
    : 'text-loss';
}


export function getMarketSourceLabel(stock) {
  if (!stock) {
    return 'Unavailable';
  }

  if (
    stock.source === 'WEBSOCKET' &&
    !stock.isStale
  ) {
    return 'Live';
  }

  if (
    stock.source === 'WEBSOCKET' &&
    stock.isStale
  ) {
    return 'Stale tick';
  }

  if (stock.source === 'REST') {
    return stock.isStale
      ? 'Cached quote'
      : 'REST Quote';
  }

  if (stock.isLoading) {
    return 'Loading';
  }

  if (stock.isError) {
    return 'Unavailable';
  }

  return 'Waiting for data';
}