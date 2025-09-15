CREATE TABLE payment_transaction (
id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
external_id VARCHAR(128),
order_id VARCHAR(64) NOT NULL,
amount_bigint BIGINT NOT NULL,
currency VARCHAR(8) NOT NULL DEFAULT 'INR',
status VARCHAR(32) NOT NULL,
payment_method VARCHAR(32),
metadata JSONB,
idempotency_key VARCHAR(128),
created_at TIMESTAMP WITH TIME ZONE DEFAULT now(),
updated_at TIMESTAMP WITH TIME ZONE DEFAULT now()
);
CREATE UNIQUE INDEX ux_payment_idempotency ON payment_transaction (idempotency_key) WHERE idempotency_key IS NOT NULL;


CREATE TABLE outbox_event (
id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
aggregate_id VARCHAR(128),
aggregate_type VARCHAR(64),
type VARCHAR(128),
payload JSONB,
processed BOOLEAN DEFAULT FALSE,
created_at TIMESTAMP WITH TIME ZONE DEFAULT now()
);