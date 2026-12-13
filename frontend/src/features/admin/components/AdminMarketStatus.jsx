import { Radio, Wifi, WifiOff } from 'lucide-react';

import {
  formatAdminNumber,
  formatAdminDateTime,
} from '../adminUtils';

import {
  getAdminMarketSession,
  getAdminProviderStatus,
} from '../adminMarketUtils';

export default function AdminMarketStatus({
  data,
  isLoading,
  isError,
}) {
  const connection = data?.connectionStatus;

  const subscriptions = data?.subscriptionManagement;

  const session = getAdminMarketSession();

  const providerStatus = getAdminProviderStatus(
    data,
    session
  );

  const managedCount =
    subscriptions?.managedSubscriptionCount;

  const maximumCount =
    subscriptions?.maximumManagedSubscriptions;

  const capacity =
    Number.isFinite(managedCount) &&
    Number.isFinite(maximumCount) &&
    maximumCount > 0
      ? Math.min(
          100,
          Math.max(
            0,
            (managedCount / maximumCount) * 100
          )
        )
      : null;

  const metrics = [
    ['Provider subscriptions', connection?.subscriptionCount],
    ['Managed subscriptions', managedCount],
    ['Maximum subscriptions', maximumCount],
    ['Cached market ticks', connection?.cachedTicks],
    ['Reconnect attempts', connection?.reconnectAttempts],
  ];

  return (
    <section className="rounded-xl border border-border bg-surface p-5">

      <div className="flex flex-wrap items-center justify-between gap-3">

        <div className="flex items-center gap-2">

          <Radio size={18} className="text-primary" />

          <h2 className="font-semibold">
            Market Data Provider
          </h2>

        </div>

        {data && !isError && (
          <span
            className={`rounded-full px-3 py-1 text-xs font-medium ${providerStatus.color}`}
          >
            {providerStatus.label}
          </span>
        )}

      </div>

      {isLoading ? (

        <div className="mt-5 h-48 animate-pulse rounded-lg bg-surface-hover" />

      ) : isError || !data ? (

        <p className="mt-5 text-sm text-amber-400">
          Provider status unavailable
        </p>

      ) : (

        <>

          <div className="mt-5 rounded-lg border border-border bg-background p-4">

            <p className="text-xs text-text-muted">
              Configured Provider
            </p>

            <p className="mt-2 text-lg font-semibold">
              {data.provider === 'ANGEL_ONE'
                ? 'Angel One SmartAPI'
                : data.provider}
            </p>

            <p className="mt-2 text-xs text-text-secondary">
              {providerStatus.description}
            </p>

          </div>

          <div className="mt-4 grid grid-cols-2 gap-3">

            <div className="rounded-lg border border-border p-3">

              <p className="text-xs text-text-muted">
                Market Session
              </p>

              <p className="mt-2 text-sm font-semibold">
                {session.replaceAll('_', ' ')}
              </p>

            </div>

            <div className="rounded-lg border border-border p-3">

              <p className="text-xs text-text-muted">
                WebSocket
              </p>

              <div className="mt-2 flex items-center gap-2 text-sm font-semibold">

                {data.connected
                  ? <Wifi size={15} className="text-emerald-400" />
                  : <WifiOff size={15} className="text-text-muted" />}

                {data.connected
                  ? 'Connected'
                  : 'Disconnected'}

              </div>

            </div>

          </div>

          <div className="mt-4 rounded-lg border border-border p-4">

            <div className="flex justify-between text-sm">

              <span className="text-text-secondary">
                Subscription Capacity
              </span>

              <span className="font-medium">
                {formatAdminNumber(managedCount)}
                {' / '}
                {formatAdminNumber(maximumCount)}
              </span>

            </div>

            {capacity !== null && (
              <div className="mt-3 h-2 overflow-hidden rounded-full bg-background">

                <div
                  className={`h-full rounded-full ${
                    capacity >= 85
                      ? 'bg-amber-500'
                      : 'bg-primary'
                  }`}
                  style={{
                    width: `${capacity}%`,
                  }}
                />

              </div>
            )}

          </div>

          <div className="mt-4 divide-y divide-border">

            {metrics.map(([label, value]) => (
              <div
                key={label}
                className="flex justify-between gap-4 py-3 text-sm"
              >

                <span className="text-text-secondary">
                  {label}
                </span>

                <span className="font-medium">
                  {formatAdminNumber(value)}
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