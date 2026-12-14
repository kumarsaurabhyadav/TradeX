import {
  useEffect,
  useRef,
  useState,
} from 'react';

import { ShieldAlert, X } from 'lucide-react';

import { useAdminUserStatusMutation } from '../useAdminActions';

import AdminStatusBadge from './AdminStatusBadge';

export default function AdminUserStatusDialog({
  user,
  onClose,
}) {
  const [status, setStatus] = useState(user.status);

  const [reason, setReason] = useState('');

  const dialogRef = useRef(null);

  const mutation = useAdminUserStatusMutation();

  const valid =
    status !== user.status &&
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
        targetUserId: user.userId,
        status,
        reason: reason.trim(),
      });

      onClose();
    } catch {
      // Error notification is handled by the mutation.
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm">

      <section
        ref={dialogRef}
        tabIndex={-1}
        role="dialog"
        aria-modal="true"
        aria-labelledby="admin-status-title"
        className="w-full max-w-lg rounded-xl border border-border bg-surface p-6 shadow-xl"
      >

        <div className="flex items-center justify-between">

          <h2
            id="admin-status-title"
            className="text-lg font-semibold"
          >
            Update Account Status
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

        <div className="mt-5 rounded-lg border border-border bg-background p-4">

          <p className="font-semibold">
            {user.fullName}
          </p>

          <p className="mt-1 text-sm text-text-muted">
            {user.email}
          </p>

          <div className="mt-3">
            <AdminStatusBadge status={user.status} />
          </div>

        </div>

        <form
          onSubmit={handleSubmit}
          className="mt-5 space-y-4"
        >

          <label className="block text-sm">

            New Account Status

            <select
              value={status}
              disabled={mutation.isPending}
              onChange={(event) =>
                setStatus(event.target.value)
              }
              className="mt-2 w-full rounded-lg border border-border bg-background p-3"
            >

              <option value="ACTIVE">Active</option>

              <option value="SUSPENDED">
                Suspended
              </option>

              <option value="INACTIVE">
                Inactive
              </option>

            </select>

          </label>

          <label className="block text-sm">

            Reason for change

            <textarea
              value={reason}
              autoFocus
              required
              minLength={5}
              maxLength={500}
              rows={4}
              disabled={mutation.isPending}
              onChange={(event) =>
                setReason(event.target.value)
              }
              placeholder="Enter the administrative reason..."
              className="mt-2 w-full resize-none rounded-lg border border-border bg-background p-3"
            />

          </label>

          <p className="text-right text-xs text-text-muted">
            {reason.length}/500
          </p>

          <div className="flex gap-3 rounded-lg border border-amber-500/20 bg-amber-500/5 p-3 text-xs text-amber-400">

            <ShieldAlert
              size={18}
              className="shrink-0"
            />

            This action will be recorded in the audit log.
            Existing open orders and reserved funds are not
            automatically cancelled or released.

          </div>

          <div className="flex justify-end gap-3 pt-2">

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
                : 'Confirm Update'}

            </button>

          </div>

        </form>

      </section>

    </div>
  );
}