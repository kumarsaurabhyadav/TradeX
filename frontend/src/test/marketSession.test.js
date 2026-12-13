import { describe, expect, it } from 'vitest';

import {
  getMarketSession,
  isMarketOpen,
} from '../features/marketdata/marketSessionUtils';


describe('market session calculations', () => {

  it('returns OPEN during regular weekday session', () => {

    const date = new Date('2026-01-05T10:00:00+05:30');

    expect(getMarketSession(date)).toBe('OPEN');
    expect(isMarketOpen(date)).toBe(true);

  });


  it('returns PRE_MARKET before opening', () => {

    const date = new Date('2026-01-05T09:00:00+05:30');

    expect(getMarketSession(date)).toBe('PRE_MARKET');

  });


  it('returns CLOSED on weekends', () => {

    const date = new Date('2026-01-04T10:00:00+05:30');

    expect(getMarketSession(date)).toBe('CLOSED');
    expect(isMarketOpen(date)).toBe(false);

  });

});
