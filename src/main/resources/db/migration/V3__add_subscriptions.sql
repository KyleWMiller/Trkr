-- WebSocket subscriptions tracking

-- Subscription types enum
CREATE TYPE subscription_type AS ENUM (
    'ACCOUNT',
    'LEDGER',
    'TRANSACTION_TYPE',
    'ALL_TRANSACTIONS'
);

-- Active WebSocket subscriptions
CREATE TABLE websocket_subscriptions (
    id BIGSERIAL PRIMARY KEY,
    session_id VARCHAR(100) NOT NULL,
    subscription_type subscription_type NOT NULL,
    filter_value VARCHAR(100), -- account address, transaction type, etc.
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    last_heartbeat TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(session_id, subscription_type, filter_value)
);

-- Index for cleanup of stale subscriptions
CREATE INDEX idx_ws_subscriptions_session ON websocket_subscriptions(session_id);
CREATE INDEX idx_ws_subscriptions_heartbeat ON websocket_subscriptions(last_heartbeat);
CREATE INDEX idx_ws_subscriptions_filter ON websocket_subscriptions(subscription_type, filter_value);

-- Account watch list (accounts to monitor closely)
CREATE TABLE watched_accounts (
    id BIGSERIAL PRIMARY KEY,
    address VARCHAR(35) NOT NULL UNIQUE,
    label VARCHAR(100),
    notification_enabled BOOLEAN DEFAULT TRUE,
    threshold_amount DECIMAL(20, 6),
    created_by VARCHAR(100),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_watched_accounts_address ON watched_accounts(address);

CREATE TRIGGER update_watched_accounts_updated_at
    BEFORE UPDATE ON watched_accounts
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
