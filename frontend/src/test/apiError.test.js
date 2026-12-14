import { describe, expect, it } from 'vitest';

import {
  getApiErrorMessage,
  getApiErrorOutcome,
} from '../services/api/apiError';


describe('API failure handling', () => {

  it('uses the server error message', () => {

    expect(
      getApiErrorMessage({
        isAxiosError: true,
        response: {
          status: 409,
          data: {
            message: 'Market quote unavailable',
          },
        },
      })
    ).toBe('Market quote unavailable');

  });


  it('uses a connection message when no response exists', () => {

    expect(
      getApiErrorMessage({
        isAxiosError: true,
        code: 'ERR_NETWORK',
      })
    ).toBe(
      'Unable to connect to TradeX server.'
    );

  });


  it('distinguishes confirmed quote failures', () => {

    expect(
      getApiErrorOutcome({
        response: {
          data: {
            details: {
              outcome: 'CONFIRMED',
            },
          },
        },
      })
    ).toBe('CONFIRMED');

  });

});
