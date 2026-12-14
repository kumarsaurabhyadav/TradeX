import {
  useEffect,
  useRef,
  useState,
} from 'react';

import { X } from 'lucide-react';

import {
  useAdminOrderCancellationMutation,
} from '../useAdminActions';

import {
  formatAdminCurrency,
  formatAdminNumber,
} from '../adminUtils';


export default function AdminOrderCancelDialog({
  order,
  onClose,
}) {
  const [reason, setReason] = useState('');

  const dialogRef = useRef(null);

  const mutation =
    useAdminOrderCancellationMutation();

  const valid =
    reason.trim().length >= 5 &&
    reason.trim().length <= 500;


  useEffect(() => {

    dialogRef.current?.focus();

    function handleKeyDown(event) {

      if (
        event.key === 'Escape' &&
        !mutation.isPending
      ) {
        onClose();
      }

    }

    document.addEventListener(
      'keydown',
      handleKeyDown
    );

    return () =>
      document.removeEventListener(
        'keydown',
        handleKeyDown
      );

  }, [mutation.isPending, onClose]);


  async function handleSubmit(event) {

    event.preventDefault();

    if (!valid || mutation.isPending) {
      return;
    }

    try {

      await mutation.mutateAsync({
        orderId: order.orderId,
        reason: reason.trim(),
      });

      onClose();

    } catch {
      // Mutation toast handles the error.
    }

  }


  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm">

      <section
        ref={dialogRef}
        tabIndex={-1}
        role="dialog"
        aria-modal="true"
        aria-labelledby="cancel-order-title"
        className="w-full max-w-lg rounded-xl border border-border bg-surface p-6 shadow-xl"
      >

        <div className="flex items-center justify-between">

          <h2
            id="cancel-order-title"
            className="text-lg font-semibold"
          >
            Cancel Paper Order #{order.orderId}
          </h2>

          <button
            type="button"
            aria-label="Close dialog"
            disabled={mutation.isPending}
            onClick={onClose}
          >
            <X size={20} />
          </button>

        </div>

        <div className="mt-5 grid grid-cols-2 gap-3 rounded-lg border border-border bg-background p-4 text-sm">

          <p>Trader: {order.userEmail}</p>
          <p>Symbol: {order.symbol}</p>
          <p>Side: {order.side}</p>
          <p>Quantity: {formatAdminNumber(order.quantity)}</p>
          <p>
            Reserved funds:{' '}
            {formatAdminCurrency(order.reservedAmount)}
          </p>
          <p>
            Reserved shares:{' '}
            {formatAdminNumber(order.reservedQuantity)}
          </p>

        </div>

        <form
          onSubmit={handleSubmit}
          className="mt-5 space-y-4"
        >

          <label className="block text-sm">

            Cancellation reason

            <textarea
              value={reason}
              required
              minLength={5}
              maxLength={500}
              rows={4}
              disabled={mutation.isPending}
              onChange={(event) =>
                setReason(event.target.value)
              }
              className="mt-2 w-full resize-none rounded-lg border border-border bg-background p-3"
            />

          </label>

          <div className="flex justify-end gap-3">

            <button
              type="button"
              disabled={mutation.isPending}
              onClick={onClose}
              className="rounded-lg border border-border px-4 py-2 text-sm"
            >
              Cancel
            </button>

            <button
              type="submit"
              disabled={!valid || mutation.isPending}
              className="rounded-lg bg-red-600 px-4 py-2 text-sm font-semibold text-white disabled:opacity-40"
            >
              {mutation.isPending
                ? 'Cancelling...'
                : 'Confirm Cancellation'}
            </button>

          </div>

        </form>

      </section>

    </div>
  );
}
