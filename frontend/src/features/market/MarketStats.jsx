import {
  ChartNoAxesCombined,
  Search,
  Layers,
  Database,
} from 'lucide-react';

import Card from '../../components/ui/Card';


export default function MarketStats({
  totalInstruments,
  totalMatches = 0,
  visibleInstruments = 0,
  refreshedAt,
}) {

  const refreshTime = refreshedAt

    ? new Date(refreshedAt).toLocaleTimeString(
        'en-IN',
        {
          timeZone: 'Asia/Kolkata',
          hour: '2-digit',
          minute: '2-digit',
        }
      )

    : '—';


  const metrics = [

    {
      label: 'NSE Instruments',

      value: totalInstruments == null
        ? '—'
        : totalInstruments.toLocaleString('en-IN'),

      description: 'Available equity instruments',

      icon: ChartNoAxesCombined,

      color: 'text-primary',
    },

    {
      label: 'Matching Instruments',

      value: totalMatches.toLocaleString('en-IN'),

      description: 'Current search results',

      icon: Search,

      color: 'text-blue-400',
    },

    {
      label: 'Displayed Instruments',

      value: visibleInstruments,

      description: 'Stocks on current page',

      icon: Layers,

      color: 'text-primary',
    },

    {
      label: 'Master Refreshed',

      value: refreshTime,

      description: 'Instrument metadata · IST',

      icon: Database,

      color: 'text-profit',
    },

  ];


  return (

    <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">

      {metrics.map(({
        label,
        value,
        description,
        icon: Icon,
        color,
      }) => (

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
                size={20}
                className={color}
              />

            </div>

          </div>

          <p className="mt-4 text-2xl font-semibold tabular-nums">

            {value}

          </p>

          <p className="mt-2 text-xs text-text-muted">

            {description}

          </p>

        </Card>

      ))}

    </section>

  );
}