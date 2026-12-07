export function formatCurrency(amount) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',

    currency: 'INR',

    minimumFractionDigits: 2,

    maximumFractionDigits: 2,
  }).format(amount);
}

export function formatNumber(value) {
  return new Intl.NumberFormat('en-IN')
    .format(value);
}

export function formatPercentage(value) {
  return `${value > 0 ? '+' : ''}${value.toFixed(2)}%`;
}

export function formatDateTime(date) {
  return new Intl.DateTimeFormat('en-IN', {
    dateStyle: 'medium',

    timeStyle: 'short',

    timeZone: 'Asia/Kolkata',
  }).format(new Date(date));
}

export function calculatePriceChange(
  currentPrice,
  previousClose
) {
  if (previousClose === 0) {
    return 0;
  }

  return (
    (currentPrice - previousClose) /
    previousClose
  ) * 100;
}