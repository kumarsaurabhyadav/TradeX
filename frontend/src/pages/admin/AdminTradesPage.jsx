import { ArrowLeftRight } from 'lucide-react';

import {
  useAdminTrades,
} from '../../features/admin/useAdminData';

import {
  formatAdminCurrency,
  formatAdminDateTime,
  formatAdminNumber,
} from '../../features/admin/adminUtils';

import AdminRecordsPage from '../../features/admin/components/AdminRecordsPage';

import AdminStatusBadge from '../../features/admin/components/AdminStatusBadge';

const FILTERS = [
  {
    key: 'userId',
    label: 'User ID',
    numeric: true,
    placeholder: 'Enter user ID',
  },
  {
    key: 'stockId',
    label: 'Stock ID',
    numeric: true,
    placeholder: 'Enter stock ID',
  },
  {
    key: 'side',
    label: 'Trade Side',
    options: ['BUY', 'SELL'],
  },
];

const COLUMNS = [
  {
    key: 'tradeId',
    label: 'Trade ID',
  },
  {
    key: 'orderId',
    label: 'Order ID',
  },
  {
    key: 'userEmail',
    label: 'Trader',
    render: (trade) => (
      <div>
        <p className="font-medium">
          {trade.userEmail ?? '—'}
        </p>

        <p className="mt-1 text-xs text-text-muted">
          User #{trade.userId}
        </p>
      </div>
    ),
  },
  {
    key: 'symbol',
    label: 'Symbol',
  },
  {
    key: 'side',
    label: 'Side',
    render: (trade) => (
      <AdminStatusBadge status={trade.side} />
    ),
  },
  {
    key: 'quantity',
    label: 'Quantity',
    render: (trade) =>
      formatAdminNumber(trade.quantity),
  },
  {
    key: 'executionPrice',
    label: 'Execution Price',
    render: (trade) =>
      formatAdminCurrency(trade.executionPrice),
  },
  {
    key: 'tradeValue',
    label: 'Trade Value',
    render: (trade) =>
      formatAdminCurrency(trade.tradeValue),
  },
  {
    key: 'realizedPnl',
    label: 'Realized P&L',
    render: (trade) => {
      const pnl = trade.realizedPnl;

      return (
        <span
          className={
            pnl == null
              ? 'text-text-muted'
              : Number(pnl) > 0
                ? 'text-emerald-400'
                : Number(pnl) < 0
                  ? 'text-red-400'
                  : 'text-text-secondary'
          }
        >
          {formatAdminCurrency(pnl)}
        </span>
      );
    },
  },
  {
    key: 'quoteSource',
    label: 'Quote Source',
  },
  {
    key: 'quoteTimestamp',
    label: 'Quote Time',
    render: (trade) =>
      formatAdminDateTime(trade.quoteTimestamp),
  },
  {
    key: 'executedAt',
    label: 'Executed At',
    render: (trade) =>
      formatAdminDateTime(trade.executedAt),
  },
];

export default function AdminTradesPage() {
  return (
    <AdminRecordsPage
      title="Trade Management"
      description="Monitor executed paper trades, execution prices and realized profit or loss."
      icon={ArrowLeftRight}
      useRecords={useAdminTrades}
      columns={COLUMNS}
      rowKey="tradeId"
      filters={FILTERS}
    />
  );
}