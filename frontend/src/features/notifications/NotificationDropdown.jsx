import { useState } from 'react';

import {

  Bell,

  BellOff,

  CheckCheck,

  Trash2,

  RefreshCw,

  AlertTriangle,

  LoaderCircle,

  X,

} from 'lucide-react';

import {
  useAppSelector,
} from '../../hooks/useAppSelector';

import NotificationItem from './NotificationItem';

import {

  selectNotifications,

  selectUnreadNotificationCount,

  selectNotificationSyncing,

  selectNotificationSyncError,

  selectNotificationLastSyncedAt,

} from './notificationSlice';

import {
  useNotificationActions,
} from './useNotificationActions';

import {
  requestNotificationSync,
} from './useNotificationHistorySync';

import {
  formatNotificationTime,
} from './notificationUtils';


// ==========================================
// NOTIFICATION DROPDOWN
// ==========================================

export default function NotificationDropdown({
  onClose,
}) {

  const notifications = useAppSelector(
    selectNotifications
  );

  const unreadCount = useAppSelector(
    selectUnreadNotificationCount
  );

  const isSyncing = useAppSelector(
    selectNotificationSyncing
  );

  const syncError = useAppSelector(
    selectNotificationSyncError
  );

  const lastSyncedAt = useAppSelector(
    selectNotificationLastSyncedAt
  );

  const {

    markAsRead,

    markAllAsRead,

    dismissNotification,

    dismissAll,

    isPending,

  } = useNotificationActions();


  const [filter, setFilter] = useState('ALL');

  const [confirmClear, setConfirmClear] = useState(false);


  const visibleNotifications =

    filter === 'UNREAD'

      ? notifications.filter(item => !item.read)

      : notifications;


// ==========================================
// CLEAR HISTORY
// ==========================================

  async function handleClearHistory() {

    const success = await dismissAll();

    if (success) {

      setConfirmClear(false);

      setFilter('ALL');

    }

  }


// ==========================================
// RENDER
// ==========================================

  return (

    <section

      id="notification-dropdown"

      aria-label="Trading notifications"

      aria-busy={isSyncing || isPending}

      className="absolute right-0 top-full z-50 mt-3 w-[min(380px,calc(100vw-2rem))] overflow-hidden rounded-xl border border-border bg-sidebar shadow-2xl"

    >

      {/* HEADER */}

      <div className="flex items-center justify-between gap-3 border-b border-border p-4">

        <div className="flex items-center gap-3">

          <Bell
            size={20}
            className="text-primary"
          />

          <div>

            <h2 className="font-semibold">

              Notifications

            </h2>

            <p className="mt-1 text-xs text-text-secondary">

              {unreadCount} unread notifications

            </p>

          </div>

        </div>


        <div className="flex items-center gap-1">

          <button

            type="button"

            title="Refresh notifications"

            aria-label="Refresh notifications"

            disabled={isSyncing || isPending}

            onClick={requestNotificationSync}

            className="rounded-md p-2 text-text-secondary hover:bg-background disabled:opacity-40"

          >

            <RefreshCw

              size={16}

              className={isSyncing ? 'animate-spin' : ''}

            />

          </button>


          <button

            type="button"

            aria-label="Close notifications"

            onClick={onClose}

            className="rounded-md p-2 text-text-secondary hover:bg-background"

          >

            <X size={18} />

          </button>

        </div>

      </div>


      {/* FILTERS */}

      <div className="flex items-center justify-between gap-2 border-b border-border px-4 py-3">

        <div className="flex gap-1">

          {['ALL', 'UNREAD'].map(value => (

            <button

              key={value}

              type="button"

              aria-pressed={filter === value}

              onClick={() => setFilter(value)}

              className={`rounded-md px-3 py-1.5 text-xs ${
                filter === value
                  ? 'bg-primary/10 text-primary'
                  : 'text-text-secondary'
              }`}

            >

              {value === 'ALL' ? 'All' : 'Unread'}

            </button>

          ))}

        </div>


        <button

          type="button"

          disabled={unreadCount === 0 || isPending}

          onClick={markAllAsRead}

          className="flex items-center gap-1 text-xs text-primary disabled:opacity-40"

        >

          <CheckCheck size={15} />

          Mark all read

        </button>

      </div>


      {/* SYNC ERROR */}

      {syncError && (

        <div className="flex items-start gap-2 border-b border-amber-500/20 bg-amber-500/10 p-3 text-xs text-amber-400">

          <AlertTriangle
            size={15}
            className="shrink-0"
          />

          <span>

            {syncError} Showing available history.

          </span>

        </div>

      )}


      {/* MUTATION STATUS */}

      {isPending && (

        <div className="flex items-center justify-center gap-2 border-b border-border p-2 text-xs text-text-secondary">

          <LoaderCircle
            size={14}
            className="animate-spin"
          />

          Updating notifications...

        </div>

      )}


      {/* NOTIFICATION LIST */}

      <div className="max-h-[420px] overflow-y-auto">

        {isSyncing && notifications.length === 0 ? (

          <div className="flex flex-col items-center gap-3 p-12 text-text-secondary">

            <LoaderCircle
              size={26}
              className="animate-spin text-primary"
            />

            <p className="text-xs">

              Loading notifications...

            </p>

          </div>

        ) : visibleNotifications.length === 0 ? (

          <div className="space-y-3 px-5 py-12 text-center">

            <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-primary/10">

              <BellOff
                size={24}
                className="text-primary"
              />

            </div>

            <p className="text-sm font-medium">

              {filter === 'UNREAD'
                ? 'You are all caught up'
                : 'No notifications yet'}

            </p>

            <p className="text-xs text-text-secondary">

              Trading updates will appear here.

            </p>

          </div>

        ) : (

          visibleNotifications.map(notification => (

            <NotificationItem

              key={notification.id}

              notification={notification}

              onRead={markAsRead}

              onRemove={dismissNotification}

              disabled={isPending}

            />

          ))

        )}

      </div>


      {/* FOOTER */}

      <div className="space-y-3 border-t border-border p-3">

        {confirmClear ? (

          <div className="space-y-3 rounded-lg border border-red-500/20 bg-red-500/10 p-3">

            <p className="text-xs text-red-400">

              Clear all notification history?

              This applies to all your devices.

            </p>

            <div className="flex justify-end gap-2">

              <button

                type="button"

                disabled={isPending}

                onClick={() => setConfirmClear(false)}

                className="rounded-md border border-border px-3 py-1.5 text-xs disabled:opacity-40"

              >

                Cancel

              </button>

              <button

                type="button"

                disabled={isPending}

                onClick={handleClearHistory}

                className="rounded-md bg-red-500 px-3 py-1.5 text-xs font-medium text-white hover:bg-red-600 disabled:opacity-40"

              >

                {isPending ? 'Clearing...' : 'Clear all'}

              </button>

            </div>

          </div>

        ) : (

          <button

            type="button"

            disabled={notifications.length === 0 || isPending}

            onClick={() => setConfirmClear(true)}

            className="flex w-full items-center justify-center gap-2 rounded-md p-2 text-xs text-red-400 hover:bg-red-500/10 disabled:cursor-not-allowed disabled:opacity-40"

          >

            <Trash2 size={14} />

            Clear notification history

          </button>

        )}


        <div className="space-y-1 text-center text-[11px] text-text-secondary">

          <p>

            Notifications synchronized with your account

          </p>

          {lastSyncedAt && (

            <p>

              Last synced: {formatNotificationTime(lastSyncedAt)}

            </p>

          )}

        </div>

      </div>

    </section>

  );

}