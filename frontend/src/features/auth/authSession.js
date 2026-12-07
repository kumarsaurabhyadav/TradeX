export function decodeJwtPayload(token) {
  try {
    const parts = token.split('.');

    if (parts.length !== 3) {
      return null;
    }

    const base64 = parts[1]
      .replace(/-/g, '+')
      .replace(/_/g, '/');

    const padded = base64.padEnd(
      Math.ceil(base64.length / 4) * 4,
      '='
    );

    const bytes = Uint8Array.from(
      atob(padded),
      (character) => character.charCodeAt(0)
    );

    return JSON.parse(
      new TextDecoder().decode(bytes)
    );
  } catch {
    return null;
  }
}

export function getTokenExpiration(token) {
  if (!token) {
    return null;
  }

  const payload = decodeJwtPayload(token);

  if (
    typeof payload?.exp !== 'number' ||
    !Number.isFinite(payload.exp)
  ) {
    return null;
  }

  return payload.exp * 1000;
}

export function isTokenExpired(token) {
  const expiration = getTokenExpiration(token);

  if (!expiration) {
    return true;
  }

  return Date.now() >= expiration;
}

export function getRemainingSessionTime(token) {
  const expiration = getTokenExpiration(token);

  if (!expiration) {
    return 0;
  }

  return Math.max(
    0,
    expiration - Date.now()
  );
}