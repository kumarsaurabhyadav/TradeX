import {
  Wallet,
  BriefcaseBusiness,
  TrendingUp,
  LockKeyhole,
} from 'lucide-react';

import Card from '../../components/ui/Card';

const metrics = [
  {
    label: 'Portfolio Value',
    icon: BriefcaseBusiness,
    color: 'text-primary',
  },

  {
    label: 'Available Funds',
    icon: Wallet,
    color: 'text-blue-400',
  },

  {
    label: 'Total Profit / Loss',
    icon: TrendingUp,
    color: 'text-profit',
  },

  {
    label: 'Locked Funds',
    icon: LockKeyhole,
    color: 'text-warning',
  },
];

export default function MarketOverview() {
  return (
    <section className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">

      {metrics.map(({ label, icon: Icon, color }) => (

        <Card
          key={label}
          className="p-5"
        >

          <div className="flex items-center justify-between gap-3">

            <span className="text-sm text-text-secondary">
              {label}
            </span>

            <div className="rounded-lg bg-surface-hover p-2">

              <Icon
                size={19}
                className={color}
              />

            </div>

          </div>

          <p className="mt-4 text-3xl font-semibold tabular-numbers">
            —
          </p>

          <p className="mt-2 text-xs text-text-muted">
            Account data not loaded
          </p>

        </Card>

      ))}

    </section>
  );
}