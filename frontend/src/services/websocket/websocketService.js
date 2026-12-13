import { Client } from '@stomp/stompjs';

import { env } from '../../config/env';

import {
  MARKET_CHANNELS,
  PRIVATE_CHANNELS,
} from '../../constants/realtimeEvents';


export class WebSocketService {

  constructor() {

    this.client = null;

    this.token = null;

    this.status = 'disconnected';

    this.subscriptions = new Map();

    this.activeSubscriptions = new Map();

    this.statusListeners = new Set();
  }


  // ==============================
  // CONNECTION STATUS
  // ==============================

  getStatus = () => {

    return this.status;
  };


  subscribeStatus = (listener) => {

    this.statusListeners.add(listener);

    return () => {

      this.statusListeners.delete(listener);
    };
  };


  setStatus(status) {

    if (this.status === status) {
      return;
    }

    this.status = status;

    this.statusListeners.forEach((listener) => {

      listener();
    });
  }


  // ==============================
  // CONNECT
  // ==============================

  connect(token, onConnected) {

    const normalizedToken = token || null;

    if (
      this.client?.active &&
      this.token === normalizedToken
    ) {

      if (this.client.connected) {
        onConnected?.();
      }

      return;
    }

    const previousClient = this.client;

    this.client = null;

    this.activeSubscriptions.clear();

    if (this.token !== normalizedToken) {

      this.subscriptions.clear();
    }

    if (previousClient) {

      void previousClient.deactivate().catch(() => {

        console.warn(
          '[TradeX] Previous connection cleanup failed'
        );
      });
    }

    this.token = normalizedToken;

    this.setStatus('connecting');


    const client = new Client({

      brokerURL: env.WS_URL,

      connectHeaders: normalizedToken
        ? {
            Authorization: `Bearer ${normalizedToken}`,
          }
        : {},

      reconnectDelay: 5000,

      connectionTimeout: 10000,

      heartbeatIncoming: 10000,

      heartbeatOutgoing: 10000,


      onConnect: () => {

        if (this.client !== client) {
          return;
        }

        this.activeSubscriptions.clear();

        this.restoreSubscriptions();

        this.setStatus('connected');

        console.info(
          '[TradeX] WebSocket connected'
        );

        onConnected?.();
      },


      onStompError: (frame) => {

        if (this.client !== client) {
          return;
        }

        this.setStatus('error');

        console.error(

          '[TradeX] STOMP error:',

          frame.headers.message
        );
      },


      onWebSocketError: () => {

        if (this.client !== client) {
          return;
        }

        this.setStatus('error');

        console.error(
          '[TradeX] WebSocket connection error'
        );
      },


      onWebSocketClose: () => {

        if (this.client !== client) {
          return;
        }

        this.activeSubscriptions.clear();

        this.setStatus(

          client.active

            ? 'reconnecting'

            : 'disconnected'
        );

        console.info(
          '[TradeX] WebSocket disconnected'
        );
      },

    });


    this.client = client;

    client.activate();
  }


  // ==============================
  // REGISTER SUBSCRIPTION
  // ==============================

  subscribe(destination, callback) {

    if (
      typeof destination !== 'string' ||
      !destination.startsWith('/')
    ) {

      throw new Error(
        'Invalid subscription destination'
      );
    }

    if (typeof callback !== 'function') {

      throw new Error(
        'Subscription callback is required'
      );
    }


    if (!this.subscriptions.has(destination)) {

      this.subscriptions.set(
        destination,
        new Set()
      );
    }


    const listeners =
      this.subscriptions.get(destination);

    const listener = (event) => callback(event);

    listeners.add(listener);

    this.activateSubscription(destination);


    return () => {

      const currentListeners =
        this.subscriptions.get(destination);

      if (currentListeners !== listeners) {
        return;
      }

      currentListeners.delete(listener);

      if (currentListeners.size === 0) {

        this.unsubscribe(destination);
      }
    };
  }


  // ==============================
  // ACTIVATE SUBSCRIPTION
  // ==============================

  activateSubscription(destination) {

    const client = this.client;

    if (!client?.connected) {
      return;
    }

    if (this.activeSubscriptions.has(destination)) {
      return;
    }


    const subscription = client.subscribe(

      destination,

      (message) => {

        if (this.client !== client) {
          return;
        }

        let event;

        try {

          event = JSON.parse(message.body);

        } catch {

          console.error(
            '[TradeX] Invalid realtime message'
          );

          return;
        }


        const listeners =
          this.subscriptions.get(destination);

        listeners?.forEach((listener) => {

          try {

            listener(event);

          } catch (error) {

            console.error(

              '[TradeX] Subscription callback failed',

              error
            );
          }
        });
      }
    );


    this.activeSubscriptions.set(

      destination,

      subscription
    );
  }


  // ==============================
  // RESTORE AFTER RECONNECT
  // ==============================

  restoreSubscriptions() {

    this.subscriptions.forEach(

      (_, destination) => {

        this.activateSubscription(destination);
      }
    );
  }


  // ==============================
  // SIMULATED MARKET
  // ==============================

  subscribeMarket(symbol, channel, callback) {

    const normalizedSymbol =
      symbol.trim().toUpperCase();

    if (!/^[A-Z0-9._&-]{1,20}$/.test(normalizedSymbol)) {

      throw new Error('Invalid stock symbol');
    }

    if (!Object.values(MARKET_CHANNELS).includes(channel)) {

      throw new Error('Invalid market channel');
    }

    return this.subscribe(

      `/topic/market/${normalizedSymbol}/${channel}`,

      callback
    );
  }


  // ==============================
  // REAL MARKET DATA
  // ==============================

  subscribeMarketData(exchange, symbolToken, callback) {

    const normalizedExchange =
      exchange.trim().toUpperCase();

    const token = String(symbolToken).trim();


    if (normalizedExchange !== 'NSE') {

      throw new Error(
        'Unsupported market exchange'
      );
    }

    if (!/^[0-9]{1,25}$/.test(token)) {

      throw new Error(
        'Invalid instrument token'
      );
    }


    return this.subscribe(

      `/topic/marketdata/${normalizedExchange}/${token}`,

      callback
    );
  }


  // ==============================
  // PRIVATE USER EVENTS
  // ==============================

  subscribePrivate(channel, callback) {

    if (!Object.values(PRIVATE_CHANNELS).includes(channel)) {

      throw new Error('Invalid private channel');
    }

    return this.subscribe(

      `/user/queue/${channel}`,

      callback
    );
  }


  // ==============================
  // UNSUBSCRIBE
  // ==============================

  unsubscribe(destination) {

    const subscription =
      this.activeSubscriptions.get(destination);

    try {

      subscription?.unsubscribe();

    } finally {

      this.activeSubscriptions.delete(destination);

      this.subscriptions.delete(destination);
    }
  }


  // ==============================
  // CONNECTION STATE
  // ==============================

  isConnected() {

    return this.client?.connected ?? false;
  }


  // ==============================
  // DISCONNECT
  // ==============================

  async disconnect() {

    const client = this.client;

    this.client = null;

    this.token = null;

    this.subscriptions.clear();

    this.activeSubscriptions.clear();

    this.setStatus('disconnected');

    await client?.deactivate();
  }
}


export const websocketService =
  new WebSocketService();