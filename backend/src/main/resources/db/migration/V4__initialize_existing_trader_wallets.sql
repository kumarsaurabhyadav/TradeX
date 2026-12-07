INSERT INTO wallets (
    user_id,
    available_balance,
    locked_balance,
    currency
)
SELECT
    id,
    1000000.00,
    0.00,
    'INR'
FROM users
WHERE role = 'TRADER'
ON CONFLICT (user_id) DO NOTHING;