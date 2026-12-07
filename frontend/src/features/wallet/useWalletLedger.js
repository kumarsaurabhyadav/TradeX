import { useQuery } from '@tanstack/react-query';

import { useAppSelector } from '../../hooks/useAppSelector';

import {

  getWalletTransactions,

  reconcileWallet,

} from './walletApi';

import {

  PAPER_QUERY_KEYS,

} from '../papertrading/usePaperTrading';


// ==========================================
// CURRENT USER
// ==========================================

function useCurrentUserId() {

  return useAppSelector(

    state =>

      state.auth.user?.userId ??

      state.auth.user?.id ??

      state.auth.user?.email

  );
}


// ==========================================
// WALLET QUERY KEYS
// ==========================================

export const WALLET_LEDGER_KEYS = {

  transactions: (userId, filters) => [

    ...PAPER_QUERY_KEYS.root(userId),

    'ledger',

    'transactions',

    filters,

  ],

  reconciliation: userId => [

    ...PAPER_QUERY_KEYS.root(userId),

    'ledger',

    'reconciliation',

  ],

};


// ==========================================
// WALLET TRANSACTIONS
// ==========================================

export function useWalletTransactions({

  page = 0,

  size = 20,

} = {}) {

  const userId = useCurrentUserId();


  return useQuery({

    queryKey: WALLET_LEDGER_KEYS.transactions(

      userId,

      { page, size }

    ),

    queryFn: ({ signal }) =>

      getWalletTransactions({

        page,

        size,

        signal,

      }),

    enabled: Boolean(userId),

    staleTime: 5000,

    refetchInterval: 15000,

    refetchOnWindowFocus: true,

    retry: false,

  });
}


// ==========================================
// WALLET RECONCILIATION
// ==========================================

export function useWalletReconciliation() {

  const userId = useCurrentUserId();


  return useQuery({

    queryKey:

      WALLET_LEDGER_KEYS.reconciliation(userId),

    queryFn: ({ signal }) =>

      reconcileWallet(signal),

    enabled: Boolean(userId),

    staleTime: 10000,

    refetchInterval: 30000,

    refetchOnWindowFocus: true,

    retry: false,

  });
}