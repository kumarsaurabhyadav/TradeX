import {
  Search,
  X,
  LoaderCircle,
} from 'lucide-react';

export default function MarketFilters({
  search,
  onSearchChange,
  isSearching = false,
}) {

  return (

    <div className="flex flex-wrap items-center gap-3 border-b border-border p-4">

      <div className="flex min-w-0 flex-1 items-center gap-3 rounded-lg border border-border bg-background px-3">

        <Search
          size={18}
          className="shrink-0 text-text-secondary"
        />

        <input
          type="search"
          value={search}
          maxLength={100}
          onChange={(event) =>
            onSearchChange(event.target.value)
          }
          placeholder="Search by stock symbol or company name..."
          aria-label="Search NSE instruments"
          className="h-11 w-full min-w-0 bg-transparent text-sm outline-none placeholder:text-text-muted"
        />

        {isSearching && (

          <LoaderCircle
            size={16}
            className="shrink-0 animate-spin text-primary"
          />

        )}

        {search && (

          <button
            type="button"
            onClick={() => onSearchChange('')}
            aria-label="Clear search"
            className="text-text-muted hover:text-text-primary"
          >

            <X size={17} />

          </button>

        )}

      </div>

      <div className="rounded-lg border border-border bg-background px-4 py-3 text-xs text-text-secondary">

        NSE Equity

      </div>

      <div className="rounded-lg border border-border bg-background px-4 py-3 text-xs text-text-secondary">

        Symbol: A–Z

      </div>

    </div>

  );
}