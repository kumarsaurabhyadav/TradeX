import { useState } from 'react';

import { Link } from 'react-router-dom';

import {

  RefreshCw,

  ChevronLeft,

  ChevronRight,

  AlertTriangle,

  ShieldCheck,

  ArrowUpRight,

  Info,

} from 'lucide-react';

import PageHeader from '../../components/common/PageHeader';

import Card from '../../components/ui/Card';

import WalletOverview from '../../features/wallet/WalletOverview';

import LedgerTransactionsTable from '../../features/wallet/LedgerTransactionsTable';

import {

  useWalletTransactions,

  useWalletReconciliation,

} from '../../features/wallet/useWalletLedger';

import {

  usePaperWallet,

} from '../../features/papertrading/usePaperTrading';

import {

  formatTradeTime,

} from '../../features/papertrading/paperTradeUtils';

import {

  getApiErrorMessage,

} from '../../services/api/apiError';

import {

  ROUTES,

} from '../../constants/routes';


// ==========================================
// CONFIGURATION
// ==========================================

const PAGE_SIZE = 20;


// ==========================================
// WALLET PAGE
// ==========================================

export default function WalletPage() {

  const [page, setPage] = useState(0);


  // Wallet balance.

  const walletQuery = usePaperWallet();


  // Ledger history.

  const transactionsQuery = useWalletTransactions({

    page,

    size: PAGE_SIZE,

  });


  // Ledger reconciliation.

  const reconciliationQuery =

    useWalletReconciliation();


  const wallet = walletQuery.data;


  const transactions =

    transactionsQuery.data?.content ?? [];


  const totalPages =

    transactionsQuery.data?.totalPages ??

    transactionsQuery.data?.page?.totalPages ??

    0;


  const totalElements =

    transactionsQuery.data?.totalElements ??

    transactionsQuery.data?.page?.totalElements ??

    0;


  const isRefreshing =

    walletQuery.isFetching ||

    transactionsQuery.isFetching ||

    reconciliationQuery.isFetching;


  // ==========================================
  // REFRESH
  // ==========================================

  function handleRefresh() {

    walletQuery.refetch();

    transactionsQuery.refetch();

    reconciliationQuery.refetch();
  }


  // ==========================================
  // RECONCILIATION
  // ==========================================

  function handleReconcile() {

    reconciliationQuery.refetch();

    walletQuery.refetch();
  }


  // ==========================================
  // PAGINATION
  // ==========================================

  function handlePreviousPage() {

    setPage(current =>

      Math.max(0, current - 1)

    );
  }


  function handleNextPage() {

    if (page + 1 < totalPages) {

      setPage(current => current + 1);

    }
  }


  return (

    <div className="space-y-6">

      {/* Page header */}

      <PageHeader

        title="Wallet"

        description="Manage your funds and inspect your financial ledger."

      >

        <button

          type="button"

          disabled={isRefreshing}

          onClick={handleRefresh}

          className="flex items-center gap-2 rounded-lg border border-border px-4 py-2 text-sm disabled:opacity-50"

        >

          <RefreshCw

            size={16}

            className={

              isRefreshing

                ? 'animate-spin'

                : ''

            }

          />

          Refresh

        </button>


        <Link

          to={ROUTES.MARKET}

          className="flex items-center gap-2 rounded-lg bg-primary/10 px-4 py-2 text-sm font-medium text-primary"

        >

          Start Trading

          <ArrowUpRight size={16} />

        </Link>

      </PageHeader>


      {/* Wallet information */}

      {wallet && (

        <div className="flex flex-wrap items-center gap-4 text-xs text-text-secondary">

          <span>

            Wallet #{wallet.walletId}

          </span>

          <span>

            Currency: {wallet.currency ?? 'INR'}

          </span>

          <span>

            Last updated: {

              formatTradeTime(wallet.updatedAt)

            } IST

          </span>

        </div>

      )}


      {/* Wallet error */}

      {walletQuery.isError && (

        <div

          role="alert"

          className="flex items-start gap-3 rounded-lg bg-red-500/10 p-4"

        >

          <AlertTriangle

            size={20}

            className="shrink-0 text-red-400"

          />

          <div>

            <p className="text-sm font-medium text-red-400">

              Wallet could not be refreshed

            </p>

            <p className="mt-1 text-xs text-text-secondary">

              {getApiErrorMessage(

                walletQuery.error

              )}

            </p>

          </div>

        </div>

      )}


      {/* Wallet balance and reconciliation */}

      <WalletOverview

        wallet={wallet}

        isWalletLoading={walletQuery.isPending}

        reconciliation={reconciliationQuery.data}

        isReconciliationLoading={

          reconciliationQuery.isPending

        }

        isReconciliationFetching={

          reconciliationQuery.isFetching

        }

        isReconciliationError={

          reconciliationQuery.isError

        }

        onReconcile={handleReconcile}

      />


      {/* Virtual wallet information */}

      <div className="flex items-start gap-3 rounded-lg border border-primary/20 bg-primary/5 p-4">

        <Info

          size={20}

          className="shrink-0 text-primary"

        />

        <div>

          <p className="text-sm font-medium">

            Virtual Trading Wallet

          </p>

          <p className="mt-1 text-xs leading-relaxed text-text-secondary">

            Your TradeX wallet uses simulated funds.

            All purchases, sales, reservations and

            refunds are recorded in the financial ledger.

            Real deposits and withdrawals are not supported.

          </p>

        </div>

      </div>


      {/* Ledger transactions */}

      <Card className="overflow-hidden">

        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-border p-5">

          <div>

            <h2 className="text-lg font-semibold">

              Financial Ledger

            </h2>

            <p className="mt-1 text-xs text-text-secondary">

              Complete history of your wallet account entries

            </p>

          </div>


          <div className="flex items-center gap-2">

            <span className="rounded-lg bg-primary/10 px-3 py-2 text-xs font-medium text-primary">

              {transactionsQuery.isPending

                ? 'Loading...'

                : transactionsQuery.isError

                  ? 'Unavailable'

                  : `${totalElements} entries`}

            </span>

          </div>

        </div>


        {/* Ledger error */}

        {transactionsQuery.isError ? (

          <div className="space-y-3 p-6">

            <p className="text-sm text-red-400">

              {getApiErrorMessage(

                transactionsQuery.error

              )}

            </p>

            <button

              type="button"

              onClick={() =>

                transactionsQuery.refetch()

              }

              className="text-sm text-primary"

            >

              Try Again

            </button>

          </div>

        ) : (

          <LedgerTransactionsTable

            transactions={transactions}

            isLoading={transactionsQuery.isPending}

          />

        )}


        {/* Pagination */}

        <div className="flex flex-wrap items-center justify-between gap-4 border-t border-border p-4">

          <p className="text-xs text-text-secondary">

            {transactionsQuery.isPending

              ? 'Loading ledger entries...'

              : transactionsQuery.isError

                ? 'Ledger entries unavailable'

                : totalElements === 0

                  ? 'No ledger entries'

                  : transactions.length === 0

                    ? `${totalElements} ledger entries`

                    : `Showing ${page * PAGE_SIZE + 1}–${page * PAGE_SIZE + transactions.length} of ${totalElements} entries`

            }

          </p>


          <div className="flex items-center gap-3">

            <button

              type="button"

              aria-label="Previous page"

              disabled={

                page === 0 ||

                transactionsQuery.isFetching

              }

              onClick={handlePreviousPage}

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

                transactionsQuery.isFetching

              }

              onClick={handleNextPage}

              className="rounded-lg border border-border p-2 disabled:opacity-40"

            >

              <ChevronRight size={16} />

            </button>

          </div>

        </div>

      </Card>


      {/* Ledger disclaimer */}

      <div className="flex items-center gap-2 text-xs text-text-secondary">

        <ShieldCheck

          size={16}

          className="shrink-0 text-primary"

        />

        Financial ledger entries are read-only.

        All transactions use virtual funds.

      </div>

    </div>

  );
}