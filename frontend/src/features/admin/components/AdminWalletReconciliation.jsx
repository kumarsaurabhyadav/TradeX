import {
  ShieldCheck,
  ShieldAlert,
  RefreshCw,
} from 'lucide-react';

import {
  useAdminWalletReconciliation,
} from '../useAdminData';

import {
  formatAdminCurrency,
  formatAdminDateTime,
} from '../adminUtils';

export default function AdminWalletReconciliation({
  walletId,
}) {
  const query =
    useAdminWalletReconciliation(walletId);

  const data = query.data;

  const rows = [
    {
      label: 'Available Funds',
      wallet: data?.walletAvailableBalance,
      ledger: data?.ledgerAvailableBalance,
      difference: data?.availableDifference,
      matched: data?.availableMatched,
    },
    {
      label: 'Locked Funds',
      wallet: data?.walletLockedBalance,
      ledger: data?.ledgerLockedBalance,
      difference: data?.lockedDifference,
      matched: data?.lockedMatched,
    },
  ];

  return (
    <section className="rounded-xl border border-border bg-surface p-5">

      <div className="flex flex-wrap items-center justify-between gap-3">

        <div>

          <h2 className="font-semibold">
            Wallet Reconciliation
          </h2>

          <p className="mt-1 text-xs text-text-muted">
            Compare stored balances against ledger entries.
          </p>

        </div>

        <button
          type="button"
          disabled={query.isFetching}
          onClick={() => query.refetch()}
          className="flex items-center gap-2 rounded-lg border border-border px-3 py-2 text-xs disabled:opacity-50"
        >

          <RefreshCw
            size={15}
            className={
              query.isFetching
                ? 'animate-spin'
                : ''
            }
          />

          Run Check

        </button>

      </div>

      {query.isLoading ? (

        <div className="mt-5 h-32 animate-pulse rounded-lg bg-surface-hover" />

      ) : query.isError || !data ? (

        <p className="mt-5 text-sm text-amber-400">
          Unable to verify wallet reconciliation.
        </p>

      ) : (

        <>

          <div
            className={`mt-5 flex items-center gap-3 rounded-lg border p-4 ${
              data.reconciled === true
                ? 'border-emerald-500/20 bg-emerald-500/5 text-emerald-400'
                : 'border-red-500/20 bg-red-500/5 text-red-400'
            }`}
          >

            {data.reconciled === true
              ? <ShieldCheck size={24} />
              : <ShieldAlert size={24} />}

            <div>

              <p className="font-semibold">
                {data.reconciled === true
                  ? 'Wallet Reconciled'
                  : 'Balance Mismatch Detected'}
              </p>

              <p className="mt-1 text-xs">
                {data.reconciled === true
                  ? 'Wallet and ledger balances match.'
                  : 'Manual investigation is required.'}
              </p>

            </div>

          </div>

          <div className="mt-5 overflow-x-auto">

            <table className="w-full whitespace-nowrap text-left text-sm">

              <thead className="border-b border-border text-xs text-text-muted">

                <tr>

                  <th className="px-3 py-3">
                    Account
                  </th>

                  <th className="px-3 py-3">
                    Wallet
                  </th>

                  <th className="px-3 py-3">
                    Ledger
                  </th>

                  <th className="px-3 py-3">
                    Difference
                  </th>

                  <th className="px-3 py-3">
                    Status
                  </th>

                </tr>

              </thead>

              <tbody className="divide-y divide-border">

                {rows.map((row) => (

                  <tr key={row.label}>

                    <td className="px-3 py-4">
                      {row.label}
                    </td>

                    <td className="px-3 py-4">
                      {formatAdminCurrency(row.wallet)}
                    </td>

                    <td className="px-3 py-4">
                      {formatAdminCurrency(row.ledger)}
                    </td>

                    <td className="px-3 py-4">
                      {formatAdminCurrency(row.difference)}
                    </td>

                    <td className="px-3 py-4">

                      <span
                        className={
                          row.matched === true
                            ? 'text-emerald-400'
                            : 'text-red-400'
                        }
                      >
                        {row.matched === true
                          ? 'Matched'
                          : 'Mismatch'}
                      </span>

                    </td>

                  </tr>

                ))}

              </tbody>

            </table>

          </div>

          <p className="mt-4 text-xs text-text-muted">
            Last verified: {formatAdminDateTime(data.checkedAt)}
          </p>

          <p className="mt-2 text-xs text-text-muted">
            Reconciliation is read-only and never modifies wallet balances.
          </p>

        </>

      )}

    </section>
  );
}