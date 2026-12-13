import { Server } from 'lucide-react';

import {
  formatMemory,
  formatUptime,
  formatAdminNumber,
  formatAdminDateTime,
} from '../adminUtils';

export default function AdminSystemHealth({
  data,
  isLoading,
  isError,
}) {
  const runtime = data?.runtime;

  const database = data?.database;

  const healthy = data?.status === 'UP';

  const rawHeapUsage = Number(
    runtime?.heapUsagePercentage
  );

  const heapUsage = Number.isFinite(rawHeapUsage)
    ? Math.min(100, Math.max(0, rawHeapUsage))
    : null;

  const metrics = [
    {
      label: 'Database',
      value: database?.status ?? '—',
    },
    {
      label: 'Database response',
      value: database?.responseTimeMs != null
        ? `${database.responseTimeMs} ms`
        : '—',
    },
    {
      label: 'Application uptime',
      value: formatUptime(runtime?.uptimeSeconds),
    },
    {
      label: 'Available processors',
      value: formatAdminNumber(
        runtime?.availableProcessors
      ),
    },
    {
      label: 'Active JVM threads',
      value: formatAdminNumber(
        runtime?.activeThreads
      ),
    },
  ];

  return (
    <section className="rounded-xl border border-border bg-surface p-5">

      <div className="flex items-center justify-between gap-3">

        <div className="flex items-center gap-2">
          <Server
            size={18}
            className="text-primary"
          />

          <h2 className="font-semibold">
            System Health
          </h2>
        </div>

        {data && !isError && (
          <span
            className={`rounded-full px-3 py-1 text-xs font-medium ${
              healthy
                ? 'bg-emerald-500/10 text-emerald-400'
                : 'bg-amber-500/10 text-amber-400'
            }`}
          >
            {healthy ? 'Operational' : data.status}
          </span>
        )}

      </div>

      {isLoading ? (

        <div className="mt-5 h-48 animate-pulse rounded-lg bg-surface-hover" />

      ) : isError || !data ? (

        <p className="mt-5 text-sm text-amber-400">
          System health unavailable
        </p>

      ) : (

        <>

          <div className="mt-5 rounded-lg border border-border bg-background p-4">

            <div className="flex justify-between text-sm">

              <span className="text-text-secondary">
                JVM Heap Usage
              </span>

              <span className="font-medium">
                {heapUsage === null
                  ? '—'
                  : `${heapUsage.toFixed(1)}%`}
              </span>

            </div>

            <div className="mt-3 h-2 overflow-hidden rounded-full bg-surface-hover">

              <div
                className={`h-full rounded-full ${
                  heapUsage >= 85
                    ? 'bg-red-500'
                    : heapUsage >= 70
                      ? 'bg-amber-500'
                      : 'bg-emerald-500'
                }`}
                style={{
                  width: `${heapUsage ?? 0}%`,
                }}
              />

            </div>

            <p className="mt-2 text-xs text-text-muted">
              {formatMemory(runtime?.usedMemoryBytes)}
              {' / '}
              {formatMemory(runtime?.maxMemoryBytes)}
            </p>

          </div>

          <div className="mt-4 divide-y divide-border">

            {metrics.map(({ label, value }) => (
              <div
                key={label}
                className="flex justify-between gap-4 py-3 text-sm"
              >
                <span className="text-text-secondary">
                  {label}
                </span>

                <span className="font-medium">
                  {value}
                </span>
              </div>
            ))}

          </div>

          <p className="mt-3 text-xs text-text-muted">
            Last checked: {formatAdminDateTime(data.checkedAt)}
          </p>

        </>

      )}

    </section>
  );
}