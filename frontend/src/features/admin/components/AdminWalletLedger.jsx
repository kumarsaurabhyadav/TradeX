import { useState } from 'react';

import {
  BookOpen,
  RefreshCw,
} from 'lucide-react';

import {
  useAdminWalletLedger,
} from '../useAdminData';

import {
  formatAdminCurrency,
  formatAdminDateTime,
} from '../adminUtils';

import AdminDataTable from './AdminDataTable';

const COLUMNS = [
  {
    key: 'id',
    label: 'Entry ID',
  },
  {
    key: 'transactionId',
    label: 'Transaction ID',
    render: (entry) => (
      <span
        title={entry.transactionId}
        className="font-mono text-xs"
      >
        {entry.transactionId ?? '—'}
      </span>
    ),
  },
  {
    key: 'accountType',
    label: 'Account',
    render: (entry) =>
      entry.accountType?.replaceAll('_', ' ') ?? '—',
  },
  {
    key: 'entryType',
    label: 'Entry Type',
    render: (entry) => (
      <span
        className={`rounded-full px-2.5 py-1 text-xs font-medium ${
          entry.entryType === 'CREDIT'
            ? 'bg-blue-500/10 text-blue-400'
            : 'bg-amber-500/10 text-amber-400'
        }`}
      >
        {entry.entryType}
      </span>
    ),
  },
  {
    key: 'amount',
    label: 'Amount',
    render: (entry) =>
      formatAdminCurrency(entry.amount),
  },
  {
    key: 'description',
    label: 'Description',
    render: (entry) => (
      <p
        title={entry.description ?? ''}
        className="max-w-80 truncate"
      >
        {entry.description ?? '—'}
      </p>
    ),
  },
  {
    key: 'createdAt',
    label: 'Created At',
    render: (entry) =>
      formatAdminDateTime(entry.createdAt),
  },
];

export default function AdminWalletLedger({
  walletId,
}) {
  const [page, setPage] = useState(0);

  const query = useAdminWalletLedger(
    walletId,
    {
      page,
      size: 20,
    }
  );

  return (
    <section className="space-y-4">

      <div className="flex items-center justify-between gap-3">

        <h2 className="flex items-center gap-2 font-semibold">

          <BookOpen
            size={19}
            className="text-primary"
          />

          Ledger Transactions

        </h2>

        <button
          type="button"
          disabled={query.isFetching}
          onClick={() => query.refetch()}
          className="rounded-lg border border-border p-2"
          aria-label="Refresh ledger"
        >

          <RefreshCw
            size={16}
            className={
              query.isFetching
                ? 'animate-spin'
                : ''
            }
          />

        </button>

      </div>

      <AdminDataTable
        columns={COLUMNS}
        rows={query.data?.content ?? []}
        rowKey="id"
        page={page}
        totalPages={query.data?.totalPages ?? 0}
        totalElements={query.data?.totalElements ?? 0}
        onPageChange={setPage}
        isLoading={query.isLoading}
        isFetching={query.isFetching}
        isError={query.isError}
        onRetry={() => query.refetch()}
        emptyMessage="No ledger transactions found"
      />

    </section>
  );
}