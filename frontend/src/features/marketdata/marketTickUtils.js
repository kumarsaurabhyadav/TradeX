export function isValidMarketTick(tick) {

  if (!tick || typeof tick !== 'object') {

    return false;
  }

  const price = Number(tick.lastTradedPrice);

  const exchangeTime =
    Date.parse(tick.exchangeTimestamp);

  const receivedTime =
    Date.parse(tick.receivedAt);


  return (

    tick.exchange === 'NSE' &&

    /^[0-9]{1,25}$/.test(String(tick.symbolToken)) &&

    tick.lastTradedPrice != null &&

    Number.isFinite(price) &&

    price > 0 &&

    Number.isFinite(exchangeTime) &&

    Number.isFinite(receivedTime)
  );
}


export function selectLatestTick(previous, incoming) {

  if (!isValidMarketTick(incoming)) {

    return previous ?? null;
  }

  if (!previous) {

    return incoming;
  }


  const previousTime =
    Date.parse(previous.exchangeTimestamp);

  const incomingTime =
    Date.parse(incoming.exchangeTimestamp);


  if (incomingTime > previousTime) {

    return incoming;
  }

  if (
    incomingTime === previousTime &&

    Date.parse(incoming.receivedAt) >
      Date.parse(previous.receivedAt)
  ) {

    return incoming;
  }

  return previous;
}


export function calculatePriceChange(price, previousClose) {

  if (price == null || previousClose == null) {

    return {
      change: null,
      changePercent: null,
    };
  }

  const current = Number(price);

  const close = Number(previousClose);


  if (
    !Number.isFinite(current) ||

    !Number.isFinite(close) ||

    close <= 0
  ) {

    return {
      change: null,
      changePercent: null,
    };
  }


  const change = current - close;

  return {

    change,

    changePercent: (change / close) * 100,

  };
}