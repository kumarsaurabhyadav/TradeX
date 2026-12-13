function toValidNumber(value) {
  if (
    value === null ||
    value === undefined ||
    typeof value === 'boolean' ||
    (typeof value === 'string' && !value.trim())
  ) {
    return null;
  }

  const number = Number(value);

  return Number.isFinite(number)
    ? number
    : null;
}

export function formatAdminNumber(value) {
  const number = toValidNumber(value);

  if (number === null) {
    return '—';
  }

  return new Intl.NumberFormat('en-IN').format(number);
}

export function formatAdminCurrency(value) {
  const number = toValidNumber(value);

  if (number === null) {
    return '—';
  }

  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2,
  }).format(number);
}

export function formatAdminCompactCurrency(value) {
  const number = toValidNumber(value);

  if (number === null) {
    return '—';
  }

  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    notation: 'compact',
    maximumFractionDigits: 2,
  }).format(number);
}

export function formatAdminDateTime(value) {
  if (!value) {
    return '—';
  }

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return '—';
  }

  return new Intl.DateTimeFormat('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'medium',
    timeZone: 'Asia/Kolkata',
  }).format(date);
}

export function formatMemory(bytes) {
  const number = toValidNumber(bytes);

  if (number === null || number < 0) {
    return '—';
  }

  const megabytes = number / (1024 * 1024);

  if (megabytes >= 1024) {
    return `${(megabytes / 1024).toFixed(2)} GB`;
  }

  return `${megabytes.toFixed(1)} MB`;
}

export function formatUptime(seconds) {
  const number = toValidNumber(seconds);

  if (number === null || number < 0) {
    return '—';
  }

  const total = Math.floor(number);

  const days = Math.floor(total / 86400);

  const hours = Math.floor(
    (total % 86400) / 3600
  );

  const minutes = Math.floor(
    (total % 3600) / 60
  );

  return `${days}d ${hours}h ${minutes}m`;
}