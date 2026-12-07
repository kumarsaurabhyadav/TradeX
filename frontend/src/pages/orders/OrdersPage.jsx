import { useState } from 'react';

import { Link } from 'react-router-dom';

import {
  RefreshCw,
  ClipboardList,
  Clock,
  ChevronLeft,
  ChevronRight,
  ArrowUpRight,
} from 'lucide-react';

import PageHeader from '../../components/common/PageHeader';

import Card from '../../components/ui/Card';

import PaperOrdersTable from '../../features/papertrading/PaperOrdersTable';

import {
  usePaperOrders,
  useOpenPaperOrderCount,
} from '../../features/papertrading/usePaperTrading';

import {
  getApiErrorMessage,
} from '../../services/api/apiError';


const PAGE_SIZE = 20;


const FILTERS = [

  { label: 'All Orders', value: '' },

  { label: 'Open', value: 'OPEN' },

  { label: 'Filled', value: 'FILLED' },

  { label: 'Cancelled', value: 'CANCELLED' },

  { label: 'Rejected', value: 'REJECTED' },

  { label: 'Pending', value: 'PENDING' },

];


export default function OrdersPage() {

  const [status, setStatus] = useState('');

  const [page, setPage] = useState(0);


  const ordersQuery = usePaperOrders({

    page,

    size: PAGE_SIZE,

    status: status || undefined,

  });


  const openCountQuery =
    useOpenPaperOrderCount();


  const data = ordersQuery.data;

  const orders = data?.content ?? [];

  const totalPages =
    data?.totalPages ??
    data?.page?.totalPages ??
    0;

  const totalElements =
    data?.totalElements ??
    data?.page?.totalElements ??
    0;


  function handleStatusChange(value) {

    setStatus(value);

    setPage(0);
  }


  function handleRefresh() {

    ordersQuery.refetch();

    openCountQuery.refetch();
  }


  return (

    <div className="space-y-6">

      <PageHeader

        title="Orders"

        description="Track and manage your virtual trading orders."

      >

        <button

          type="button"

          disabled={ordersQuery.isFetching}

          onClick={handleRefresh}

          className="flex items-center gap-2 rounded-lg border border-border px-4 py-2 text-sm disabled:opacity-50"

        >

          <RefreshCw

            size={16}

            className={
              ordersQuery.isFetching
                ? 'animate-spin'
                : ''
            }

          />

          Refresh

        </button>


        <Link

          to="/market"

          className="flex items-center gap-2 rounded-lg bg-primary/10 px-4 py-2 text-sm text-primary"

        >

          New Order

          <ArrowUpRight size={16} />

        </Link>

      </PageHeader>


      <div className="grid gap-4 sm:grid-cols-2">

        <Card className="space-y-3 p-5">

          <div className="flex items-center justify-between">

            <p className="text-sm text-text-secondary">

              Matching Orders

            </p>

            <ClipboardList
              size={20}
              className="text-primary"
            />

          </div>

          <p className="text-3xl font-semibold">

            {ordersQuery.isPending ||
             ordersQuery.isError

              ? '—'

              : totalElements.toLocaleString('en-IN')}

          </p>

          <p className="text-xs text-text-secondary">

            Orders matching the selected filter

          </p>

        </Card>


        <Card className="space-y-3 p-5">

          <div className="flex items-center justify-between">

            <p className="text-sm text-text-secondary">

              Open Orders

            </p>

            <Clock
              size={20}
              className="text-blue-400"
            />

          </div>

          <p className="text-3xl font-semibold">

            {openCountQuery.data?.openOrders ?? '—'}

          </p>

          <p className="text-xs text-text-secondary">

            Waiting for eligible market prices

          </p>

        </Card>

      </div>


      <Card className="overflow-hidden">

        <div className="flex flex-wrap gap-2 border-b border-border p-4">

          {FILTERS.map(filter => (

            <button

              key={filter.label}

              type="button"

              onClick={() =>
                handleStatusChange(filter.value)
              }

              className={`rounded-lg px-4 py-2 text-sm transition-colors ${
                status === filter.value

                  ? 'bg-primary/10 font-medium text-primary'

                  : 'text-text-secondary hover:bg-background'
              }`}

            >

              {filter.label}

            </button>

          ))}

        </div>


        {ordersQuery.isError ? (

          <div className="space-y-3 p-6">

            <p className="text-sm text-red-400">

              {getApiErrorMessage(
                ordersQuery.error
              )}

            </p>

            <button

              type="button"

              onClick={handleRefresh}

              className="text-sm text-primary"

            >

              Try Again

            </button>

          </div>

        ) : (

          <PaperOrdersTable

            orders={orders}

            isLoading={ordersQuery.isPending}

          />

        )}


        <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border p-4">

          <p className="text-xs text-text-secondary">

            {totalElements === 0

              ? 'No matching orders'

              : `Showing ${page * PAGE_SIZE + 1}–${page * PAGE_SIZE + orders.length} of ${totalElements} orders`}

          </p>


          <div className="flex items-center gap-3">

            <button

              type="button"

              aria-label="Previous page"

              disabled={
                page === 0 ||
                ordersQuery.isFetching
              }

              onClick={() =>
                setPage(current => Math.max(0, current - 1))
              }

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
                ordersQuery.isFetching
              }

              onClick={() =>
                setPage(current => current + 1)
              }

              className="rounded-lg border border-border p-2 disabled:opacity-40"

            >

              <ChevronRight size={16} />

            </button>

          </div>

        </div>

      </Card>

    </div>

  );
}
