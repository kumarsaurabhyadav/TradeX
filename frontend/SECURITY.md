# Frontend Security Notes

## JWT storage

The current authentication architecture persists the access token in
`localStorage` through `authStorage.js`. This preserves the existing behavior
and supports the current SPA architecture.

The token is still readable by any script executing in the frontend origin.
This is an accepted risk for the current phase, but it should be addressed in
the dedicated security-hardening phase by moving to a safer browser session
model, such as HttpOnly secure cookies with appropriate CSRF protections.

Until that migration:

- Reject malformed and expired tokens.
- Clear authentication state and private React Query cache on logout.
- Disconnect private WebSocket connections on logout.
- Keep notification state owner-scoped.
- Never log access tokens or passwords.

## CORS

The current frontend uses same-origin `/api/v1` and `/ws` URLs with the Vite
development proxy. The backend therefore does not currently require HTTP CORS
for the documented development setup.

If production frontend and API origins differ, add an explicit allowlist for
the exact frontend origin. Do not enable wildcard origins or allow credentials
with a wildcard.

## WebSocket origins

`tradex.websocket.allowed-origins` is an exact-origin allowlist. Production
deployment must replace the localhost origins with the exact frontend origin.
