import { useRef, useState } from 'react';

import {
  AlertTriangle,
  LoaderCircle,
} from 'lucide-react';

import { toast } from 'sonner';

import { useCancelPaperOrder } from './usePaperTrading';

import { formatCurrency } from './paperTradingUtils';

import {
  getApiErrorMessage,
} from '../../services/api/apiError';


export default function CancelPaperOrderDialog({
  order,
  onClose,
}) {

  const mutation = useCancelPaperOrder();

  const [error, setError] = useState('');

  const submitting = useRef(false);


  async function handleCancel() {

    if (submitting.current) {
      return;
    }

    submitting.current = true;

    setError('');

    try {

      await mutation.mutateAsync(
        order.orderId
      );

      toast.success(
        `Order #${order.orderId} cancelled`
      );

      onClose();

    } catch (exception) {

      setError(
        getApiErrorMessage(exception)
      );

    } finally {

      submitting.current = false;
    }
  }


  return (

    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-sm">

      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="cancel-order-title"
        className="w-full max-w-md space-y-5 rounded-xl border border-border bg-surface p-6 shadow-2xl"
        onKeyDown={(event) => {

          if (
            event.key === 'Escape' &&
            !mutation.isPending
          ) {
            onClose();
          }

        }}
      >

        <div className="flex items-start gap-3">

          <div className="rounded-lg bg-amber-500/10 p-3">

            <AlertTriangle
              size={24}
              className="text-amber-400"
            />

          </div>

          <div>

            <h2
              id="cancel-order-title"
              className="text-lg font-semibold"
            >

              Cancel Order?

            </h2>

            <p className="mt-1 text-sm text-text-secondary">

              This action cannot be undone.

            </p>

          </div>

        </div>


        <div className="space-y-3 rounded-lg border border-border bg-background p-4 text-sm">

          <div className="flex justify-between">

            <span className="text-text-secondary">
              Order ID
            </span>

            <span>#{order.orderId}</span>

          </div>

          <div className="flex justify-between">

            <span className="text-text-secondary">
              Instrument
            </span>

            <span>{order.symbol}</span>

          </div>

          <div className="flex justify-between">

            <span className="text-text-secondary">
              Side
            </span>

            <span>{order.side}</span>

          </div>

          <div className="flex justify-between">

            <span className="text-text-secondary">
              Quantity
            </span>

            <span>{order.quantity}</span>

          </div>

          <div className="flex justify-between border-t border-border pt-3">

            <span className="text-text-secondary">

              {order.side === 'BUY'
                ? 'Funds to release'
                : 'Shares to release'}

            </span>

            <span className="font-medium text-primary">

              {order.side === 'BUY'

                ? formatCurrency(order.reservedAmount)

                : order.reservedQuantity}

            </span>

          </div>

        </div>


        <p className="text-xs text-text-secondary">

          Reserved funds or shares will be released
          if the order is still open. An already
          executed order cannot be cancelled.

        </p>


        {error && (

          <p
            role="alert"
            className="rounded-lg bg-red-500/10 p-3 text-sm text-red-400"
          >

            {error}

          </p>

        )}


        <div className="grid grid-cols-2 gap-3">

          <button

            type="button"

            autoFocus

            disabled={mutation.isPending}

            onClick={onClose}

            className="rounded-lg border border-border py-3 text-sm font-medium disabled:opacity-50"

          >

            Keep Order

          </button>


          <button

            type="button"

            disabled={mutation.isPending}

            onClick={handleCancel}

            className="flex items-center justify-center gap-2 rounded-lg bg-red-600 py-3 text-sm font-medium text-white hover:bg-red-700 disabled:opacity-50"

          >

            {mutation.isPending && (

              <LoaderCircle
                size={16}
                className="animate-spin"
              />

            )}

            {mutation.isPending
              ? 'Cancelling...'
              : 'Cancel Order'}

          </button>

        </div>

      </div>

    </div>

  );
}
