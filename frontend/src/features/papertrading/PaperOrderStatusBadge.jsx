const STATUS_STYLES = {

  PENDING:
    'bg-yellow-500/10 text-yellow-400',

  OPEN:
    'bg-blue-500/10 text-blue-400',

  FILLED:
    'bg-emerald-500/10 text-emerald-400',

  CANCELLED:
    'bg-gray-500/10 text-gray-400',

  REJECTED:
    'bg-red-500/10 text-red-400',
};


export default function PaperOrderStatusBadge({
  status,
}) {

  const style =
    STATUS_STYLES[status] ??
    'bg-gray-500/10 text-gray-400';

  return (

    <span
      className={`inline-flex rounded-full px-2.5 py-1 text-xs font-medium ${style}`}
    >

      {status ?? 'UNKNOWN'}

    </span>

  );
}
