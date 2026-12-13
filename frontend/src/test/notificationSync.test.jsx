import {
  act,
  renderHook,
  waitFor,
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
  useNotificationHistorySync,
} from '../features/notifications/useNotificationHistorySync';


const apiMocks = vi.hoisted(() => ({
  getNotifications: vi.fn(),
}));


vi.mock(
  '../features/notifications/notificationApi',
  () => ({
    getPaperNotifications:
      apiMocks.getNotifications,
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


function createServerEvent(eventId) {

  return {
    source: 'PAPER_TRADING',
    eventId,
    eventType: 'ORDER_EXECUTED',
    orderId: 2,
    stockId: 3,
    symbol: 'RELIANCE',
    message: 'Order executed',
    occurredAt: '2026-01-05T09:00:00.000Z',
    refreshRequired: true,
    read: false,
    readAt: null,
  };

}


function wrapper({ children }) {

  return (
    <Provider store={store}>
      {children}
    </Provider>
  );

}


describe('notification synchronization races', () => {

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

  });


  afterEach(() => {

    store.dispatch(logout());
    store.dispatch(resetNotifications());

  });


  it('does not overwrite a concurrent realtime event', async () => {

    let resolveResponse;

    apiMocks.getNotifications.mockImplementation(
      () => new Promise(resolve => {
        resolveResponse = resolve;
      })
    );

    const { result } = renderHook(
      () => useNotificationHistorySync({
        userId: 1,
        enabled: true,
      }),
      { wrapper }
    );

    let syncPromise;

    act(() => {

      syncPromise =
        result.current.syncNotificationHistory({
          force: true,
        });

    });

    await waitFor(() => {

      expect(apiMocks.getNotifications)
        .toHaveBeenCalled();

    });

    act(() => {

      store.dispatch(
        addNotification({
          ownerId: 1,
          notification: createNotification(
            'realtime-event'
          ),
        })
      );

    });

    await act(async () => {

      resolveResponse({
        content: [createServerEvent('server-event')],
      });

      await syncPromise;

    });

    expect(
      store.getState().notifications.notifications
        .map(item => item.id)
    ).toEqual(['realtime-event']);

  });

});
