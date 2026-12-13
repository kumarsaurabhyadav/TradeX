import { describe, expect, it } from 'vitest';

import notificationReducer, {
  initializeNotifications,
  addNotification,
  mergeServerNotifications,
  markNotificationAsRead,
  markAllNotificationsAsRead,
  removeNotification,
  clearNotifications,
  selectNotifications,
} from '../features/notifications/notificationSlice';


function createNotification(id, occurredAt) {

  return {
    id,
    source: 'PAPER_TRADING',
    type: 'ORDER_PLACED',
    title: 'Order Placed',
    severity: 'success',
    message: 'Order placed',
    symbol: 'INFY',
    orderId: 1,
    stockId: 2,
    occurredAt,
    receivedAt: occurredAt,
    read: false,
  };

}


describe('notification Redux reducer', () => {

  it('prevents duplicate realtime notifications', () => {

    let state = notificationReducer(
      undefined,
      initializeNotifications(1)
    );

    const notification = createNotification(
      'event-1',
      '2026-01-05T10:00:00.000Z'
    );

    state = notificationReducer(
      state,
      addNotification({
        ownerId: 1,
        notification,
      })
    );

    state = notificationReducer(
      state,
      addNotification({
        ownerId: 1,
        notification,
      })
    );

    expect(state.notifications).toHaveLength(1);

  });


  it('does not let an old server response overwrite newer state', () => {

    let state = notificationReducer(
      undefined,
      initializeNotifications(1)
    );

    const expectedRevision = state.revision;

    state = notificationReducer(
      state,
      addNotification({
        ownerId: 1,
        notification: createNotification(
          'realtime-event',
          '2026-01-05T10:00:00.000Z'
        ),
      })
    );

    state = notificationReducer(
      state,
      mergeServerNotifications({
        ownerId: 1,
        expectedRevision,
        syncedAt: '2026-01-05T10:00:01.000Z',
        notifications: [
          createNotification(
            'old-server-event',
            '2026-01-05T09:00:00.000Z'
          ),
        ],
      })
    );

    expect(
      state.notifications.map(item => item.id)
    ).toEqual(['realtime-event']);

  });


  it('applies server read and dismissal state', () => {

    let state = notificationReducer(
      undefined,
      initializeNotifications(1)
    );

    const notification = createNotification(
      'event-1',
      '2026-01-05T10:00:00.000Z'
    );

    state = notificationReducer(
      state,
      addNotification({
        ownerId: 1,
        notification,
      })
    );

    state = notificationReducer(
      state,
      markNotificationAsRead('event-1')
    );

    expect(state.notifications[0].read).toBe(true);

    state = notificationReducer(
      state,
      removeNotification('event-1')
    );

    expect(state.notifications).toHaveLength(0);

  });


  it('does not restore dismissed notifications from server history', () => {

    let state = notificationReducer(
      undefined,
      initializeNotifications(1)
    );

    state = notificationReducer(
      state,
      addNotification({
        ownerId: 1,
        notification: createNotification(
          'event-1',
          '2026-01-05T10:00:00.000Z'
        ),
      })
    );

    state = notificationReducer(
      state,
      mergeServerNotifications({
        ownerId: 1,
        expectedRevision: state.revision,
        syncedAt: '2026-01-05T10:00:01.000Z',
        notifications: [],
      })
    );

    expect(state.notifications).toEqual([]);

  });


  it('resets notification state when switching accounts', () => {

    let state = notificationReducer(
      undefined,
      initializeNotifications(1)
    );

    state = notificationReducer(
      state,
      addNotification({
        ownerId: 1,
        notification: createNotification(
          'event-1',
          '2026-01-05T10:00:00.000Z'
        ),
      })
    );

    state = notificationReducer(
      state,
      initializeNotifications(2)
    );

    expect(state.ownerId).toBe(2);
    expect(state.notifications).toEqual([]);

  });


  it('supports bulk read and clear operations', () => {

    let state = notificationReducer(
      undefined,
      initializeNotifications(1)
    );

    state = notificationReducer(
      state,
      addNotification({
        ownerId: 1,
        notification: createNotification(
          'event-1',
          '2026-01-05T10:00:00.000Z'
        ),
      })
    );

    state = notificationReducer(
      state,
      addNotification({
        ownerId: 1,
        notification: createNotification(
          'event-2',
          '2026-01-05T10:01:00.000Z'
        ),
      })
    );

    state = notificationReducer(
      state,
      markAllNotificationsAsRead()
    );

    expect(
      state.notifications.every(item => item.read)
    ).toBe(true);

    state = notificationReducer(
      state,
      clearNotifications()
    );

    expect(state.notifications).toEqual([]);

  });


  it('does not expose notifications for a different auth owner', () => {

    const state = {
      auth: {
        isAuthenticated: true,
        user: {
          userId: 2,
        },
      },
      notifications: {
        ownerId: 1,
        notifications: [
          createNotification(
            'event-1',
            '2026-01-05T10:00:00.000Z'
          ),
        ],
      },
    };

    expect(selectNotifications(state)).toEqual([]);

  });

});
