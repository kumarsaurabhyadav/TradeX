import { apiClient } from '../../services/api/apiClient';

const PAPER_ORDERS = '/paper-orders';

const PAPER_TRADES = '/paper-trades';


// Place paper order

export async function placePaperOrder(payload) {
  const response = await apiClient.post(
    PAPER_ORDERS,
    payload
  );

  return response.data;
}


// Get order history

export async function getPaperOrders({
  page = 0,
  size = 20,
  status,
  signal,
} = {}) {

  const response = await apiClient.get(
    PAPER_ORDERS,
    {
      params: {
        page,
        size,
        ...(status ? { status } : {}),
      },
      signal,
    }
  );

  return response.data;
}


// Get individual order

export async function getPaperOrder(orderId, signal) {

  const response = await apiClient.get(
    `${PAPER_ORDERS}/${orderId}`,
    { signal }
  );

  return response.data;
}


// Cancel open limit order

export async function cancelPaperOrder(orderId) {

  const response = await apiClient.post(
    `${PAPER_ORDERS}/${orderId}/cancel`
  );

  return response.data;
}


// Get open order count

export async function getOpenOrderCount(signal) {

  const response = await apiClient.get(
    `${PAPER_ORDERS}/open/count`,
    { signal }
  );

  return response.data;
}


// Get trade history

export async function getPaperTrades({
  page = 0,
  size = 20,
  side,
  signal,
} = {}) {

  const response = await apiClient.get(
    PAPER_TRADES,
    {
      params: {
        page,
        size,
        ...(side ? { side } : {}),
      },
      signal,
    }
  );

  return response.data;
}


// Get individual trade

export async function getPaperTrade(tradeId, signal) {

  const response = await apiClient.get(
    `${PAPER_TRADES}/${tradeId}`,
    { signal }
  );

  return response.data;
}


// Get trade associated with order

export async function getTradeByOrder(orderId, signal) {

  const response = await apiClient.get(
    `${PAPER_TRADES}/order/${orderId}`,
    { signal }
  );

  return response.data;
}


// Get trade summary

export async function getPaperTradeSummary(signal) {

  const response = await apiClient.get(
    `${PAPER_TRADES}/summary`,
    { signal }
  );

  return response.data;
}


// Get authenticated user's wallet

export async function getMyWallet(signal) {

  const response = await apiClient.get(
    '/wallet',
    { signal }
  );

  return response.data;
}