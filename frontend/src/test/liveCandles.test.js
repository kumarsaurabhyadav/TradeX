import {
  renderHook,
} from '@testing-library/react';

import {
  afterEach,
  beforeEach,
  describe,
  expect,
  it,
  vi,
} from 'vitest';

import {
  useLiveCandles,
} from '../features/trading/useLiveCandles';


describe('live candle aggregation', () => {

  beforeEach(() => {

    vi.useFakeTimers();

    vi.setSystemTime(
      new Date('2026-01-05T10:00:10+05:30')
    );

  });


  afterEach(() => {

    vi.useRealTimers();

  });


  it('updates the current candle from a fresh tick', () => {

    const historicalCandles = [{
      time: 1767583800,
      open: 98,
      high: 99,
      low: 97,
      close: 98,
      volume: 0,
    }];

    const liveMarket = {
      tick: {
        exchange: 'NSE',
        symbolToken: '123',
        lastTradedPrice: '100.50',
        exchangeTimestamp:
          '2026-01-05T10:00:10+05:30',
        receivedAt:
          '2026-01-05T10:00:10+05:30',
      },
      instrument: {
        exchange: 'NSE',
        token: '123',
      },
      isConnected: true,
      isFreshTick: true,
      connectionStatus: 'connected',
      price: 100.5,
      source: 'WEBSOCKET',
      tickAgeMs: 0,
      isPriceStale: false,
    };

    const { result } = renderHook(() =>
      useLiveCandles({
        symbol: 'INFY',
        intervalSeconds: 60,
        historicalCandles,
        liveMarket,
      })
    );

    expect(
      result.current.latestCandle.close
    ).toBe(100.5);

  });


  it('ignores stale tick data', () => {

    const historicalCandles = [{
      time: 1767583800,
      open: 98,
      high: 99,
      low: 97,
      close: 98,
      volume: 0,
    }];

    const liveMarket = {
      tick: {
        exchange: 'NSE',
        symbolToken: '123',
        lastTradedPrice: '100.50',
        exchangeTimestamp:
          '2026-01-05T09:59:30+05:30',
        receivedAt:
          '2026-01-05T09:59:30+05:30',
      },
      instrument: {
        exchange: 'NSE',
        token: '123',
      },
      isConnected: true,
      isFreshTick: false,
      connectionStatus: 'connected',
      price: 100.5,
      source: 'WEBSOCKET',
      tickAgeMs: 40_000,
      isPriceStale: true,
    };

    const { result } = renderHook(() =>
      useLiveCandles({
        symbol: 'INFY',
        intervalSeconds: 60,
        historicalCandles,
        liveMarket,
      })
    );

    expect(
      result.current.latestCandle.close
    ).toBe(98);

  });

});
