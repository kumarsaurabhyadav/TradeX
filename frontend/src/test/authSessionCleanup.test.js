import {
  describe,
  expect,
  it,
} from 'vitest';

import { store } from '../app/store/store';

import {
  setCredentials,
  logout,
} from '../features/auth/authSlice';

import {
  clearSession,
} from '../features/auth/sessionService';

import {
  initializeNotifications,
  addNotification,
  resetNotifications,
} from '../features/notifications/notificationSlice';


function createToken() {

  const payload = btoa(
    JSON.stringify({
      exp:
        Math.floor(Date.now() / 1000) + 3600,
    })
  );

  return `header.${payload}.signature`;

}


describe('authentication cleanup', () => {

  it('clears auth and private notification state', () => {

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
        notification: {
          id: 'event-1',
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
        },
      })
    );

    clearSession();

    expect(
      store.getState().auth.isAuthenticated
    ).toBe(false);

    expect(
      store.getState().notifications.ownerId
    ).toBeNull();

    expect(
      store.getState().notifications.notifications
    ).toEqual([]);

  });

});
