import {
  useMutation,
  useQueryClient,
} from '@tanstack/react-query';

import { toast } from 'sonner';

import { useAppSelector } from '../../hooks/useAppSelector';

import { ROLES } from '../../constants/roles';

import {
  cancelAdminPaperOrder,
  registerAdminStock,
  updateAdminStockStatus,
  updateAdminUserStatus,
} from './adminApi';

import { ADMIN_QUERY_KEYS } from './useAdminData';


function useAdminIdentity() {

  const { user, isAuthenticated } = useAppSelector(
    (state) => state.auth
  );

  const userId =
    user?.userId ??
    user?.id ??
    user?.email;

  function requireAdmin() {

    if (
      !isAuthenticated ||
      user?.role !== ROLES.ADMIN
    ) {
      throw new Error(
        'Administrator access required'
      );
    }

  }

  return {
    userId,
    requireAdmin,
  };

}


export function useAdminUserStatusMutation() {

  const queryClient = useQueryClient();

  const {
    userId,
    requireAdmin,
  } = useAdminIdentity();

  return useMutation({
    mutationFn: ({
      targetUserId,
      status,
      reason,
    }) => {

      requireAdmin();

      return updateAdminUserStatus(
        targetUserId,
        { status, reason }
      );

    },

    onSuccess: async () => {

      await queryClient.invalidateQueries({
        queryKey: ADMIN_QUERY_KEYS.root(userId),
      });

      toast.success(
        'Account status updated successfully'
      );

    },

    onError: (error) => {

      toast.error(
        error?.response?.data?.message ??
        'Unable to update account status'
      );

    },
  });

}


export function useAdminStockRegistrationMutation() {

  const queryClient = useQueryClient();

  const {
    userId,
    requireAdmin,
  } = useAdminIdentity();

  return useMutation({
    mutationFn: ({ symbol, reason }) => {

      requireAdmin();

      return registerAdminStock({
        symbol,
        reason,
      });

    },

    onSuccess: async () => {

      await queryClient.invalidateQueries({
        queryKey: ADMIN_QUERY_KEYS.root(userId),
      });

      toast.success(
        'Market instrument registered'
      );

    },

    onError: (error) => {

      toast.error(
        error?.response?.data?.message ??
        'Unable to register market instrument'
      );

    },
  });

}


export function useAdminStockStatusMutation() {

  const queryClient = useQueryClient();

  const {
    userId,
    requireAdmin,
  } = useAdminIdentity();

  return useMutation({
    mutationFn: ({
      stockId,
      status,
      reason,
    }) => {

      requireAdmin();

      return updateAdminStockStatus(
        stockId,
        { status, reason }
      );

    },

    onSuccess: async () => {

      await queryClient.invalidateQueries({
        queryKey: ADMIN_QUERY_KEYS.root(userId),
      });

      toast.success(
        'Stock status updated'
      );

    },

    onError: (error) => {

      toast.error(
        error?.response?.data?.message ??
        'Unable to update stock status'
      );

    },
  });

}


export function useAdminOrderCancellationMutation() {

  const queryClient = useQueryClient();

  const {
    userId,
    requireAdmin,
  } = useAdminIdentity();

  return useMutation({
    mutationFn: ({
      orderId,
      reason,
    }) => {

      requireAdmin();

      return cancelAdminPaperOrder(
        orderId,
        { reason }
      );

    },

    onSuccess: async () => {

      await queryClient.invalidateQueries({
        queryKey: ADMIN_QUERY_KEYS.root(userId),
      });

      toast.success(
        'Paper order cancelled'
      );

    },

    onError: (error) => {

      toast.error(
        error?.response?.data?.message ??
        'Unable to cancel paper order'
      );

    },
  });

}
