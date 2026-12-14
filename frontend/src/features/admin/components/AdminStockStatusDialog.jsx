import {
  useEffect,
  useRef,
  useState,
} from 'react';

import { X } from 'lucide-react';

import {
  useAdminStockStatusMutation,
} from '../useAdminActions';


const VALID_NEXT_STATUSES = {
  ACTIVE: ['HALTED', 'INACTIVE', 'DELISTED'],
  HALTED: ['ACTIVE', 'INACTIVE', 'DELISTED'],
  INACTIVE: ['ACTIVE', 'HALTED', 'DELISTED'],
  DELISTED: [],
};


export default function AdminStockStatusDialog({
  stock,
  onClose,
}) {
  const [status, setStatus] = useState(
    VALID_NEXT_STATUSES[stock.status]?.[0] ?? ''
  );

  const [reason, setReason] = useState('');

  const dialogRef = useRef(null);

  const mutation =
    useAdminStockStatusMutation();

  const valid =
    status !== stock.status &&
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
        stockId: stock.stockId,
        status,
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
        aria-labelledby="stock-status-title"
        className="w-full max-w-lg rounded-xl border border-border bg-surface p-6 shadow-xl"
      >

        <div className="flex items-center justify-between">

          <h2
            id="stock-status-title"
            className="text-lg font-semibold"
          >
            Update {stock.symbol} Status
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

        <form
          onSubmit={handleSubmit}
          className="mt-5 space-y-4"
        >

          <label className="block text-sm">

            New stock status

            <select
              value={status}
              disabled={mutation.isPending}
              onChange={(event) =>
                setStatus(event.target.value)
              }
              className="mt-2 w-full rounded-lg border border-border bg-background p-3"
            >

              {VALID_NEXT_STATUSES[stock.status]?.map(
                (nextStatus) => (
                  <option
                    key={nextStatus}
                    value={nextStatus}
                  >
                    {nextStatus}
                  </option>
                )
              )}

            </select>

          </label>

          <label className="block text-sm">

            Administrative reason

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
              className="rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-black disabled:opacity-40"
            >
              {mutation.isPending
                ? 'Updating...'
                : 'Confirm Status Change'}
            </button>

          </div>

        </form>

      </section>

    </div>
  );
}
