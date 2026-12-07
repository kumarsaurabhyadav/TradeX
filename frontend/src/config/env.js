const websocketUrl = new URL(
  import.meta.env.VITE_WS_URL || '/ws',
  window.location.href
);

if (websocketUrl.protocol === 'http:') {
  websocketUrl.protocol = 'ws:';
}

if (websocketUrl.protocol === 'https:') {
  websocketUrl.protocol = 'wss:';
}

export const env = Object.freeze({
  APP_NAME: import.meta.env.VITE_APP_NAME || 'TradeX',

  API_BASE_URL:
    import.meta.env.VITE_API_BASE_URL || '/api/v1',

  WS_URL: websocketUrl.toString(),

  IS_DEV: import.meta.env.DEV,

  IS_PROD: import.meta.env.PROD,
});