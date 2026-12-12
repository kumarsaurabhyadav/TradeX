import {

  CheckCircle2,

  Clock,

  XCircle,

  ShoppingCart,

  Bell,

  X,

} from 'lucide-react';

import {

  formatNotificationTime,

  getNotificationAppearance,

} from './notificationUtils';


// ==========================================
// NOTIFICATION ICON
// ==========================================

function getNotificationIcon(type) {

  switch (type) {

    case 'ORDER_PLACED':
      return ShoppingCart;

    case 'ORDER_EXECUTED':
      return CheckCircle2;

    case 'ORDER_CANCELLED':
      return Clock;

    case 'ORDER_REJECTED':
      return XCircle;

    default:
      return Bell;

  }

}


// ==========================================
// NOTIFICATION ITEM
// ==========================================

export default function NotificationItem({

  notification,

  onRead,

  onRemove,

  disabled = false,

}) {

  const Icon = getNotificationIcon(
    notification.type
  );

  const appearance = getNotificationAppearance(
    notification.type
  );

  return (

    <div
      className={`relative flex items-start gap-3 border-b border-border p-4 transition-colors ${
        notification.read
          ? 'bg-transparent'
          : 'bg-primary/5'
      }`}
    >

      <div
        className={`shrink-0 rounded-lg p-2.5 ${
          appearance.background
        } ${appearance.color}`}
      >

        <Icon size={18} />

      </div>


      <div className="min-w-0 flex-1">

        <div className="flex items-center gap-2">

          <h3 className="text-sm font-semibold">

            {notification.title}

          </h3>

          {!notification.read && (

            <span
              aria-label="Unread notification"
              className="h-2 w-2 shrink-0 rounded-full bg-primary"
            />

          )}

        </div>


        <p className="mt-1 break-words text-xs leading-relaxed text-text-secondary">

          {notification.message}

        </p>


        {notification.symbol && (

          <span
            className={`mt-2 inline-flex rounded-md px-2 py-1 text-[10px] font-medium ${
              appearance.background
            } ${appearance.color}`}
          >

            {notification.symbol}

            {' · '}

            {appearance.label}

          </span>

        )}


        <p className="mt-2 text-[11px] text-text-secondary">

          {formatNotificationTime(
            notification.occurredAt
          )}

        </p>


        {!notification.read && (

          <button

            type="button"

            disabled={disabled}

            onClick={() => onRead(notification.id)}

            className="mt-2 text-xs font-medium text-primary hover:underline disabled:cursor-not-allowed disabled:opacity-40"

          >

            Mark as read

          </button>

        )}

      </div>


      <button

        type="button"

        disabled={disabled}

        title="Remove notification"

        aria-label="Remove notification"

        onClick={() => onRemove(notification.id)}

        className="shrink-0 rounded-md p-1 text-text-secondary hover:bg-background hover:text-red-400 disabled:cursor-not-allowed disabled:opacity-40"

      >

        <X size={15} />

      </button>

    </div>

  );

}