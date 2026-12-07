import { useState } from 'react';

import { Link } from 'react-router-dom';

import { ClipboardList } from 'lucide-react';

import PaperOrderStatusBadge from './PaperOrderStatusBadge';

import CancelPaperOrderDialog from './CancelPaperOrderDialog';

import { formatCurrency } from './paperTradingUtils';


function formatOrderTime(timestamp) {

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

    hour: '2-digit',

    minute: '2-digit',

    hour12: false,

  }).format(date);
}


export default function PaperOrdersTable({
  orders = [],
  isLoading = false,
}) {

  const [selectedOrder, setSelectedOrder] =
    useState(null);


  if (isLoading) {

    return (

      <div className="space-y-3 p-5">

        {Array.from({ length: 5 }, (_, index) => (

          <div
            key={index}
            className="h-12 animate-pulse rounded-lg bg-background"
          />

        ))}

      </div>

    );
  }


  if (orders.length === 0) {

    return (

      <div className="flex min-h-[220px] flex-col items-center justify-center gap-3 p-5 text-center">

        <ClipboardList
          size={32}
          className="text-text-secondary"
        />

        <h3 className="font-medium">

          No orders found

        </h3>

        <p className="text-sm text-text-secondary">

          Your paper trading orders will appear here.

        </p>

        <Link
          to="/market"
          className="text-sm text-primary"
        >

          Explore Markets

        </Link>

      </div>

    );
  }


  return (

    <>

      <div className="overflow-x-auto">

        <table className="w-full whitespace-nowrap text-left text-sm">

          <thead className="border-b border-border bg-background/50 text-xs text-text-secondary">

            <tr>

              {[
                'Order ID',
                'Instrument',
                'Side',
                'Type',
                'Quantity',
                'Limit Price',
                'Execution Price',
                'Status',
                'Created At (IST)',
                'Action',
              ].map(header => (

                <th
                  key={header}
                  className="px-4 py-4 font-medium"
                >

                  {header}

                </th>

              ))}

            </tr>

          </thead>


          <tbody>

            {orders.map(order => (

              <tr

                key={order.orderId}

                className="border-b border-border/60 transition-colors last:border-0 hover:bg-background/40"

              >

                <td className="px-4 py-4 text-text-secondary">

                  #{order.orderId}

                </td>


                <td className="px-4 py-4">

                  <Link

                    to={`/trading/${encodeURIComponent(order.symbol)}`}

                    className="font-semibold hover:text-primary"

                  >

                    {order.symbol}

                  </Link>

                </td>


                <td className="px-4 py-4">

                  <span className={
                    order.side === 'BUY'
                      ? 'font-medium text-emerald-400'
                      : 'font-medium text-red-400'
                  }>

                    {order.side}

                  </span>

                </td>


                <td className="px-4 py-4 text-text-secondary">

                  {order.orderType}

                </td>


                <td className="px-4 py-4">

                  {order.filledQuantity ?? 0}
                  {' / '}
                  {order.quantity}

                </td>


                <td className="px-4 py-4">

                  {formatCurrency(order.limitPrice)}

                </td>


                <td className="px-4 py-4">

                  {formatCurrency(
                    order.averageExecutionPrice
                  )}

                </td>


                <td className="px-4 py-4">

                  <PaperOrderStatusBadge
                    status={order.status}
                  />

                </td>


                <td className="px-4 py-4 text-xs text-text-secondary">

                  {formatOrderTime(order.createdAt)}

                </td>


                <td className="px-4 py-4">

                  {order.status === 'OPEN' &&
                   order.orderType === 'LIMIT' ? (

                    <button

                      type="button"

                      onClick={() =>
                        setSelectedOrder(order)
                      }

                      className="rounded-md border border-red-500/30 px-3 py-1.5 text-xs text-red-400 hover:bg-red-500/10"

                    >

                      Cancel

                    </button>

                  ) : (

                    <span className="text-text-secondary">

                      —

                    </span>

                  )}

                </td>

              </tr>

            ))}

          </tbody>

        </table>

      </div>


      {selectedOrder && (

        <CancelPaperOrderDialog

          order={selectedOrder}

          onClose={() =>
            setSelectedOrder(null)
          }

        />

      )}

    </>

  );
}
