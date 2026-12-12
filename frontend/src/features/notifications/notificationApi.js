import { apiClient } from '../../services/api/apiClient';

const BASE_URL = '/paper-notifications';


// ==========================================
// GET NOTIFICATION HISTORY
// ==========================================

export async function getPaperNotifications({
  page = 0,
  size = 100,
  signal,
} = {}) {

  const response = await apiClient.get(BASE_URL, {
    params: { page, size },
    signal,
  });

  return response.data;

}


// ==========================================
// GET UNREAD COUNT
// ==========================================

export async function getUnreadNotificationCount({
  signal,
} = {}) {

  const response = await apiClient.get(
    `${BASE_URL}/unread/count`,
    { signal }
  );

  return response.data;

}


// ==========================================
// MARK NOTIFICATION AS READ
// ==========================================

export async function markPaperNotificationAsRead(eventId) {

  await apiClient.patch(
    `${BASE_URL}/${encodeURIComponent(eventId)}/read`
  );

}


// ==========================================
// MARK ALL NOTIFICATIONS AS READ
// ==========================================

export async function markAllPaperNotificationsAsRead() {

  const response = await apiClient.patch(
    `${BASE_URL}/read-all`
  );

  return response.data;

}


// ==========================================
// DISMISS NOTIFICATION
// ==========================================

export async function dismissPaperNotification(eventId) {

  await apiClient.delete(
    `${BASE_URL}/${encodeURIComponent(eventId)}`
  );

}


// ==========================================
// DISMISS ALL NOTIFICATIONS
// ==========================================

export async function dismissAllPaperNotifications() {

  const response = await apiClient.delete(BASE_URL);

  return response.data;

}