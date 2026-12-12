// ==========================================
// CONFIGURATION
// ==========================================

const STORAGE_PREFIX = 'tradex.notifications.v1';

const MAX_NOTIFICATIONS = 100;

const MAX_NOTIFICATION_AGE_MS =
  30 * 24 * 60 * 60 * 1000;

const VALID_TYPES = new Set([
  'ORDER_PLACED',
  'ORDER_EXECUTED',
  'ORDER_CANCELLED',
  'ORDER_REJECTED',
]);

const VALID_SEVERITIES = new Set([
  'success',
  'info',
  'error',
]);


// ==========================================
// STORAGE KEY
// ==========================================

function getStorageKey(ownerId) {

  if (
    ownerId == null ||
    String(ownerId).trim() === ''
  ) {
    return null;
  }

  return `${STORAGE_PREFIX}.${encodeURIComponent(
    String(ownerId)
  )}`;

}


// ==========================================
// VALIDATE NOTIFICATION
// ==========================================

function isValidNotification(notification) {

  if (
    !notification ||
    typeof notification !== 'object'
  ) {
    return false;
  }

  return (

    typeof notification.id === 'string' &&

    notification.id.trim().length > 0 &&

    notification.source === 'PAPER_TRADING' &&

    VALID_TYPES.has(notification.type) &&

    VALID_SEVERITIES.has(notification.severity) &&

    typeof notification.title === 'string' &&

    typeof notification.message === 'string' &&

    typeof notification.symbol === 'string' &&

    typeof notification.read === 'boolean' &&

    Number.isSafeInteger(notification.orderId) &&

    notification.orderId > 0 &&

    Number.isSafeInteger(notification.stockId) &&

    notification.stockId > 0 &&

    Number.isFinite(
      Date.parse(notification.occurredAt)
    ) &&

    Number.isFinite(
      Date.parse(notification.receivedAt)
    )

  );

}


// ==========================================
// SANITIZE NOTIFICATIONS
// ==========================================

function sanitizeNotifications(notifications) {

  if (!Array.isArray(notifications)) {
    return [];
  }

  const now = Date.now();

  const uniqueNotifications = new Map();

  notifications.forEach(notification => {

    if (!isValidNotification(notification)) {
      return;
    }

    const occurredAt = Date.parse(
      notification.occurredAt
    );

    const age = now - occurredAt;

    if (
      age > MAX_NOTIFICATION_AGE_MS ||
      age < -60_000
    ) {
      return;
    }

    if (!uniqueNotifications.has(notification.id)) {

      uniqueNotifications.set(
        notification.id,
        notification
      );

    }

  });

  return [...uniqueNotifications.values()]

    .sort(
      (first, second) =>
        Date.parse(second.occurredAt) -
        Date.parse(first.occurredAt)
    )

    .slice(0, MAX_NOTIFICATIONS);

}


// ==========================================
// LOAD STORED NOTIFICATIONS
// ==========================================

export function loadStoredNotifications(ownerId) {

  const storageKey = getStorageKey(ownerId);

  if (!storageKey) {
    return [];
  }

  try {

    const rawValue =
      window.localStorage.getItem(storageKey);

    if (!rawValue) {
      return [];
    }

    const storedData = JSON.parse(rawValue);

    if (
      storedData?.version !== 1 ||
      storedData.ownerId !== String(ownerId)
    ) {
      return [];
    }

    return sanitizeNotifications(
      storedData.notifications
    );

  } catch {

    return [];

  }

}


// ==========================================
// SAVE NOTIFICATIONS
// ==========================================

export function saveStoredNotifications(
  ownerId,
  notifications
) {

  const storageKey = getStorageKey(ownerId);

  if (!storageKey) {
    return false;
  }

  try {

    const validNotifications =
      sanitizeNotifications(notifications);

    if (validNotifications.length === 0) {

      window.localStorage.removeItem(storageKey);

      return true;

    }

    const payload = {

      version: 1,

      ownerId: String(ownerId),

      updatedAt: new Date().toISOString(),

      notifications: validNotifications,

    };

    window.localStorage.setItem(
      storageKey,
      JSON.stringify(payload)
    );

    return true;

  } catch {

    return false;

  }

}


// ==========================================
// CLEAR STORED NOTIFICATIONS
// ==========================================

export function clearStoredNotifications(ownerId) {

  const storageKey = getStorageKey(ownerId);

  if (!storageKey) {
    return false;
  }

  try {

    window.localStorage.removeItem(storageKey);

    return true;

  } catch {

    return false;

  }

}