const STATUS_STYLES = {
  ACTIVE: 'bg-emerald-500/10 text-emerald-400',
  FILLED: 'bg-emerald-500/10 text-emerald-400',
  BUY: 'bg-emerald-500/10 text-emerald-400',

  ADMIN: 'bg-violet-500/10 text-violet-400',
  TRADER: 'bg-blue-500/10 text-blue-400',

  OPEN: 'bg-blue-500/10 text-blue-400',

  PENDING: 'bg-amber-500/10 text-amber-400',
  HALTED: 'bg-amber-500/10 text-amber-400',

  SUSPENDED: 'bg-red-500/10 text-red-400',
  REJECTED: 'bg-red-500/10 text-red-400',
  SELL: 'bg-red-500/10 text-red-400',

  INACTIVE: 'bg-gray-500/10 text-gray-400',
  CANCELLED: 'bg-gray-500/10 text-gray-400',
  DELISTED: 'bg-gray-500/10 text-gray-400',
};

export default function AdminStatusBadge({ status }) {
  return (
    <span
      className={`inline-flex rounded-full px-2.5 py-1 text-xs font-medium ${
        STATUS_STYLES[status] ??
        'bg-background text-text-secondary'
      }`}
    >
      {status?.replaceAll('_', ' ') ?? 'Unknown'}
    </span>
  );
}