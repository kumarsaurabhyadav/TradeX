# Content Security Policy

The frontend is a separate Vite application. CSP must be delivered with the
frontend document by the static hosting/CDN layer, not by the Spring Boot API.

`public/_headers` contains a report-only policy for Netlify-compatible hosting.
It is intentionally report-only so deployment can validate violations before
enforcement. The file is copied to `dist/` by Vite.

## Policy assumptions

- `script-src 'self'` supports the production Vite module bundles.
- `style-src 'self' 'unsafe-inline'` is required by React inline style props
  and Lightweight Charts. It is not an `unsafe-eval` exception.
- `connect-src 'self'` supports same-origin REST and WebSocket endpoints.
- `ws://localhost:8080` and `wss://localhost:8080` support local development
  when the frontend and API are not served from the same origin.
- `img-src`, `font-src`, and `worker-src` allow the current local assets,
  data URLs, blobs, and chart workers.

## Before enforcement

1. Deploy the report-only header and review browser CSP violation reports.
2. Replace the local WebSocket origins with the exact production API origin.
3. If REST/WebSocket use a different production origin, add only that exact
   origin to `connect-src`.
4. Remove `Report-Only` and enforce the policy after the violation review.

The hosting provider and production API origin are not yet selected, so
wildcard origins and a production report endpoint are intentionally omitted.
