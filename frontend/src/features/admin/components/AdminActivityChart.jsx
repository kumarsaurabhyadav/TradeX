import { useState } from 'react';

import { Activity, AlertTriangle } from 'lucide-react';

import {
  ResponsiveContainer,
  BarChart,
  Bar,
  CartesianGrid,
  XAxis,
  YAxis,
  Tooltip,
} from 'recharts';

import {
  formatAdminNumber,
  formatAdminCurrency,
  formatAdminCompactCurrency,
} from '../adminUtils';

const METRICS = [
  {
    key: 'orders',
    label: 'Orders',
    color: '#3b82f6',
  },
  {
    key: 'trades',
    label: 'Trades',
    color: '#10b981',
  },
  {
    key: 'newTraders',
    label: 'New Traders',
    color: '#8b5cf6',
  },
  {
    key: 'tradeValue',
    label: 'Trading Value',
    color: '#f59e0b',
  },
];

const RANGES = [7, 14, 30, 60, 90];

function formatDate(value) {
  return new Date(`${value}T00:00:00+05:30`)
    .toLocaleDateString('en-IN', {
      day: 'numeric',
      month: 'short',
      timeZone: 'Asia/Kolkata',
    });
}

export default function AdminActivityChart({
  data,
  days,
  onDaysChange,
  isLoading,
  isError,
}) {
  const [metric, setMetric] = useState('orders');

  const activity = data?.dailyActivity ?? [];

  const selectedMetric = METRICS.find(
    (item) => item.key === metric
  );

  const isCurrency = metric === 'tradeValue';

  const chartData = activity.map((item) => ({
    ...item,
    tradeValue: Number(item.tradeValue),
  }));

  const hasActivity = chartData.some(
    (item) => Number(item[metric]) > 0
  );

  const summary = [
    {
      label: 'New Traders',
      value: formatAdminNumber(data?.totalNewTraders),
    },
    {
      label: 'Orders',
      value: formatAdminNumber(data?.totalOrders),
    },
    {
      label: 'Trades',
      value: formatAdminNumber(data?.totalTrades),
    },
    {
      label: 'Trading Value',
      value: formatAdminCurrency(data?.totalTradeValue),
    },
  ];

  return (
    <section className="min-w-0 rounded-xl border border-border bg-surface p-5">

      <div className="flex flex-wrap items-center justify-between gap-4">

        <div>
          <div className="flex items-center gap-2">
            <Activity
              size={18}
              className="text-primary"
            />

            <h2 className="font-semibold">
              Platform Activity
            </h2>
          </div>

          <p className="mt-1 text-xs text-text-muted">
            Daily platform activity · IST
          </p>
        </div>

        <select
          aria-label="Analytics date range"
          value={days}
          onChange={(event) =>
            onDaysChange(Number(event.target.value))
          }
          className="rounded-lg border border-border bg-background px-3 py-2 text-sm"
        >
          {RANGES.map((range) => (
            <option key={range} value={range}>
              Last {range} days
            </option>
          ))}
        </select>

      </div>

      <div className="mt-6 grid grid-cols-2 gap-4 lg:grid-cols-4">

        {summary.map(({ label, value }) => (
          <div key={label}>
            <p className="text-xs text-text-muted">
              {label}
            </p>

            <p className="mt-2 break-words text-xl font-semibold">
              {isError ? '—' : value}
            </p>
          </div>
        ))}

      </div>

      <div className="mt-6 flex flex-wrap gap-2">

        {METRICS.map((item) => (
          <button
            key={item.key}
            type="button"
            aria-pressed={metric === item.key}
            onClick={() => setMetric(item.key)}
            className={`rounded-lg px-3 py-2 text-xs font-medium ${
              metric === item.key
                ? 'bg-primary/10 text-primary'
                : 'bg-background text-text-secondary'
            }`}
          >
            {item.label}
          </button>
        ))}

      </div>

      {isError ? (

        <div className="flex h-64 items-center justify-center gap-2 text-sm text-amber-400">
          <AlertTriangle size={18} />
          Analytics unavailable
        </div>

      ) : isLoading ? (

        <div className="mt-5 h-64 animate-pulse rounded-lg bg-surface-hover" />

      ) : !hasActivity ? (

        <div className="flex h-64 flex-col items-center justify-center gap-2 text-text-muted">
          <Activity size={32} />

          <p className="text-sm">
            No {selectedMetric.label.toLowerCase()} recorded
          </p>

          <p className="text-xs">
            Try selecting a different date range.
          </p>
        </div>

      ) : (

        <div className="mt-6 h-72 w-full">

          <ResponsiveContainer width="100%" height="100%">

            <BarChart
              data={chartData}
              margin={{
                top: 10,
                right: 10,
                bottom: 5,
                left: 5,
              }}
            >

              <CartesianGrid
                stroke="#29313a"
                strokeDasharray="3 3"
                vertical={false}
              />

              <XAxis
                dataKey="date"
                tickFormatter={formatDate}
                tick={{
                  fill: '#8b95a5',
                  fontSize: 11,
                }}
                axisLine={false}
                tickLine={false}
                minTickGap={20}
              />

              <YAxis
                allowDecimals={isCurrency}
                domain={[0, 'auto']}
                tickFormatter={
                  isCurrency
                    ? formatAdminCompactCurrency
                    : formatAdminNumber
                }
                tick={{
                  fill: '#8b95a5',
                  fontSize: 11,
                }}
                axisLine={false}
                tickLine={false}
                width={65}
              />

              <Tooltip
                labelFormatter={formatDate}
                formatter={(value) => [
                  isCurrency
                    ? formatAdminCurrency(value)
                    : formatAdminNumber(value),
                  selectedMetric.label,
                ]}
                cursor={{
                  fill: 'rgba(148, 163, 184, 0.08)',
                }}
                contentStyle={{
                  backgroundColor: '#161b22',
                  border: '1px solid #30363d',
                  borderRadius: '10px',
                  color: '#e6edf3',
                }}
                labelStyle={{
                  color: '#e6edf3',
                }}
              />

              <Bar
                dataKey={metric}
                fill={selectedMetric.color}
                radius={[5, 5, 0, 0]}
                maxBarSize={40}
                isAnimationActive={false}
              />

            </BarChart>

          </ResponsiveContainer>

        </div>

      )}

    </section>
  );
}