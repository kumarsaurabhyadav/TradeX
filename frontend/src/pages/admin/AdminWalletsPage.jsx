import { Link } from 'react-router-dom';

import {
  Wallet,
  ArrowUpRight,
} from 'lucide-react';

import {
  useAdminWallets,
} from '../../features/admin/useAdminData';

import {
  formatAdminCurrency,
  formatAdminDateTime,
} from '../../features/admin/adminUtils';

import AdminRecordsPage from '../../features/admin/components/AdminRecordsPage';

import AdminFinancialOverview from '../../features/admin/components/AdminFinancialOverview';

const FILTERS = [
  {
    key: 'userId',
    label: 'User ID',
    numeric: true,
    placeholder: 'Find wallet by user ID',
  },
];

const COLUMNS = [
  {
    key: 'walletId',
    label: 'Wallet ID',
  },
  {
    key: 'userEmail',
    label: 'Account Owner',
    render: (wallet) => (
      <div>

        <p className="font-medium">
          {wallet.userEmail ?? '—'}
        </p>

        <p className="mt-1 text-xs text-text-muted">
          User #{wallet.userId}
        </p>

      </div>
    ),
  },
  {
    key: 'availableBalance',
    label: 'Available Balance',
    render: (wallet) => (
      <span className="font-medium text-emerald-400">
        {formatAdminCurrency(
          wallet.availableBalance
        )}
      </span>
    ),
  },
  {
    key: 'lockedBalance',
    label: 'Locked Balance',
    render: (wallet) => (
      <span className="text-amber-400">
        {formatAdminCurrency(
          wallet.lockedBalance
        )}
      </span>
    ),
  },
  {
    key: 'totalBalance',
    label: 'Total Balance',
    render: (wallet) =>
      formatAdminCurrency(wallet.totalBalance),
  },
  {
    key: 'currency',
    label: 'Currency',
  },
  {
    key: 'updatedAt',
    label: 'Last Updated',
    render: (wallet) =>
      formatAdminDateTime(wallet.updatedAt),
  },
  {
    key: 'actions',
    label: 'Actions',
    render: (wallet) => (
      <Link
        to={`/admin/wallets/${wallet.walletId}`}
        className="inline-flex items-center gap-2 rounded-lg border border-border px-3 py-2 text-xs hover:bg-background"
      >
        View Wallet

        <ArrowUpRight size={14} />
      </Link>
    ),
  },
];

export default function AdminWalletsPage() {
  return (
    <AdminRecordsPage
      title="Wallet Management"
      description="Monitor platform-wide virtual funds and individual trader wallets."
      icon={Wallet}
      useRecords={useAdminWallets}
      columns={COLUMNS}
      rowKey="walletId"
      filters={FILTERS}
    >

      <AdminFinancialOverview />

    </AdminRecordsPage>
  );
}