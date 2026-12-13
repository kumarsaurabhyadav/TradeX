export function getAdminMarketSession(
  now = new Date()
) {
  const parts = new Intl.DateTimeFormat('en-IN', {
    timeZone: 'Asia/Kolkata',
    weekday: 'short',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(now);

  const values = Object.fromEntries(
    parts.map(({ type, value }) => [type, value])
  );

  if (
    values.weekday === 'Sat' ||
    values.weekday === 'Sun'
  ) {
    return 'CLOSED';
  }

  const minutes =
    Number(values.hour) * 60 +
    Number(values.minute);

  if (minutes < 9 * 60 + 15) {
    return 'PRE_MARKET';
  }

  if (minutes >= 15 * 60 + 30) {
    return 'CLOSED';
  }

  return 'OPEN';
}

export function getAdminProviderStatus(
  data,
  session
) {
  if (!data) {
    return {
      label: 'Unavailable',
      color: 'text-text-muted bg-background',
      description: 'Provider status is unavailable.',
    };
  }

  if (data.connected) {
    return {
      label: 'Connected',
      color: 'text-emerald-400 bg-emerald-500/10',
      description: 'Provider WebSocket is connected.',
    };
  }

  if (session === 'CLOSED') {
    return {
      label: 'Market Closed',
      color: 'text-text-secondary bg-background',
      description:
        'Regular market session is closed. Provider is disconnected.',
    };
  }

  if (session === 'PRE_MARKET') {
    return {
      label: 'Pre-Market',
      color: 'text-blue-400 bg-blue-500/10',
      description:
        'Regular trading session has not started.',
    };
  }

  if (data.running) {
    return {
      label: 'Connecting / Reconnecting',
      color: 'text-amber-400 bg-amber-500/10',
      description:
        'Provider service is running without an active connection.',
    };
  }

  return {
    label: 'Standby',
    color: 'text-amber-400 bg-amber-500/10',
    description:
      'Provider is disconnected and its service is stopped.',
  };
}