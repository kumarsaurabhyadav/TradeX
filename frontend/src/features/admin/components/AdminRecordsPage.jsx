import { useState } from 'react';

import {
  RefreshCw,
  RotateCcw,
} from 'lucide-react';

import AdminDataTable from './AdminDataTable';

export default function AdminRecordsPage({
  title,
  description,
  icon: Icon,
  useRecords,
  columns,
  rowKey,
  filters = [],
  fixedParams = {},
  children,
}) {
  const [page, setPage] = useState(0);

  const [filterValues, setFilterValues] =
    useState({});

  const params = Object.fromEntries(
    Object.entries(filterValues).filter(
      ([, value]) => value !== ''
    )
  );

  const query = useRecords({
    ...params,
    ...fixedParams,
    page,
    size: 20,
  });

  function updateFilter(key, value) {
    setFilterValues((previous) => ({
      ...previous,
      [key]: value,
    }));

    setPage(0);
  }

  function resetFilters() {
    setFilterValues({});
    setPage(0);
  }

  return (
    <div className="space-y-6">

      <div className="flex flex-wrap items-center justify-between gap-4">

        <div>

          <h1 className="flex items-center gap-2 text-2xl font-bold">

            {Icon && (
              <Icon className="text-primary" />
            )}

            {title}

          </h1>

          <p className="mt-2 text-sm text-text-secondary">
            {description}
          </p>

        </div>

        <button
          type="button"
          disabled={query.isFetching}
          onClick={() => query.refetch()}
          className="flex items-center gap-2 rounded-lg border border-border bg-surface px-4 py-2 text-sm disabled:opacity-50"
        >

          <RefreshCw
            size={16}
            className={
              query.isFetching
                ? 'animate-spin'
                : ''
            }
          />

          Refresh

        </button>

      </div>

      {children}

      {filters.length > 0 && (

        <div className="flex flex-wrap items-end gap-4 rounded-xl border border-border bg-surface p-4">

          {filters.map((filter) => (

            <label
              key={filter.key}
              className="min-w-36 flex-1 text-xs text-text-muted"
            >

              {filter.label}

              {filter.options ? (

                <select
                  value={filterValues[filter.key] ?? ''}
                  onChange={(event) =>
                    updateFilter(
                      filter.key,
                      event.target.value
                    )
                  }
                  className="mt-2 w-full rounded-lg border border-border bg-background px-3 py-2.5 text-sm text-text-primary"
                >

                  <option value="">
                    All
                  </option>

                  {filter.options.map((option) => (

                    <option
                      key={option}
                      value={option}
                    >
                      {option}
                    </option>

                  ))}

                </select>

              ) : (

                <input
                  type="text"
                  inputMode={
                    filter.numeric
                      ? 'numeric'
                      : 'text'
                  }
                  maxLength={filter.numeric ? 18 : 100}
                  value={filterValues[filter.key] ?? ''}
                  placeholder={filter.placeholder}
                  onChange={(event) => {
                    const value = event.target.value;

                    if (
                      filter.numeric &&
                      !/^[1-9]\d*$|^$/.test(value)
                    ) {
                      return;
                    }

                    updateFilter(
                      filter.key,
                      value
                    );
                  }}
                  className="mt-2 w-full rounded-lg border border-border bg-background px-3 py-2.5 text-sm text-text-primary outline-none"
                />

              )}

            </label>

          ))}

          <button
            type="button"
            onClick={resetFilters}
            className="flex items-center gap-2 rounded-lg border border-border px-4 py-2.5 text-sm"
          >

            <RotateCcw size={15} />

            Reset

          </button>

        </div>

      )}

      <AdminDataTable
        columns={columns}
        rows={query.data?.content ?? []}
        rowKey={rowKey}
        page={page}
        totalPages={query.data?.totalPages ?? 0}
        totalElements={query.data?.totalElements ?? 0}
        onPageChange={setPage}
        isLoading={query.isLoading}
        isFetching={query.isFetching}
        isError={query.isError}
        onRetry={() => query.refetch()}
      />

    </div>
  );
}