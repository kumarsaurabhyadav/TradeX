import { describe, expect, it } from 'vitest';

import {
  validateOrderForm,
} from '../features/papertrading/paperTradingUtils';


describe('paper order form validation', () => {

  it('accepts a valid market order', () => {

    expect(
      validateOrderForm({
        symbol: 'INFY',
        side: 'BUY',
        orderType: 'MARKET',
        quantity: '10',
        limitPrice: '',
      })
    ).toBeNull();

  });


  it('requires a positive limit price for limit orders', () => {

    expect(
      validateOrderForm({
        symbol: 'INFY',
        side: 'BUY',
        orderType: 'LIMIT',
        quantity: '10',
        limitPrice: '0',
      })
    ).toBe(
      'Enter a positive limit price with up to two decimal places.'
    );

  });


  it('rejects quantities outside the supported range', () => {

    expect(
      validateOrderForm({
        symbol: 'INFY',
        side: 'SELL',
        orderType: 'MARKET',
        quantity: '100001',
        limitPrice: '',
      })
    ).toBe(
      'Quantity must be between 1 and 100,000.'
    );

  });

});
