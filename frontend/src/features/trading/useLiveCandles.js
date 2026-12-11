import { useState } from 'react';

import {
  useLiveMarketPrice,
} from '../marketdata/useLiveMarketPrice';

import {
  aggregateLiveCandle,
  isValidLiveTick,
} from './chartUtils';

const EMPTY_CANDLES = [];

function getLastCandle(candles) {
  return candles[candles.length - 1] ?? null;
}

function createAggregationState(
  symbol,
  intervalSeconds,
  historicalCandles
) {
  return {
    symbol,
    intervalSeconds,
    historicalCandles,

    currentCandle: getLastCandle(
      historicalCandles
    ),

    liveCandle: null,

    lastTick: null,
  };
}

function reconcileHistoricalCandles(
  state,
  historicalCandles
) {
  const historicalCandle =
    getLastCandle(historicalCandles);

  const currentCandle = state.currentCandle;

  let mergedCandle = currentCandle;
  let liveCandle = state.liveCandle;

  if (!currentCandle) {
    mergedCandle = historicalCandle;
  } else if (historicalCandle) {
    if (
      historicalCandle.time >
      currentCandle.time
    ) {
      mergedCandle = historicalCandle;
      liveCandle = null;
    } else if (
      historicalCandle.time ===
      currentCandle.time
    ) {
      mergedCandle = state.liveCandle
        ? {
            ...historicalCandle,

            high: Math.max(
              historicalCandle.high,
              currentCandle.high
            ),

            low: Math.min(
              historicalCandle.low,
              currentCandle.low
            ),

            close: currentCandle.close,
          }
        : historicalCandle;

      if (state.liveCandle) {
        liveCandle = mergedCandle;
      }
    }
  }

  return {
    ...state,
    historicalCandles,
    currentCandle: mergedCandle,
    liveCandle,
  };
}

export function useLiveCandles({
  symbol,
  intervalSeconds,
  historicalCandles = EMPTY_CANDLES,
}) {
  const {
    tick,
    instrument,
    isConnected,
    isFreshTick,
    connectionStatus,
    price,
    source,
    tickAgeMs,
    isPriceStale,
  } = useLiveMarketPrice(symbol);

  const [aggregation, setAggregation] =
    useState(() =>
      createAggregationState(
        symbol,
        intervalSeconds,
        historicalCandles
      )
    );

  // Reset only when the actual chart context changes.

  const contextChanged =
    aggregation.symbol !== symbol ||
    aggregation.intervalSeconds !==
      intervalSeconds;

  let currentState = contextChanged
    ? createAggregationState(
        symbol,
        intervalSeconds,
        historicalCandles
      )
    : aggregation;

  // Merge refreshed historical data without
  // unnecessarily resetting the live candle.

  if (
    currentState.historicalCandles !==
    historicalCandles
  ) {
    currentState =
      reconcileHistoricalCandles(
        currentState,
        historicalCandles
      );
  }

  // Historical candles are not required
  // to process a valid live tick.

  const canProcessTick =
    isConnected &&
    isFreshTick &&
    instrument &&
    isValidLiveTick(tick) &&
    tick.exchange === instrument.exchange &&
    String(tick.symbolToken) ===
      String(instrument.token);

  if (canProcessTick) {
    const exchangeTime = Date.parse(
      tick.exchangeTimestamp
    );

    const parsedReceivedTime = Date.parse(
      tick.receivedAt
    );

    const receivedTime =
      Number.isFinite(parsedReceivedTime)
        ? parsedReceivedTime
        : 0;

    const previousTick =
      currentState.lastTick;

    const isNewTick =
      !previousTick ||
      exchangeTime >
        previousTick.exchangeTime ||
      (
        exchangeTime ===
          previousTick.exchangeTime &&
        receivedTime >
          previousTick.receivedTime
      );

    if (isNewTick) {
      const updatedCandle =
        aggregateLiveCandle(
          currentState.currentCandle,
          tick,
          intervalSeconds
        );

      if (updatedCandle) {
        currentState = {
          ...currentState,

          currentCandle: updatedCandle,

          liveCandle: updatedCandle,

          lastTick: {
            exchangeTime,
            receivedTime,
          },
        };
      }
    }
  }

  if (currentState !== aggregation) {
    setAggregation(currentState);
  }

  return {
    liveCandle: currentState.liveCandle,

    latestCandle:
      currentState.currentCandle ??
      getLastCandle(historicalCandles),

    price,
    source,
    tickAgeMs,
    isPriceStale,
    isConnected,
    isFreshTick,
    connectionStatus,
  };
} 