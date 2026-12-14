import { apiClient } from '../../services/api/apiClient';

const BASE_URL = '/admin';

async function get(path, { params, signal } = {}) {
  const response = await apiClient.get(
    `${BASE_URL}${path}`,
    { params, signal }
  );

  return response.data;
}

// ==============================
// DASHBOARD
// ==============================

export function getAdminDashboard({ signal } = {}) {
  return get('/dashboard', { signal });
}

// ==============================
// USER MANAGEMENT
// ==============================

export function getAdminUsers({
  signal,
  ...params
} = {}) {
  return get('/users', { params, signal });
}

export function getAdminUser(userId, { signal } = {}) {
  return get(`/users/${userId}`, { signal });
}

export async function updateAdminUserStatus(
  userId,
  request
) {
  const response = await apiClient.patch(
    `${BASE_URL}/users/${userId}/status`,
    request
  );

  return response.data;
}

// ==============================
// STOCK MANAGEMENT
// ==============================

export function getAdminStocks({
  signal,
  ...params
} = {}) {
  return get('/stocks', { params, signal });
}

export function getAdminStock(stockId, { signal } = {}) {
  return get(`/stocks/${stockId}`, { signal });
}

export async function registerAdminStock(request) {
  const response = await apiClient.post(
    `${BASE_URL}/stocks/register`,
    request
  );

  return response.data;
}

export async function updateAdminStockStatus(
  stockId,
  request
) {
  const response = await apiClient.patch(
    `${BASE_URL}/stocks/${stockId}/status`,
    request
  );

  return response.data;
}

// ==============================
// PAPER ORDERS
// ==============================

export function getAdminOrders({
  signal,
  ...params
} = {}) {
  return get('/orders', { params, signal });
}

export function getAdminOrder(orderId, { signal } = {}) {
  return get(`/orders/${orderId}`, { signal });
}

export async function cancelAdminPaperOrder(
  orderId,
  request
) {
  const response = await apiClient.post(
    `${BASE_URL}/orders/${orderId}/cancel`,
    request
  );

  return response.data;
}

// ==============================
// PAPER TRADES
// ==============================

export function getAdminTrades({
  signal,
  ...params
} = {}) {
  return get('/trades', { params, signal });
}

export function getAdminTrade(tradeId, { signal } = {}) {
  return get(`/trades/${tradeId}`, { signal });
}

// ==============================
// FINANCIAL MONITORING
// ==============================

export function getAdminFinancialOverview({
  signal,
} = {}) {
  return get('/finance/overview', { signal });
}

export function getAdminWallets({
  signal,
  ...params
} = {}) {
  return get('/wallets', { params, signal });
}

export function getAdminWallet(walletId, { signal } = {}) {
  return get(`/wallets/${walletId}`, { signal });
}

export function getAdminWalletLedger(
  walletId,
  { signal, ...params } = {}
) {
  return get(`/wallets/${walletId}/ledger`, {
    params,
    signal,
  });
}

export function reconcileAdminWallet(
  walletId,
  { signal } = {}
) {
  return get(`/wallets/${walletId}/reconcile`, {
    signal,
  });
}

// ==============================
// PLATFORM ANALYTICS
// ==============================

export function getAdminAnalytics({
  days = 30,
  signal,
} = {}) {
  return get('/analytics/activity', {
    params: { days },
    signal,
  });
}

// ==============================
// MARKET PROVIDER
// ==============================

export function getAdminMarketStatus({
  signal,
} = {}) {
  return get('/market/status', { signal });
}

// ==============================
// SYSTEM HEALTH
// ==============================

export function getAdminSystemHealth({
  signal,
} = {}) {
  return get('/system/health', { signal });
}

// ==============================
// AUDIT LOGS
// ==============================

export function getAdminAuditLogs({
  signal,
  ...params
} = {}) {
  return get('/audit-logs', { params, signal });
}