import { Link } from 'react-router-dom';

import {
  ArrowUpRight,
  RefreshCw,
} from 'lucide-react';

import Card from '../../components/ui/Card';

import PaperOrdersTable from './PaperOrdersTable';

import { usePaperOrders } from './usePaperTrading';

import {
  getApiErrorMessage,
} from '../../services/api/apiError';


export default function RecentPaperOrders() {

  const ordersQuery = usePaperOrders({

    page: 0,

    size: 5,

  });

  const orders =
    ordersQuery.data?.content ?? [];


  return (

    <Card className="overflow-hidden">

      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-border p-5">

        <div>

          <h2 className="font-semibold">

            Recent Orders

          </h2>

          <p className="mt-1 text-xs text-text-secondary">

            Latest orders across your trading account

          </p>

        </div>


        <div className="flex items-center gap-3">

          <button

            type="button"

            aria-label="Refresh orders"

            disabled={ordersQuery.isFetching}

            onClick={() => ordersQuery.refetch()}

            className="rounded-lg border border-border p-2"

          >

            <RefreshCw

              size={15}

              className={
                ordersQuery.isFetching
                  ? 'animate-spin'
                  : ''
              }

            />

          </button>


          <Link

            to="/orders"

            className="flex items-center gap-1 text-sm text-primary"

          >

            View All

            <ArrowUpRight size={15} />

          </Link>

        </div>

      </div>


      {ordersQuery.isError ? (

        <div className="p-5 text-sm text-red-400">

          {getApiErrorMessage(
            ordersQuery.error
          )}

        </div>

      ) : (

        <PaperOrdersTable

          orders={orders}

          isLoading={ordersQuery.isPending}

        />

      )}

    </Card>

  );
}
