import {
  useEffect,
  useRef,
  useState,
} from 'react';

import { Search, X } from 'lucide-react';

import {
  useAdminStockRegistrationMutation,
} from '../useAdminActions';

import {
  useMarketInstruments,
} from '../../marketdata/useMarketData';

import {
  useDebounce,
} from '../../../hooks/useDebounce';


export default function AdminStockRegisterDialog({
  onClose,
}) {
  const [search, setSearch] = useState('');

  const [selectedSymbol, setSelectedSymbol] =
    useState('');

  const [reason, setReason] = useState('');

  const dialogRef = useRef(null);

  const mutation =
    useAdminStockRegistrationMutation();

  const debouncedSearch =
    useDebounce(search.trim(), 350);

  const instrumentQuery =
    useMarketInstruments({
      search: debouncedSearch,
      size: 10,
      enabled:
        debouncedSearch.length >= 2,
    });

  const valid =
    selectedSymbol.length > 0 &&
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
        symbol: selectedSymbol,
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
        aria-labelledby="register-stock-title"
        className="w-full max-w-xl rounded-xl border border-border bg-surface p-6 shadow-xl"
      >

        <div className="flex items-center justify-between">

          <h2
            id="register-stock-title"
            className="text-lg font-semibold"
          >
            Register NSE Instrument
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

            Search Angel One instrument master

            <div className="mt-2 flex items-center gap-2 rounded-lg border border-border bg-background px-3">

              <Search
                size={17}
                className="text-text-muted"
              />

              <input
                value={search}
                disabled={mutation.isPending}
                onChange={(event) =>
                  setSearch(event.target.value)
                }
                placeholder="Search symbol or company..."
                className="w-full bg-transparent py-3 outline-none"
              />

            </div>

          </label>

          {instrumentQuery.isFetching && (
            <p className="text-xs text-text-secondary">
              Searching instruments...
            </p>
          )}

          {instrumentQuery.data?.instruments
            ?.length > 0 && (

            <div className="max-h-48 overflow-y-auto rounded-lg border border-border">

              {instrumentQuery.data.instruments.map(
                (instrument) => (

                  <button
                    key={`${instrument.exchange}-${instrument.token}`}
                    type="button"
                    disabled={mutation.isPending}
                    onClick={() =>
                      setSelectedSymbol(
                        instrument.symbol
                      )
                    }
                    className={`w-full border-b border-border px-4 py-3 text-left last:border-b-0 ${
                      selectedSymbol === instrument.symbol
                        ? 'bg-primary/10'
                        : 'hover:bg-background'
                    }`}
                  >

                    <p className="font-medium">
                      {instrument.symbol}
                    </p>

                    <p className="text-xs text-text-muted">
                      {instrument.name} · {instrument.exchange}
                    </p>

                  </button>
                )
              )}

            </div>

          )}

          {selectedSymbol && (
            <p className="text-sm text-primary">
              Selected: {selectedSymbol}
            </p>
          )}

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
                ? 'Registering...'
                : 'Register Instrument'}
            </button>

          </div>

        </form>

      </section>

    </div>
  );
}
