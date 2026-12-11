const MARKET_OPEN_MINUTES = 9 * 60 + 15;

const MARKET_CLOSE_MINUTES = 15 * 60 + 30;

const marketTimeFormatter = new Intl.DateTimeFormat(
  'en-IN',
  {
    timeZone: 'Asia/Kolkata',
    weekday: 'short',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }
);

export function getMarketSession(date = new Date()) {
  const parts = marketTimeFormatter.formatToParts(date);

  const values = Object.fromEntries(
    parts.map(({ type, value }) => [type, value])
  );

  const weekday = values.weekday;

  const hour = Number(values.hour);

  const minute = Number(values.minute);

  const currentMinutes = hour * 60 + minute;

  const isWeekend =
    weekday === 'Sat' ||
    weekday === 'Sun';

  if (isWeekend) {
    return 'CLOSED';
  }

  if (currentMinutes < MARKET_OPEN_MINUTES) {
    return 'PRE_MARKET';
  }

  if (currentMinutes >= MARKET_CLOSE_MINUTES) {
    return 'CLOSED';
  }

  return 'OPEN';
}

export function isMarketOpen(date = new Date()) {
  return getMarketSession(date) === 'OPEN';
}