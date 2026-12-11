import {
  useMarketSubscriptions,
} from './useMarketSubscriptions';

export function useMarketSubscription({
  symbol,
  enabled = true,
}) {
  const result = useMarketSubscriptions(
    symbol ? [symbol] : [],
    Boolean(enabled && symbol)
  );

  const subscription =
    result.subscriptions[0];

  if (!enabled || !symbol) {
    return {
      status: 'IDLE',
      error: null,
      isSubscribed: false,
    };
  }

  const status =
    subscription?.status ?? 'PENDING';

  const isSubscribed =
    status === 'REQUESTED';

  return {
    status: isSubscribed
      ? 'SUBSCRIBED'
      : status,

    error:
      subscription?.error ?? null,

    isSubscribed,
  };
}