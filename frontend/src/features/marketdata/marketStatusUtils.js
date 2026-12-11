export function getMarketFeedStatus({
  marketSession,
  isConnected,
  hasLiveData,
}) {

  if (marketSession === 'CLOSED') {
    return {
      label: 'Market Closed',
      color: 'bg-gray-500',
      textColor: 'text-text-muted',
      animated: false,
    };
  }

  if (marketSession === 'PRE_MARKET') {
    return {
      label: 'Pre-Market',
      color: 'bg-amber-500',
      textColor: 'text-amber-400',
      animated: false,
    };
  }

  if (isConnected && hasLiveData) {
    return {
      label: 'Live Market',
      color: 'bg-emerald-500',
      textColor: 'text-emerald-400',
      animated: true,
    };
  }

  if (isConnected) {
    return {
      label: 'Waiting for ticks',
      color: 'bg-amber-500',
      textColor: 'text-amber-400',
      animated: false,
    };
  }

  return {
    label: 'REST Fallback',
    color: 'bg-amber-500',
    textColor: 'text-amber-400',
    animated: false,
  };
}