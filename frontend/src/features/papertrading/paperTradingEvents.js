// ==========================================
// PAPER TRADING EVENT TYPES
// ==========================================

export const PAPER_TRADING_EVENT_TYPES = Object.freeze({

  ORDER_PLACED: 'ORDER_PLACED',

  ORDER_EXECUTED: 'ORDER_EXECUTED',

  ORDER_CANCELLED: 'ORDER_CANCELLED',

  ORDER_REJECTED: 'ORDER_REJECTED',

});


export const PAPER_TRADING_SOURCE = 'PAPER_TRADING';


export const PAPER_TRADING_DESTINATION =
  '/user/queue/orders';


// ==========================================
// EVENT CONFIGURATION
// ==========================================

const EVENT_CONFIG = {

  ORDER_PLACED: {

    title: 'Order Placed',

    severity: 'success',

  },

  ORDER_EXECUTED: {

    title: 'Order Executed',

    severity: 'success',

  },

  ORDER_CANCELLED: {

    title: 'Order Cancelled',

    severity: 'info',

  },

  ORDER_REJECTED: {

    title: 'Order Rejected',

    severity: 'error',

  },

};


// ==========================================
// VALIDATE PAPER TRADING EVENT
// ==========================================

export function isPaperTradingEvent(event) {

  if (!event || typeof event !== 'object') {

    return false;
  }


  if (event.source !== PAPER_TRADING_SOURCE) {

    return false;
  }


  if (
    typeof event.eventId !== 'string' ||
    !event.eventId.trim()
  ) {

    return false;
  }


  if (
    !Object.values(
      PAPER_TRADING_EVENT_TYPES
    ).includes(event.eventType)
  ) {

    return false;
  }


  if (
    !Number.isSafeInteger(event.orderId) ||
    event.orderId <= 0
  ) {

    return false;
  }


  if (
    !Number.isSafeInteger(event.stockId) ||
    event.stockId <= 0
  ) {

    return false;
  }


  if (
    typeof event.symbol !== 'string' ||
    !event.symbol.trim()
  ) {

    return false;
  }


  if (
    typeof event.message !== 'string' ||
    !event.message.trim()
  ) {

    return false;
  }


  if (
    typeof event.occurredAt !== 'string' ||
    !Number.isFinite(Date.parse(event.occurredAt))
  ) {

    return false;
  }


  if (
    typeof event.refreshRequired !== 'boolean'
  ) {

    return false;
  }


  return true;
}


// ==========================================
// GET EVENT CONFIGURATION
// ==========================================

export function getPaperTradingEventConfig(eventType) {

  return EVENT_CONFIG[eventType] ?? {

    title: 'Trading Update',

    severity: 'info',

  };
}


// ==========================================
// CONVERT EVENT INTO NOTIFICATION
// ==========================================

export function createTradingNotification(event) {

  const config =
    getPaperTradingEventConfig(event.eventType);


  return {

    id: event.eventId,

    source: event.source,

    type: event.eventType,

    title: config.title,

    severity: config.severity,

    message: event.message,

    orderId: event.orderId,

    stockId: event.stockId,

    symbol: event.symbol,

    occurredAt: event.occurredAt,

    receivedAt: new Date().toISOString(),

    read: false,

  };
}