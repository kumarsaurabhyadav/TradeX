import { formatCurrency } from './paperTradingUtils';


// ==========================================
// TRADE FILTERS
// ==========================================

export const TRADE_FILTERS = [

  {
    label: 'All Trades',
    value: '',
  },

  {
    label: 'Buy Trades',
    value: 'BUY',
  },

  {
    label: 'Sell Trades',
    value: 'SELL',
  },

];


// ==========================================
// FORMAT TRADE TIMESTAMP
// ==========================================

export function formatTradeTime(timestamp) {

  if (!timestamp) {
    return '—';
  }

  const date = new Date(timestamp);

  if (Number.isNaN(date.getTime())) {
    return '—';
  }

  return new Intl.DateTimeFormat('en-IN', {

    timeZone: 'Asia/Kolkata',

    day: '2-digit',

    month: 'short',

    year: 'numeric',

    hour: '2-digit',

    minute: '2-digit',

    second: '2-digit',

    hour12: false,

  }).format(date);
}


// ==========================================
// FORMAT REALIZED PNL
// ==========================================

export function formatTradePnl(value) {

  if (value == null) {
    return '—';
  }

  const amount = Number(value);

  if (!Number.isFinite(amount)) {
    return '—';
  }

  return `${amount > 0 ? '+' : ''}${formatCurrency(amount)}`;
}


// ==========================================
// PNL COLOR
// ==========================================

export function getTradePnlColor(value) {

  if (value == null) {
    return 'text-text-secondary';
  }

  const amount = Number(value);

  if (amount > 0) {
    return 'text-emerald-400';
  }

  if (amount < 0) {
    return 'text-red-400';
  }

  return 'text-text-primary';
}


// ==========================================
// TRADE SIDE COLOR
// ==========================================

export function getTradeSideColor(side) {

  if (side === 'BUY') {

    return 'bg-emerald-500/10 text-emerald-400';
  }

  if (side === 'SELL') {

    return 'bg-red-500/10 text-red-400';
  }

  return 'bg-gray-500/10 text-gray-400';
}


// ==========================================
// QUOTE SOURCE LABEL
// ==========================================

export function formatQuoteSource(source) {

  switch (source) {

    case 'ANGEL_ONE_REST':
      return 'Angel One REST';

    case 'ANGEL_ONE_WEBSOCKET':
      return 'Angel One WebSocket';

    default:
      return source ?? '—';
  }
}