import { ClipboardList } from 'lucide-react';

import {
  useAdminOrders,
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
    key: 'status',
    label: 'Order Status',
    options: [
      'PENDING',
      'OPEN',
      'FILLED',
      'CANCELLED',
      'REJECTED',
    ],
  },
  {
    key: 'side',
    label: 'Order Side',
    options: ['BUY', 'SELL'],
  },
  {
    key: 'orderType',
    label: 'Order Type',
    options: ['MARKET', 'LIMIT'],
  },
];

const COLUMNS = [
  {
    key: 'orderId',
    label: 'Order ID',
  },
  {
    key: 'userEmail',
    label: 'Trader',
    render: (order) => (
      <div>
        <p className="font-medium">
          {order.userEmail ?? '—'}
        </p>

        <p className="mt-1 text-xs text-text-muted">
          User #{order.userId}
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
    render: (order) => (
      <AdminStatusBadge status={order.side} />
    ),
  },
  {
    key: 'orderType',
    label: 'Type',
  },
  {
    key: 'quantity',
    label: 'Quantity',
    render: (order) =>
      formatAdminNumber(order.quantity),
  },
  {
    key: 'filledQuantity',
    label: 'Filled',
    render: (order) =>
      formatAdminNumber(order.filledQuantity),
  },
  {
    key: 'remainingQuantity',
    label: 'Remaining',
    render: (order) =>
      formatAdminNumber(order.remainingQuantity),
  },
  {
    key: 'limitPrice',
    label: 'Limit Price',
    render: (order) =>
      formatAdminCurrency(order.limitPrice),
  },
  {
    key: 'averageExecutionPrice',
    label: 'Execution Price',
    render: (order) =>
      formatAdminCurrency(
        order.averageExecutionPrice
      ),
  },
  {
    key: 'reservedAmount',
    label: 'Reserved Funds',
    render: (order) =>
      formatAdminCurrency(order.reservedAmount),
  },
  {
    key: 'reservedQuantity',
    label: 'Reserved Shares',
    render: (order) =>
      formatAdminNumber(order.reservedQuantity),
  },
  {
    key: 'status',
    label: 'Status',
    render: (order) => (
      <AdminStatusBadge status={order.status} />
    ),
  },
  {
    key: 'rejectionReason',
    label: 'Rejection Reason',
    render: (order) => (
      <p
        title={order.rejectionReason ?? ''}
        className="max-w-64 truncate text-xs text-text-secondary"
      >
        {order.rejectionReason ?? '—'}
      </p>
    ),
  },
  {
    key: 'createdAt',
    label: 'Created At',
    render: (order) =>
      formatAdminDateTime(order.createdAt),
  },
];

export default function AdminOrdersPage() {
  return (
    <AdminRecordsPage
      title="Order Management"
      description="Monitor paper trading orders across all registered traders."
      icon={ClipboardList}
      useRecords={useAdminOrders}
      columns={COLUMNS}
      rowKey="orderId"
      filters={FILTERS}
    />
  );
}