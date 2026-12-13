export function isFreshTimestamp({
  timestamp,
  now,
  maxAgeMs,
  maxFutureOffsetMs = 0,
}) {
  if (
    !Number.isFinite(timestamp) ||
    !Number.isFinite(now) ||
    !Number.isFinite(maxAgeMs)
  ) {
    return false;
  }

  const age = now - timestamp;

  return (
    age >= -maxFutureOffsetMs &&
    age <= maxAgeMs
  );
}


export function isFreshRestQuote({
  price,
  stale,
  hasError,
  fetchedAt,
  now,
  maxAgeMs,
}) {
  return (
    price !== null &&
    stale === false &&
    !hasError &&
    isFreshTimestamp({
      timestamp: fetchedAt,
      now,
      maxAgeMs,
    })
  );
}
