// ==========================================
// NOTIFICATION DATE FORMATTER
// ==========================================

const notificationDateFormatter =
  new Intl.DateTimeFormat('en-IN', {
    timeZone: 'Asia/Kolkata',
    day: '2-digit',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
    hour12: true,
  });


// ==========================================
// FORMAT NOTIFICATION TIME
// ==========================================

export function formatNotificationTime(value) {

  if (!value) {
    return 'Time unavailable';
  }

  const date = new Date(value);

  if (!Number.isFinite(date.getTime())) {
    return 'Time unavailable';
  }

  return notificationDateFormatter.format(date);

}


// ==========================================
// NOTIFICATION APPEARANCE
// ==========================================

export function getNotificationAppearance(type) {

  switch (type) {

    case 'ORDER_PLACED':

      return {
        label: 'Placed',
        color: 'text-blue-400',
        background: 'bg-blue-500/10',
      };


    case 'ORDER_EXECUTED':

      return {
        label: 'Executed',
        color: 'text-emerald-400',
        background: 'bg-emerald-500/10',
      };


    case 'ORDER_CANCELLED':

      return {
        label: 'Cancelled',
        color: 'text-amber-400',
        background: 'bg-amber-500/10',
      };


    case 'ORDER_REJECTED':

      return {
        label: 'Rejected',
        color: 'text-red-400',
        background: 'bg-red-500/10',
      };


    default:

      return {
        label: 'Update',
        color: 'text-primary',
        background: 'bg-primary/10',
      };

  }

}


// ==========================================
// FORMAT UNREAD COUNT
// ==========================================

export function formatUnreadCount(count) {

  if (!Number.isSafeInteger(count) || count <= 0) {
    return '';
  }

  return count > 99
    ? '99+'
    : String(count);

}