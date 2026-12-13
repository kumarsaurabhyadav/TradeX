import {
  Wallet,
  IndianRupee,
  LockKeyhole,
  TrendingUp,
} from 'lucide-react';

import { useAdminFinance } from '../useAdminData';

import {
  formatAdminCurrency,
  formatAdminNumber,
  formatAdminDateTime,
} from '../adminUtils';

import AdminStatCard from './AdminStatCard';

export default function AdminFinancialOverview() {
  const query = useAdminFinance();

  const data = query.data;

  const stats = [
    {
      title: 'Total Wallets',
      value: formatAdminNumber(
        data?.totalWallets
      ),
      description: 'Registered virtual wallets',
      icon: Wallet,
      color: 'blue',
    },
    {
      title: 'Available Funds',
      value: formatAdminCurrency(
        data?.totalAvailableBalance
      ),
      description: 'Available virtual balance',
      icon: IndianRupee,
      color: 'green',
    },
    {
      title: 'Locked Funds',
      value: formatAdminCurrency(
        data?.totalLockedBalance
      ),
      description: 'Funds reserved for orders',
      icon: LockKeyhole,
      color: 'amber',
    },
    {
      title: 'Total Wallet Balance',
      value: formatAdminCurrency(
        data?.totalWalletBalance
      ),
      description: 'Available and locked funds',
      icon: Wallet,
      color: 'purple',
    },
    {
      title: 'Executed Trades',
      value: formatAdminNumber(
        data?.totalExecutedTrades
      ),
      description: 'Lifetime paper trades',
      icon: TrendingUp,
      color: 'blue',
    },
    {
      title: 'Executed Trading Value',
      value: formatAdminCurrency(
        data?.totalExecutedTradeValue
      ),
      description: 'Lifetime virtual trading value',
      icon: IndianRupee,
      color: 'green',
    },
  ];

  return (
    <section className="space-y-3">

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">

        {stats.map((stat) => (

          <AdminStatCard
            key={stat.title}
            {...stat}
            isLoading={query.isLoading}
            isError={query.isError}
          />

        ))}

      </div>

      <p className="text-right text-xs text-text-muted">
        Updated: {formatAdminDateTime(data?.generatedAt)}
      </p>

    </section>
  );
}