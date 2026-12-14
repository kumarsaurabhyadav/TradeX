import { useState } from 'react';

import {
  ClipboardList,
  XCircle,
} from 'lucide-react';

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

import AdminOrderCancelDialog
  from '../../features/admin/components/AdminOrderCancelDialog';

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

function createColumns(onCancel) {
  return [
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
  {
    key: 'actions',
    label: 'Actions',
    render: (order) => (
      order.status === 'OPEN' &&
      order.orderType === 'LIMIT'
        ? (
          <button
            type="button"
            onClick={() => onCancel(order)}
            className="flex items-center gap-2 rounded-lg border border-red-500/30 px-3 py-2 text-xs text-red-400 hover:bg-red-500/10"
          >
            <XCircle size={14} />
            Cancel
          </button>
        )
        : (
          <span className="text-xs text-text-muted">
            Not eligible
          </span>
        )
    ),
  },
];
}

export default function AdminOrdersPage() {
  const [selectedOrder, setSelectedOrder] =
    useState(null);

  return (
    <>
      <AdminRecordsPage
        title="Order Management"
        description="Monitor paper trading orders across all registered traders."
        icon={ClipboardList}
        useRecords={useAdminOrders}
        columns={createColumns(setSelectedOrder)}
        rowKey="orderId"
        filters={FILTERS}
      />

      {selectedOrder && (
        <AdminOrderCancelDialog
          order={selectedOrder}
          onClose={() =>
            setSelectedOrder(null)
          }
        />
      )}
    </>
  );
}