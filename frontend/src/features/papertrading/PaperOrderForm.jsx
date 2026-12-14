import { useRef, useState } from 'react';

import { toast } from 'sonner';

import {
  ShoppingCart,
  ArrowUpRight,
  ShieldCheck,
  LoaderCircle,
} from 'lucide-react';

import Card from '../../components/ui/Card';

import {
  getApiErrorMessage,
  getApiErrorOutcome,
} from '../../services/api/apiError';

import {
  usePlacePaperOrder,
  usePaperWallet,
} from './usePaperTrading';

import {
  ORDER_SIDES,
  ORDER_TYPES,
  formatCurrency,
  calculateOrderValue,
  createClientOrderId,
  validateOrderForm,
  isRegularMarketSession,
} from './paperTradingUtils';


export default function PaperOrderForm({

  symbol,

  marketPrice,

  quoteStale = true,

}) {

  const [side, setSide] = useState(
    ORDER_SIDES.BUY
  );

  const [orderType, setOrderType] = useState(
    ORDER_TYPES.MARKET
  );

  const [quantity, setQuantity] = useState('1');

  const [limitPrice, setLimitPrice] = useState('');

  const [formError, setFormError] = useState('');

  const [lastOrder, setLastOrder] = useState(null);

  const pendingRequest = useRef(null);

  const submitting = useRef(false);

  const walletQuery = usePaperWallet();

  const placeOrderMutation = usePlacePaperOrder();

  const wallet = walletQuery.data;

  const isBuy = side === ORDER_SIDES.BUY;

  const isMarket = orderType === ORDER_TYPES.MARKET;

  const marketOpen = isRegularMarketSession();

  const isPending = placeOrderMutation.isPending;

  const executionPrice = isMarket
    ? marketPrice
    : limitPrice;

  const estimatedValue = calculateOrderValue(
    executionPrice,
    quantity
  );


  async function handleSubmit(event) {

    event.preventDefault();

    if (submitting.current) {
      return;
    }

    setFormError('');

    setLastOrder(null);

    const validationError = validateOrderForm({

      symbol,

      side,

      orderType,

      quantity,

      limitPrice,
    });

    if (validationError) {

      setFormError(validationError);

      return;
    }

    if (isMarket && !marketOpen) {

      setFormError(
        'Market orders are available during regular market hours.'
      );

      return;
    }

    if (
      isMarket &&
      (
        quoteStale ||
        !Number.isFinite(Number(marketPrice)) ||
        Number(marketPrice) <= 0
      )
    ) {

      setFormError(
        'A fresh market quote is required.'
      );

      return;
    }

    const orderDetails = {

      symbol,

      side,

      orderType,

      quantity: Number(quantity),

      limitPrice: isMarket
        ? null
        : limitPrice.trim(),
    };

    const signature = JSON.stringify(orderDetails);

    if (
      pendingRequest.current &&
      pendingRequest.current.signature !== signature
    ) {

      setFormError(
        'A previous order has an uncertain result. Restore its original details and retry before placing another order.'
      );

      return;
    }

    if (!pendingRequest.current) {

      pendingRequest.current = {

        signature,

        clientOrderId: createClientOrderId(),
      };
    }

    const payload = {

      ...orderDetails,

      clientOrderId:
        pendingRequest.current.clientOrderId,
    };

    submitting.current = true;

    try {

      const order =
        await placeOrderMutation.mutateAsync(
          payload
        );

      pendingRequest.current = null;

      setLastOrder(order);

      if (order.status === 'FILLED') {

        toast.success(
          `${side} order executed successfully`
        );

      } else if (order.status === 'OPEN') {

        toast.success(
          'Limit order placed successfully'
        );

      } else {

        toast.info(
          `Order status: ${order.status}`
        );
      }

    } catch (error) {

      const status = error.response?.status;

      const backendOutcome =
        getApiErrorOutcome(error);

      const uncertainResult =
        backendOutcome === 'UNCERTAIN'
          ? true
          : backendOutcome === 'CONFIRMED'
            ? false
            : !status ||
              status >= 500 ||
              status === 408;

      if (!uncertainResult) {

        pendingRequest.current = null;
      }

      const message = getApiErrorMessage(error);

      setFormError(

        uncertainResult

          ? `${message} Retry the same order details to check the result safely.`

          : message
      );

    } finally {

      submitting.current = false;
    }
  }


  const inputClass = `
    w-full rounded-lg border border-border
    bg-background px-4 py-3
    text-sm text-text-primary
    outline-none focus:border-primary
    disabled:opacity-50
  `;


  return (

    <Card className="space-y-5 p-5">

      <div>

        <h2 className="text-lg font-semibold">

          Place Order

        </h2>

        <p className="mt-1 text-xs text-text-secondary">

          Virtual trading · NSE Equity

        </p>

      </div>


      {/* Wallet balance */}

      <div className="rounded-lg border border-border bg-background p-4">

        <p className="text-xs text-text-secondary">

          Available Funds

        </p>

        <p className="mt-2 text-xl font-semibold">

          {walletQuery.isPending

            ? 'Loading...'

            : formatCurrency(
                wallet?.availableBalance
              )}

        </p>

        <p className="mt-1 text-xs text-text-secondary">

          Locked: {formatCurrency(
            wallet?.lockedBalance
          )}

        </p>

      </div>


      <form
        onSubmit={handleSubmit}
        className="space-y-5"
      >

        {/* BUY / SELL */}

        <div className="grid grid-cols-2 gap-2">

          <button

            type="button"

            disabled={isPending}

            onClick={() =>
              setSide(ORDER_SIDES.BUY)
            }

            className={`rounded-lg py-3 text-sm font-semibold transition-colors ${
              isBuy
                ? 'bg-emerald-600 text-white'
                : 'border border-border text-text-secondary'
            }`}

          >

            BUY

          </button>

          <button

            type="button"

            disabled={isPending}

            onClick={() =>
              setSide(ORDER_SIDES.SELL)
            }

            className={`rounded-lg py-3 text-sm font-semibold transition-colors ${
              !isBuy
                ? 'bg-red-600 text-white'
                : 'border border-border text-text-secondary'
            }`}

          >

            SELL

          </button>

        </div>


        {/* Order type */}

        <div className="space-y-2">

          <label className="text-sm font-medium">

            Order Type

          </label>

          <div className="grid grid-cols-2 gap-2">

            {Object.values(ORDER_TYPES).map(type => (

              <button

                key={type}

                type="button"

                disabled={isPending}

                onClick={() =>
                  setOrderType(type)
                }

                className={`rounded-lg border py-3 text-sm ${
                  orderType === type
                    ? 'border-primary bg-primary/10 text-primary'
                    : 'border-border text-text-secondary'
                }`}

              >

                {type}

              </button>

            ))}

          </div>

        </div>


        {/* Quantity */}

        <div className="space-y-2">

          <label
            htmlFor="paper-quantity"
            className="text-sm font-medium"
          >

            Quantity

          </label>

          <input

            id="paper-quantity"

            type="number"

            min="1"

            max="100000"

            step="1"

            required

            disabled={isPending}

            value={quantity}

            onChange={event =>
              setQuantity(event.target.value)
            }

            className={inputClass}

          />

        </div>


        {/* Limit price */}

        {!isMarket && (

          <div className="space-y-2">

            <label
              htmlFor="paper-limit-price"
              className="text-sm font-medium"
            >

              Limit Price (₹)

            </label>

            <input

              id="paper-limit-price"

              type="text"

              inputMode="decimal"

              placeholder="0.00"

              required

              disabled={isPending}

              value={limitPrice}

              onChange={event =>
                setLimitPrice(event.target.value)
              }

              className={inputClass}

            />

          </div>

        )}


        {/* Order summary */}

        <div className="space-y-3 rounded-lg border border-border bg-background p-4 text-sm">

          <div className="flex justify-between">

            <span className="text-text-secondary">

              Instrument

            </span>

            <span className="font-medium">

              {symbol}

            </span>

          </div>

          <div className="flex justify-between">

            <span className="text-text-secondary">

              {isMarket
                ? 'Market Price'
                : 'Limit Price'}

            </span>

            <span>

              {formatCurrency(executionPrice)}

            </span>

          </div>

          <div className="flex justify-between">

            <span className="text-text-secondary">

              Brokerage

            </span>

            <span>₹0.00</span>

          </div>

          <div className="flex justify-between border-t border-border pt-3 font-semibold">

            <span>

              Estimated Value

            </span>

            <span>

              {formatCurrency(estimatedValue)}

            </span>

          </div>

        </div>


        {isMarket && !marketOpen && (

          <p className="rounded-lg bg-amber-500/10 p-3 text-xs text-amber-400">

            Regular market session is closed.
            You can still place limit orders.

          </p>

        )}


        {isMarket && quoteStale && (

          <p className="text-xs text-amber-400">

            Market quote is unavailable or stale.

          </p>

        )}


        {formError && (

          <p
            role="alert"
            className="rounded-lg bg-red-500/10 p-3 text-sm text-red-400"
          >

            {formError}

          </p>

        )}


        {/* Submit */}

        <button

          type="submit"

          disabled={
            isPending ||
            (isMarket && (!marketOpen || quoteStale))
          }

          className={`flex w-full items-center justify-center gap-2 rounded-lg py-3.5 font-semibold text-white disabled:cursor-not-allowed disabled:opacity-50 ${
            isBuy
              ? 'bg-emerald-600 hover:bg-emerald-700'
              : 'bg-red-600 hover:bg-red-700'
          }`}

        >

          {isPending

            ? <LoaderCircle
                size={18}
                className="animate-spin"
              />

            : isBuy

              ? <ShoppingCart size={18} />

              : <ArrowUpRight size={18} />}

          {isPending

            ? 'Processing Order...'

            : `${side} ${symbol}`}

        </button>


        {lastOrder && (

          <div className="space-y-1 rounded-lg border border-border p-3 text-sm">

            <p className="font-medium">

              Order #{lastOrder.orderId}

            </p>

            <p className="text-text-secondary">

              Status: {lastOrder.status}

            </p>

            {lastOrder.status === 'FILLED' && (

              <p>

                Execution Price: {

                  formatCurrency(
                    lastOrder.averageExecutionPrice
                  )

                }

              </p>

            )}

          </div>

        )}


        <div className="flex items-center gap-2 text-xs text-text-secondary">

          <ShieldCheck
            size={16}
            className="shrink-0 text-primary"
          />

          Simulation only. No real money is involved.

        </div>

      </form>

    </Card>
  );
}