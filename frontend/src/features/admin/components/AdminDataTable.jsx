import {
  ChevronLeft,
  ChevronRight,
  Database,
  AlertTriangle,
  LoaderCircle,
} from 'lucide-react';

import { formatAdminNumber } from '../adminUtils';

export default function AdminDataTable({
  columns,
  rows = [],
  rowKey,
  page = 0,
  totalPages = 0,
  totalElements = 0,
  onPageChange,
  isLoading = false,
  isError = false,
  isFetching = false,
  onRetry,
  emptyMessage = 'No records found',
}) {
  return (
    <section className="overflow-hidden rounded-xl border border-border bg-surface">

      <div className="overflow-x-auto">

        <table className="w-full text-left text-sm">

          <thead className="border-b border-border bg-background">

            <tr>

              {columns.map((column) => (
                <th
                  key={column.key}
                  scope="col"
                  className="whitespace-nowrap px-5 py-4 text-xs font-semibold uppercase text-text-muted"
                >
                  {column.label}
                </th>
              ))}

            </tr>

          </thead>

          <tbody className="divide-y divide-border">

            {isLoading ? (

              <tr>
                <td colSpan={columns.length}>

                  <div className="flex h-48 items-center justify-center gap-2 text-text-muted">

                    <LoaderCircle
                      size={20}
                      className="animate-spin"
                    />

                    Loading records...

                  </div>

                </td>
              </tr>

            ) : isError ? (

              <tr>
                <td colSpan={columns.length}>

                  <div className="flex h-48 flex-col items-center justify-center gap-3 text-amber-400">

                    <AlertTriangle size={24} />

                    Unable to load records

                    {onRetry && (
                      <button
                        type="button"
                        onClick={onRetry}
                        className="rounded-lg border border-border px-4 py-2 text-sm"
                      >
                        Retry
                      </button>
                    )}

                  </div>

                </td>
              </tr>

            ) : rows.length === 0 ? (

              <tr>
                <td colSpan={columns.length}>

                  <div className="flex h-48 flex-col items-center justify-center gap-3 text-text-muted">

                    <Database size={28} />

                    {emptyMessage}

                  </div>

                </td>
              </tr>

            ) : (

              rows.map((row) => (

                <tr
                  key={row[rowKey]}
                  className="hover:bg-surface-hover"
                >

                  {columns.map((column) => (

                    <td
                      key={column.key}
                      className="whitespace-nowrap px-5 py-4"
                    >

                      {column.render
                        ? column.render(row)
                        : row[column.key] ?? '—'}

                    </td>

                  ))}

                </tr>

              ))

            )}

          </tbody>

        </table>

      </div>

      <div className="flex flex-wrap items-center justify-between gap-4 border-t border-border px-5 py-4">

        <p className="text-xs text-text-muted">

          {isError
            ? 'Records unavailable'
            : `${formatAdminNumber(totalElements)} records`}

        </p>

        <div className="flex items-center gap-3">

          <button
            type="button"
            aria-label="Previous page"
            disabled={page === 0 || isFetching}
            onClick={() => onPageChange(page - 1)}
            className="rounded-lg border border-border p-2 disabled:opacity-40"
          >
            <ChevronLeft size={16} />
          </button>

          <span className="text-xs text-text-secondary">
            Page {totalPages === 0 ? 0 : page + 1}
            {' of '}
            {totalPages}
          </span>

          <button
            type="button"
            aria-label="Next page"
            disabled={
              page + 1 >= totalPages ||
              isFetching
            }
            onClick={() => onPageChange(page + 1)}
            className="rounded-lg border border-border p-2 disabled:opacity-40"
          >
            <ChevronRight size={16} />
          </button>

        </div>

      </div>

    </section>
  );
}