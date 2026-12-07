import { apiClient } from '../../services/api/apiClient';


// ==========================================
// API ENDPOINTS
// ==========================================

const LEDGER_API = '/ledger';


// ==========================================
// GET WALLET TRANSACTIONS
// ==========================================

export async function getWalletTransactions({

  page = 0,

  size = 20,

  signal,

} = {}) {

  const response = await apiClient.get(

    `${LEDGER_API}/transactions`,

    {

      params: {

        page,

        size,

      },

      signal,

    }

  );

  return response.data;
}


// ==========================================
// RECONCILE WALLET
// ==========================================

export async function reconcileWallet(signal) {

  const response = await apiClient.get(

    `${LEDGER_API}/reconcile`,

    { signal }

  );

  return response.data;
}