import { useQuery } from "@tanstack/react-query";

import { useAppSelector } from "../../hooks/useAppSelector";
import { ROLES } from "../../constants/roles";

import {
  getAdminDashboard,
  getAdminUsers,
  getAdminStocks,
  getAdminOrders,
  getAdminTrades,
  getAdminWallets,
  getAdminFinancialOverview,
  getAdminAnalytics,
  getAdminMarketStatus,
  getAdminSystemHealth,
  getAdminAuditLogs,
  getAdminWallet,
  getAdminWalletLedger,
  reconcileAdminWallet,
} from "./adminApi";

export const ADMIN_QUERY_KEYS = {
  root: (userId) => ["admin", userId],

  dashboard: (userId) => ["admin", userId, "dashboard"],

  users: (userId, filters) => ["admin", userId, "users", filters],

  stocks: (userId, filters) => ["admin", userId, "stocks", filters],

  orders: (userId, filters) => ["admin", userId, "orders", filters],

  trades: (userId, filters) => ["admin", userId, "trades", filters],

  wallets: (userId, filters) => ["admin", userId, "wallets", filters],

  finance: (userId) => ["admin", userId, "finance"],

  analytics: (userId, days) => ["admin", userId, "analytics", days],

  market: (userId) => ["admin", userId, "market"],

  system: (userId) => ["admin", userId, "system"],

  auditLogs: (userId, filters) => ["admin", userId, "audit-logs", filters],
};

function useAdminSession() {
  const { user, isAuthenticated } = useAppSelector((state) => state.auth);

  const userId = user?.userId ?? user?.id ?? user?.email ?? null;

  return {
    userId,

    enabled: Boolean(isAuthenticated && userId && user?.role === ROLES.ADMIN),
  };
}

function retryAdminRequest(failureCount, error) {
  const status = error?.response?.status;

  if (status >= 400 && status < 500) {
    return false;
  }

  return failureCount < 1;
}

function useAdminQuery({
  key,
  queryFn,
  staleTime = 15000,
  refetchInterval = false,
}) {
  const { userId, enabled } = useAdminSession();

  return useQuery({
    queryKey: key(userId),

    queryFn,

    enabled,

    staleTime,

    refetchInterval,

    refetchIntervalInBackground: false,

    refetchOnWindowFocus: true,

    refetchOnReconnect: true,

    retry: retryAdminRequest,
  });
}

// ==============================
// DASHBOARD
// ==============================

export function useAdminDashboard() {
  return useAdminQuery({
    key: ADMIN_QUERY_KEYS.dashboard,

    queryFn: ({ signal }) => getAdminDashboard({ signal }),

    refetchInterval: 30000,
  });
}

// ==============================
// USERS
// ==============================

export function useAdminUsers(filters = {}) {
  return useAdminQuery({
    key: (userId) => ADMIN_QUERY_KEYS.users(userId, filters),

    queryFn: ({ signal }) => getAdminUsers({ ...filters, signal }),
  });
}

// ==============================
// STOCKS
// ==============================

export function useAdminStocks(filters = {}) {
  return useAdminQuery({
    key: (userId) => ADMIN_QUERY_KEYS.stocks(userId, filters),

    queryFn: ({ signal }) => getAdminStocks({ ...filters, signal }),
  });
}

// ==============================
// ORDERS
// ==============================

export function useAdminOrders(filters = {}) {
  return useAdminQuery({
    key: (userId) => ADMIN_QUERY_KEYS.orders(userId, filters),

    queryFn: ({ signal }) => getAdminOrders({ ...filters, signal }),

    refetchInterval: 30000,
  });
}

// ==============================
// TRADES
// ==============================

export function useAdminTrades(filters = {}) {
  return useAdminQuery({
    key: (userId) => ADMIN_QUERY_KEYS.trades(userId, filters),

    queryFn: ({ signal }) => getAdminTrades({ ...filters, signal }),

    refetchInterval: 30000,
  });
}

// ==============================
// WALLETS
// ==============================

export function useAdminWallets(filters = {}) {
  return useAdminQuery({
    key: (userId) => ADMIN_QUERY_KEYS.wallets(userId, filters),

    queryFn: ({ signal }) => getAdminWallets({ ...filters, signal }),
  });
}

export function useAdminFinance() {
  return useAdminQuery({
    key: ADMIN_QUERY_KEYS.finance,

    queryFn: ({ signal }) => getAdminFinancialOverview({ signal }),

    refetchInterval: 30000,
  });
}

// ==============================
// ANALYTICS
// ==============================

export function useAdminAnalytics(days = 30) {
  return useAdminQuery({
    key: (userId) => ADMIN_QUERY_KEYS.analytics(userId, days),

    queryFn: ({ signal }) => getAdminAnalytics({ days, signal }),

    staleTime: 60000,

    refetchInterval: 60000,
  });
}

// ==============================
// MARKET PROVIDER
// ==============================

export function useAdminMarketStatus() {
  return useAdminQuery({
    key: ADMIN_QUERY_KEYS.market,

    queryFn: ({ signal }) => getAdminMarketStatus({ signal }),

    staleTime: 10000,

    refetchInterval: 15000,
  });
}

// ==============================
// SYSTEM HEALTH
// ==============================

export function useAdminSystemHealth() {
  return useAdminQuery({
    key: ADMIN_QUERY_KEYS.system,

    queryFn: ({ signal }) => getAdminSystemHealth({ signal }),

    staleTime: 15000,

    refetchInterval: 30000,
  });
}

// ==============================
// AUDIT LOGS
// ==============================

export function useAdminAuditLogs(filters = {}) {
  return useAdminQuery({
    key: (userId) => ADMIN_QUERY_KEYS.auditLogs(userId, filters),

    queryFn: ({ signal }) => getAdminAuditLogs({ ...filters, signal }),
  });
}

// ==============================
// INDIVIDUAL WALLET
// ==============================

export function useAdminWallet(walletId) {
  return useAdminQuery({
    key: (userId) => [
      ...ADMIN_QUERY_KEYS.root(userId),
      'wallet-detail',
      walletId,
    ],

    queryFn: ({ signal }) =>
      getAdminWallet(walletId, { signal }),
  });
}

// ==============================
// WALLET LEDGER
// ==============================

export function useAdminWalletLedger(
  walletId,
  filters = {}
) {
  return useAdminQuery({
    key: (userId) => [
      ...ADMIN_QUERY_KEYS.root(userId),
      'wallet-ledger',
      walletId,
      filters,
    ],

    queryFn: ({ signal }) =>
      getAdminWalletLedger(walletId, {
        ...filters,
        signal,
      }),
  });
}

// ==============================
// WALLET RECONCILIATION
// ==============================

export function useAdminWalletReconciliation(
  walletId
) {
  return useAdminQuery({
    key: (userId) => [
      ...ADMIN_QUERY_KEYS.root(userId),
      'wallet-reconciliation',
      walletId,
    ],

    queryFn: ({ signal }) =>
      reconcileAdminWallet(walletId, {
        signal,
      }),

    staleTime: 0,
  });
}
