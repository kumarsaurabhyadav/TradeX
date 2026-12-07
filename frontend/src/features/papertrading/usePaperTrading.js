import {
  useQuery,
  useMutation,
  useQueryClient,
} from '@tanstack/react-query';

import { useAppSelector } from '../../hooks/useAppSelector';

import {
  placePaperOrder,
  cancelPaperOrder,
  getPaperOrders,
  getPaperOrder,
  getOpenOrderCount,
  getPaperTrades,
  getPaperTradeSummary,
  getMyWallet,
} from './paperTradingApi';


function useCurrentUserId() {
  return useAppSelector(
    (state) =>
      state.auth.user?.userId ??
      state.auth.user?.id ??
      state.auth.user?.email
  );
}


export const PAPER_QUERY_KEYS = {
  root: (userId) =>
    ['paper-trading', userId],

  wallet: (userId) =>
    ['paper-trading', userId, 'wallet'],

  orders: (userId, filters) =>
    ['paper-trading', userId, 'orders', filters],

  order: (userId, orderId) =>
    ['paper-trading', userId, 'order', orderId],

  openCount: (userId) =>
    ['paper-trading', userId, 'open-count'],

  trades: (userId, filters) =>
    ['paper-trading', userId, 'trades', filters],

  summary: (userId) =>
    ['paper-trading', userId, 'summary'],
};


export function usePaperWallet() {
  const userId = useCurrentUserId();

  return useQuery({
    queryKey: PAPER_QUERY_KEYS.wallet(userId),

    queryFn: ({ signal }) =>
      getMyWallet(signal),

    enabled: Boolean(userId),

    staleTime: 5000,

    refetchInterval: 15000,
  });
}


export function usePaperOrders({
  page = 0,
  size = 20,
  status,
} = {}) {
  const userId = useCurrentUserId();

  const filters = {
    page,
    size,
    status,
  };

  return useQuery({
    queryKey: PAPER_QUERY_KEYS.orders(
      userId,
      filters
    ),

    queryFn: ({ signal }) =>
      getPaperOrders({
        ...filters,
        signal,
      }),

    enabled: Boolean(userId),

    staleTime: 5000,

    refetchInterval: 10000,
  });
}


export function usePaperOrder(orderId) {
  const userId = useCurrentUserId();

  return useQuery({
    queryKey: PAPER_QUERY_KEYS.order(
      userId,
      orderId
    ),

    queryFn: ({ signal }) =>
      getPaperOrder(orderId, signal),

    enabled: Boolean(userId && orderId),

    staleTime: 3000,
  });
}


export function usePaperTrades({
  page = 0,
  size = 20,
  side,
} = {}) {
  const userId = useCurrentUserId();

  const filters = {
    page,
    size,
    side,
  };

  return useQuery({
    queryKey: PAPER_QUERY_KEYS.trades(
      userId,
      filters
    ),

    queryFn: ({ signal }) =>
      getPaperTrades({
        ...filters,
        signal,
      }),

    enabled: Boolean(userId),

    staleTime: 5000,

    refetchInterval: 15000,
  });
}


export function usePaperTradeSummary() {
  const userId = useCurrentUserId();

  return useQuery({
    queryKey: PAPER_QUERY_KEYS.summary(userId),

    queryFn: ({ signal }) =>
      getPaperTradeSummary(signal),

    enabled: Boolean(userId),

    staleTime: 5000,

    refetchInterval: 15000,
  });
}


export function useOpenPaperOrderCount() {
  const userId = useCurrentUserId();

  return useQuery({
    queryKey: PAPER_QUERY_KEYS.openCount(userId),

    queryFn: ({ signal }) =>
      getOpenOrderCount(signal),

    enabled: Boolean(userId),

    staleTime: 5000,

    refetchInterval: 10000,
  });
}


export function usePlacePaperOrder() {
  const queryClient = useQueryClient();
  const userId = useCurrentUserId();

  return useMutation({
    mutationFn: placePaperOrder,

    retry: false,

    onSettled: () => {
      return queryClient.invalidateQueries({
        queryKey: PAPER_QUERY_KEYS.root(userId),
      });
    },
  });
}


export function useCancelPaperOrder() {
  const queryClient = useQueryClient();
  const userId = useCurrentUserId();

  return useMutation({
    mutationFn: cancelPaperOrder,

    retry: false,

    onSettled: () => {
      return queryClient.invalidateQueries({
        queryKey: PAPER_QUERY_KEYS.root(userId),
      });
    },
  });
}
