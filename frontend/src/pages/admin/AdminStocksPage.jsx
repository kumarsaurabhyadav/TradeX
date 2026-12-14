import { useState, useEffect } from 'react';

import {
  ChartCandlestick,
  Plus,
  Search,
  RefreshCw,
  Settings2,
} from 'lucide-react';

import { useAdminStocks } from '../../features/admin/useAdminData';

import { formatAdminDateTime } from '../../features/admin/adminUtils';

import AdminDataTable from '../../features/admin/components/AdminDataTable';

import AdminStatusBadge from '../../features/admin/components/AdminStatusBadge';

import AdminStockRegisterDialog
  from '../../features/admin/components/AdminStockRegisterDialog';

import AdminStockStatusDialog
  from '../../features/admin/components/AdminStockStatusDialog';

function createColumns(onManage) {
  return [
  {
    key: 'stockId',
    label: 'ID',
  },
  {
    key: 'symbol',
    label: 'Instrument',
    render: (stock) => (
      <div>

        <p className="font-semibold">
          {stock.symbol}
        </p>

        <p className="mt-1 max-w-64 truncate text-xs text-text-muted">
          {stock.companyName}
        </p>

      </div>
    ),
  },
  {
    key: 'exchange',
    label: 'Exchange',
  },
  {
    key: 'symbolToken',
    label: 'Token',
  },
  {
    key: 'instrumentSource',
    label: 'Source',
    render: (stock) =>
      stock.instrumentSource === 'ANGEL_ONE'
        ? 'Angel One'
        : stock.instrumentSource,
  },
  {
    key: 'status',
    label: 'Status',
    render: (stock) => (
      <AdminStatusBadge status={stock.status} />
    ),
  },
  {
    key: 'instrumentSyncedAt',
    label: 'Last Synced',
    render: (stock) =>
      formatAdminDateTime(stock.instrumentSyncedAt),
  },
  {
    key: 'actions',
    label: 'Actions',
    render: (stock) => (
      stock.status === 'DELISTED'
        ? (
          <span className="text-xs text-text-muted">
            Protected
          </span>
        )
        : (
          <button
            type="button"
            onClick={() => onManage(stock)}
            className="flex items-center gap-2 rounded-lg border border-border px-3 py-2 text-xs hover:bg-background"
          >
            <Settings2 size={14} />
            Manage
          </button>
        )
    ),
  },
];
}

export default function AdminStocksPage() {
  const [search, setSearch] = useState('');

  const [debouncedSearch, setDebouncedSearch] =
    useState('');

  const [status, setStatus] = useState('');

  const [source, setSource] = useState('');

  const [page, setPage] = useState(0);

  const [registerOpen, setRegisterOpen] =
    useState(false);

  const [selectedStock, setSelectedStock] =
    useState(null);

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedSearch(search.trim());
    }, 350);

    return () => clearTimeout(timer);
  }, [search]);

  const query = useAdminStocks({
    page,
    size: 20,
    search: debouncedSearch || undefined,
    status: status || undefined,
    source: source || undefined,
  });

  return (
    <div className="space-y-6">

      <div className="flex flex-wrap items-center justify-between gap-4">

        <div>

          <h1 className="flex items-center gap-2 text-2xl font-bold">

            <ChartCandlestick className="text-primary" />

            Stock Management

          </h1>

          <p className="mt-2 text-sm text-text-secondary">
            Monitor registered stocks and market instruments.
          </p>

        </div>

        <button
          type="button"
          disabled={query.isFetching}
          onClick={() => query.refetch()}
          className="flex items-center gap-2 rounded-lg border border-border px-4 py-2 text-sm"
        >

          <RefreshCw
            size={16}
            className={
              query.isFetching ? 'animate-spin' : ''
            }
          />

          Refresh
        </button>

        <button
          type="button"
          onClick={() => setRegisterOpen(true)}
          className="flex items-center gap-2 rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-black"
        >
          <Plus size={16} />
          Register Instrument
        </button>

      </div>

      <div className="flex flex-wrap gap-3 rounded-xl border border-border bg-surface p-4">

        <div className="flex min-w-48 flex-1 items-center gap-2 rounded-lg border border-border bg-background px-3">

          <Search size={17} className="text-text-muted" />

          <input
            aria-label="Search instruments"
            value={search}
            maxLength={100}
            placeholder="Search symbol or company..."
            onChange={(event) => {
              setSearch(event.target.value);
              setPage(0);
            }}
            className="w-full bg-transparent py-3 text-sm outline-none"
          />

        </div>

        <select
          aria-label="Filter stock status"
          value={status}
          onChange={(event) => {
            setStatus(event.target.value);
            setPage(0);
          }}
          className="rounded-lg border border-border bg-background px-3 py-2 text-sm"
        >
          <option value="">All Statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
          <option value="HALTED">Halted</option>
          <option value="DELISTED">Delisted</option>
        </select>

        <select
          aria-label="Filter instrument source"
          value={source}
          onChange={(event) => {
            setSource(event.target.value);
            setPage(0);
          }}
          className="rounded-lg border border-border bg-background px-3 py-2 text-sm"
        >
          <option value="">All Sources</option>
          <option value="ANGEL_ONE">Angel One</option>
          <option value="INTERNAL">Internal</option>
        </select>

      </div>

      <AdminDataTable
        columns={createColumns(setSelectedStock)}
        rows={query.data?.content ?? []}
        rowKey="stockId"
        page={page}
        totalPages={query.data?.totalPages ?? 0}
        totalElements={query.data?.totalElements ?? 0}
        onPageChange={setPage}
        isLoading={query.isLoading}
        isFetching={query.isFetching}
        isError={query.isError}
        onRetry={() => query.refetch()}
        emptyMessage="No matching instruments found"
      />

      {registerOpen && (
        <AdminStockRegisterDialog
          onClose={() => setRegisterOpen(false)}
        />
      )}

      {selectedStock && (
        <AdminStockStatusDialog
          stock={selectedStock}
          onClose={() => setSelectedStock(null)}
        />
      )}

    </div>
  );
}