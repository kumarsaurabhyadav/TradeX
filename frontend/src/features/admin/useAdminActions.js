import {
  useMutation,
  useQueryClient,
} from '@tanstack/react-query';

import { toast } from 'sonner';

import { useAppSelector } from '../../hooks/useAppSelector';

import { ROLES } from '../../constants/roles';

import { updateAdminUserStatus } from './adminApi';

import { ADMIN_QUERY_KEYS } from './useAdminData';

export function useAdminUserStatusMutation() {
  const queryClient = useQueryClient();

  const { user, isAuthenticated } = useAppSelector(
    (state) => state.auth
  );

  const userId =
    user?.userId ??
    user?.id ??
    user?.email;

  return useMutation({
    mutationFn: ({
      targetUserId,
      status,
      reason,
    }) => {
      if (
        !isAuthenticated ||
        user?.role !== ROLES.ADMIN
      ) {
        throw new Error(
          'Administrator access required'
        );
      }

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