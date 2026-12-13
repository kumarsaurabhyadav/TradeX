import { describe, expect, it } from 'vitest';

import {
  decodeJwtPayload,
  getTokenExpiration,
  isTokenExpired,
} from '../features/auth/authSession';


function createToken({
  exp,
  malformed = false,
}) {
  const payload = btoa(
    JSON.stringify({ exp })
  );

  return malformed
    ? 'not-a-jwt'
    : `header.${payload}.signature`;
}


describe('authentication session validation', () => {

  it('rejects malformed tokens', () => {

    const token = createToken({
      exp: 200,
      malformed: true,
    });

    expect(decodeJwtPayload(token)).toBeNull();
    expect(getTokenExpiration(token)).toBeNull();
    expect(isTokenExpired(token)).toBe(true);

  });


  it('rejects expired tokens', () => {

    const token = createToken({
      exp: 1,
    });

    expect(isTokenExpired(token)).toBe(true);

  });


  it('accepts a valid unexpired token', () => {

    const token = createToken({
      exp: Math.floor(Date.now() / 1000) + 60,
    });

    expect(isTokenExpired(token)).toBe(false);

  });

});
