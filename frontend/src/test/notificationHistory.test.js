import { describe, expect, it } from 'vitest';

import {
  normalizeNotificationHistory,
} from '../features/notifications/notificationHistoryUtils';


function createEvent(eventId, read = false) {

  return {
    source: 'PAPER_TRADING',
    eventId,
    eventType: 'ORDER_EXECUTED',
    orderId: 10,
    stockId: 20,
    symbol: 'INFY',
    message: 'Order executed',
    occurredAt: '2026-01-05T10:00:00.000Z',
    refreshRequired: true,
    read,
    readAt: read
      ? '2026-01-05T10:01:00.000Z'
      : null,
  };

}


describe('notification history normalization', () => {

  it('normalizes server read status and removes duplicates', () => {

    const notifications =
      normalizeNotificationHistory({
        content: [
          createEvent('event-1', true),
          createEvent('event-1', false),
        ],
      });

    expect(notifications).toHaveLength(1);
    expect(notifications[0].read).toBe(true);

  });


  it('rejects invalid server history', () => {

    expect(() =>
      normalizeNotificationHistory({
        content: [{
          ...createEvent('event-1'),
          read: 'true',
        }],
      })
    ).toThrow(
      'Invalid notification read state'
    );

  });

});
