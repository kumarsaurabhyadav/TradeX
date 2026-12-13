import {
  act,
  renderHook,
} from '@testing-library/react';

import {
  afterEach,
  beforeEach,
  describe,
  expect,
  it,
  vi,
} from 'vitest';

import { Provider } from 'react-redux';

import { store } from '../app/store/store';

import {
  setCredentials,
  logout,
} from '../features/auth/authSlice';

import {
  initializeNotifications,
  addNotification,
  resetNotifications,
} from '../features/notifications/notificationSlice';

import {
  useNotificationActions,
} from '../features/notifications/useNotificationActions';


const apiMocks = vi.hoisted(() => ({
  markRead: vi.fn(),
  markAllRead: vi.fn(),
  dismiss: vi.fn(),
  dismissAll: vi.fn(),
}));


vi.mock(
  '../features/notifications/notificationApi',
  () => ({
    markPaperNotificationAsRead:
      apiMocks.markRead,
    markAllPaperNotificationsAsRead:
      apiMocks.markAllRead,
    dismissPaperNotification:
      apiMocks.dismiss,
    dismissAllPaperNotifications:
      apiMocks.dismissAll,
  })
);


function createToken() {

  const payload = btoa(
    JSON.stringify({
      exp:
        Math.floor(Date.now() / 1000) + 3600,
    })
  );

  return `header.${payload}.signature`;

}


function createNotification(id) {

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
    occurredAt: '2026-01-05T10:00:00.000Z',
    receivedAt: '2026-01-05T10:00:00.000Z',
    read: false,
  };

}


function wrapper({ children }) {

  return (
    <Provider store={store}>
      {children}
    </Provider>
  );

}


describe('notification server synchronization', () => {

  beforeEach(() => {

    store.dispatch(logout());
    store.dispatch(resetNotifications());

    store.dispatch(
      setCredentials({
        userId: 1,
        fullName: 'Test Trader',
        email: 'trader@example.com',
        role: 'TRADER',
        accessToken: createToken(),
      })
    );

    store.dispatch(initializeNotifications(1));

    store.dispatch(
      addNotification({
        ownerId: 1,
        notification: createNotification('event-1'),
      })
    );

  });


  afterEach(() => {

    store.dispatch(logout());
    store.dispatch(resetNotifications());

  });


  it('updates local read state only after server success', async () => {

    apiMocks.markRead.mockResolvedValue(undefined);

    const { result } = renderHook(
      () => useNotificationActions(),
      { wrapper }
    );

    await act(async () => {

      await result.current.markAsRead('event-1');

    });

    expect(apiMocks.markRead)
      .toHaveBeenCalledWith('event-1');

    expect(
      store.getState().notifications
        .notifications[0].read
    ).toBe(true);

  });


  it('does not modify local state after server failure', async () => {

    apiMocks.markRead.mockRejectedValue(
      new Error('Server unavailable')
    );

    const { result } = renderHook(
      () => useNotificationActions(),
      { wrapper }
    );

    await act(async () => {

      await result.current.markAsRead('event-1');

    });

    expect(
      store.getState().notifications
        .notifications[0].read
    ).toBe(false);

  });


  it('dismisses a notification only after server success', async () => {

    apiMocks.dismiss.mockResolvedValue(undefined);

    const { result } = renderHook(
      () => useNotificationActions(),
      { wrapper }
    );

    await act(async () => {

      await result.current.dismissNotification('event-1');

    });

    expect(apiMocks.dismiss)
      .toHaveBeenCalledWith('event-1');

    expect(
      store.getState().notifications.notifications
    ).toHaveLength(0);

  });

});
