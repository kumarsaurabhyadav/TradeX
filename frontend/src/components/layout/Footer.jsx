import { useQuery } from '@tanstack/react-query';

import { apiClient } from '../../services/api/apiClient';

import { ENDPOINTS } from '../../constants/endpoints';

import { cn } from '../../utils/cn';

export default function Footer() {
  const healthQuery = useQuery({
    queryKey: ['system', 'health'],

    queryFn: async ({ signal }) => {
      const response = await apiClient.get(
        ENDPOINTS.SYSTEM.HEALTH,
        { signal }
      );

      return response.data;
    },

    refetchInterval: 15000,
  });

  const isOnline =
    !healthQuery.isError &&
    healthQuery.data?.status === 'UP';

  const status = healthQuery.isPending
    ? 'Connecting'
    : isOnline
      ? 'Backend Online'
      : 'Backend Unavailable';

  return (
    <footer className="flex flex-wrap items-center justify-between gap-3 border-t border-border bg-sidebar px-5 py-3 text-xs">

      <div className="flex items-center gap-2">

        <span
          className={cn(
            'h-2 w-2 rounded-full',

            healthQuery.isPending
              ? 'bg-warning'
              : isOnline
                ? 'bg-profit'
                : 'bg-loss'
          )}
        />

        <span className="text-text-secondary">
          {status}
        </span>

      </div>

      <span className="text-text-muted">
        TradeX {healthQuery.data?.version || ''}
      </span>

    </footer>
  );
}