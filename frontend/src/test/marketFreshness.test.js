import { describe, expect, it } from 'vitest';

import {
  isFreshRestQuote,
  isFreshTimestamp,
} from '../features/marketdata/marketFreshnessUtils';


describe('market quote freshness', () => {

  const now = Date.parse(
    '2026-01-05T10:00:00.000Z'
  );


  it('accepts a quote within the freshness window', () => {

    expect(
      isFreshRestQuote({
        price: 100,
        stale: false,
        hasError: false,
        fetchedAt: now - 14_999,
        now,
        maxAgeMs: 15_000,
      })
    ).toBe(true);

  });


  it('rejects an expired quote', () => {

    expect(
      isFreshRestQuote({
        price: 100,
        stale: false,
        hasError: false,
        fetchedAt: now - 15_001,
        now,
        maxAgeMs: 15_000,
      })
    ).toBe(false);

  });


  it('rejects stale, invalid, or errored quotes', () => {

    expect(
      isFreshRestQuote({
        price: 100,
        stale: true,
        hasError: false,
        fetchedAt: now,
        now,
        maxAgeMs: 15_000,
      })
    ).toBe(false);

    expect(
      isFreshRestQuote({
        price: null,
        stale: false,
        hasError: false,
        fetchedAt: now,
        now,
        maxAgeMs: 15_000,
      })
    ).toBe(false);

    expect(
      isFreshRestQuote({
        price: 100,
        stale: false,
        hasError: true,
        fetchedAt: now,
        now,
        maxAgeMs: 15_000,
      })
    ).toBe(false);

  });


  it('rejects future ticks beyond the allowed offset', () => {

    expect(
      isFreshTimestamp({
        timestamp: now + 5_001,
        now,
        maxAgeMs: 30_000,
        maxFutureOffsetMs: 5_000,
      })
    ).toBe(false);

  });

});
