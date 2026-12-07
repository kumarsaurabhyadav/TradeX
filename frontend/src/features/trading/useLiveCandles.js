import { useState } from 'react';

import {
  useLiveMarketPrice,
} from '../marketdata/useLiveMarketPrice';

import {
  aggregateLiveCandle,
  isValidLiveTick,
} from './chartUtils';


function createAggregationState(
  symbol,
  intervalSeconds,
  historicalCandles
) {
  return {
    symbol,
    intervalSeconds,
    historicalCandles,

    currentCandle:
      historicalCandles[
        historicalCandles.length - 1
      ] ?? null,

    liveCandle: null,

    lastTick: null,
  };
}


export function useLiveCandles({
  symbol,
  intervalSeconds,
  historicalCandles,
}) {

  const {
    tick,
    instrument,
    isConnected,
    isFreshTick,
    connectionStatus,
    price,
  } = useLiveMarketPrice(symbol);


  const [aggregation, setAggregation] =
    useState(() =>
      createAggregationState(
        symbol,
        intervalSeconds,
        historicalCandles
      )
    );


  // Reset aggregation when chart context changes.

  const contextChanged =
    aggregation.symbol !== symbol ||
    aggregation.intervalSeconds !== intervalSeconds ||
    aggregation.historicalCandles !== historicalCandles;


  let currentState = contextChanged
    ? createAggregationState(
        symbol,
        intervalSeconds,
        historicalCandles
      )
    : aggregation;


  // Validate incoming market tick.

  const canProcessTick =
    isConnected &&
    isFreshTick &&
    historicalCandles.length > 0 &&
    instrument &&
    isValidLiveTick(tick) &&
    tick.exchange === instrument.exchange &&
    String(tick.symbolToken) ===
      String(instrument.token);


  if (canProcessTick) {

    const exchangeTime = Date.parse(
      tick.exchangeTimestamp
    );

    const receivedTime =
      Date.parse(tick.receivedAt) || 0;

    const previousTick =
      currentState.lastTick;


    // Reject duplicate and out-of-order ticks.

    const isNewTick =
      !previousTick ||
      exchangeTime > previousTick.exchangeTime ||
      (
        exchangeTime === previousTick.exchangeTime &&
        receivedTime > previousTick.receivedTime
      );


    if (isNewTick) {

      const updatedCandle = aggregateLiveCandle(
        currentState.currentCandle,
        tick,
        intervalSeconds
      );


      currentState = {
        ...currentState,

        lastTick: {
          exchangeTime,
          receivedTime,
        },

        currentCandle:
          updatedCandle ??
          currentState.currentCandle,

        liveCandle:
          updatedCandle ??
          currentState.liveCandle,
      };
    }
  }


  // Synchronize state only when aggregation changes.

  if (currentState !== aggregation) {
    setAggregation(currentState);
  }


  return {
    liveCandle: currentState.liveCandle,

    price,

    isConnected,

    isFreshTick,

    connectionStatus,

    latestCandle:
      currentState.liveCandle ??
      historicalCandles[
        historicalCandles.length - 1
      ] ??
      null,
  };
}