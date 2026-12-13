import { describe, expect, it } from 'vitest';

import {
  calculateLivePortfolio,
} from '../features/papertrading/portfolioValuationUtils';


describe('live portfolio valuation', () => {

  it('uses a fresh market quote to calculate holding value', () => {

    const now = Date.parse(
      '2026-01-05T10:00:00.000Z'
    );

    const result = calculateLivePortfolio(
      {
        holdings: [{
          symbol: 'INFY',
          exchange: 'NSE',
          symbolToken: '123',
          totalQuantity: 10,
          investedValue: 1000,
          currentPrice: 90,
          staleQuote: true,
          quoteFetchedAt:
            new Date(now - 60_000).toISOString(),
        }],
        totalInvestedValue: 1000,
        totalRealizedPnl: 0,
      },
      [{
        instrument: {
          exchange: 'NSE',
          token: '123',
        },
        price: 125,
        source: 'REST',
        fetchedAt: new Date(now).toISOString(),
        isStale: false,
      }],
      {
        now,
        marketOpen: true,
      }
    );

    expect(result.holdings[0].currentValue).toBe(1250);
    expect(result.holdings[0].unrealizedPnl).toBe(250);
    expect(result.holdings[0].valuationSource).toBe('REST');

  });


  it('marks a stale market quote while retaining its last value', () => {

    const now = Date.parse(
      '2026-01-05T10:00:00.000Z'
    );

    const result = calculateLivePortfolio(
      {
        holdings: [{
          symbol: 'INFY',
          exchange: 'NSE',
          symbolToken: '123',
          totalQuantity: 10,
          investedValue: 1000,
          currentPrice: null,
          staleQuote: true,
          quoteFetchedAt: null,
        }],
        totalInvestedValue: 1000,
        totalRealizedPnl: 0,
      },
      [{
        instrument: {
          exchange: 'NSE',
          token: '123',
        },
        price: 125,
        source: 'REST',
        fetchedAt:
          new Date(now - 31_000).toISOString(),
        isStale: false,
      }],
      {
        now,
        marketOpen: true,
      }
    );

    expect(result.holdings[0].valuationAvailable).toBe(true);
    expect(result.holdings[0].currentValue).toBe(1250);
    expect(result.holdings[0].staleQuote).toBe(true);

  });

});
