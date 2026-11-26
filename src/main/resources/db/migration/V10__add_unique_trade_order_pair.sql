ALTER TABLE trades
ADD CONSTRAINT uk_trades_buy_sell_order_pair
UNIQUE (buy_order_id, sell_order_id);