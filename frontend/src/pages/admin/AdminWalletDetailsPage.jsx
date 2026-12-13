import {
  Link,
  useParams,
} from 'react-router-dom';

import {
  ArrowLeft,
  Wallet,
  IndianRupee,
  LockKeyhole,
  AlertTriangle,
} from 'lucide-react';

import {
  useAdminWallet,
} from '../../features/admin/useAdminData';

import {
  formatAdminCurrency,
  formatAdminDateTime,
} from '../../features/admin/adminUtils';

import AdminStatCard from '../../features/admin/components/AdminStatCard';

import AdminWalletLedger from '../../features/admin/components/AdminWalletLedger';

import AdminWalletReconciliation from '../../features/admin/components/AdminWalletReconciliation';

function WalletDetails({ walletId }) {
  const query = useAdminWallet(walletId);

  const wallet = query.data;

  return (
    <div className="space-y-6">

      <Link
        to="/admin/wallets"
        className="inline-flex items-center gap-2 text-sm text-text-secondary hover:text-primary"
      >

        <ArrowLeft size={17} />

        Back to Wallets

      </Link>

      {query.isLoading ? (

        <div className="h-40 animate-pulse rounded-xl bg-surface" />

      ) : query.isError || !wallet ? (

        <div className="rounded-xl border border-border bg-surface p-6">

          <div className="flex items-center gap-2 text-amber-400">

            <AlertTriangle size={20} />

            Unable to load wallet details

          </div>

          <button
            type="button"
            onClick={() => query.refetch()}
            className="mt-4 rounded-lg border border-border px-4 py-2 text-sm"
          >
            Retry
          </button>

        </div>

      ) : (

        <>

          <section className="rounded-xl border border-border bg-surface p-5">

            <h1 className="flex items-center gap-2 text-2xl font-bold">

              <Wallet className="text-primary" />

              Wallet #{wallet.walletId}

            </h1>

            <p className="mt-3 text-sm text-text-secondary">
              {wallet.userEmail ?? '—'}
            </p>

            <div className="mt-4 flex flex-wrap gap-6 text-xs text-text-muted">

              <span>
                User ID: {wallet.userId}
              </span>

              <span>
                Currency: {wallet.currency}
              </span>

              <span>
                Created: {formatAdminDateTime(wallet.createdAt)}
              </span>

            </div>

          </section>

          <div className="grid grid-cols-1 gap-4 md:grid-cols-3">

            <AdminStatCard
              title="Available Balance"
              value={formatAdminCurrency(
                wallet.availableBalance
              )}
              description="Available virtual funds"
              icon={IndianRupee}
              color="green"
            />

            <AdminStatCard
              title="Locked Balance"
              value={formatAdminCurrency(
                wallet.lockedBalance
              )}
              description="Reserved virtual funds"
              icon={LockKeyhole}
              color="amber"
            />

            <AdminStatCard
              title="Total Balance"
              value={formatAdminCurrency(
                wallet.totalBalance
              )}
              description="Available and locked funds"
              icon={Wallet}
              color="blue"
            />

          </div>

          <AdminWalletReconciliation
            walletId={walletId}
          />

          <AdminWalletLedger
            walletId={walletId}
          />

        </>

      )}

    </div>
  );
}

export default function AdminWalletDetailsPage() {
  const { walletId } = useParams();

  const validId =
    /^[1-9]\d{0,18}$/.test(walletId ?? '') &&
    BigInt(walletId) <= 9223372036854775807n;

  if (!validId) {
    return (
      <div className="space-y-4">

        <p className="text-amber-400">
          Invalid wallet ID.
        </p>

        <Link
          to="/admin/wallets"
          className="text-sm text-primary"
        >
          Back to Wallets
        </Link>

      </div>
    );
  }

  return (
    <WalletDetails
      key={walletId}
      walletId={walletId}
    />
  );
}