import {
  isPaperTradingEvent,
  createTradingNotification,
} from '../papertrading/paperTradingEvents';

const MAX_NOTIFICATIONS = 100;


// ==========================================
// NORMALIZE SERVER NOTIFICATIONS
// ==========================================

export function normalizeNotificationHistory(response) {

  if (!Array.isArray(response?.content)) {

    throw new Error(
      'Invalid notification history response'
    );

  }

  const uniqueNotifications = new Map();

  for (const event of response.content) {

    if (!isPaperTradingEvent(event)) {

      throw new Error(
        'Invalid notification event in server history'
      );

    }

    if (typeof event.read !== 'boolean') {

      throw new Error(
        'Invalid notification read state'
      );

    }

    if (uniqueNotifications.has(event.eventId)) {

      continue;

    }

    const notification = createTradingNotification(event);

    uniqueNotifications.set(event.eventId, {

      ...notification,

      read: event.read,

      readAt: event.readAt ?? null,

    });

  }

  return [...uniqueNotifications.values()]

    .sort((first, second) => {

      const difference =
        Date.parse(second.occurredAt) -
        Date.parse(first.occurredAt);

      return difference ||
        String(second.id).localeCompare(String(first.id));

    })

    .slice(0, MAX_NOTIFICATIONS);

}