-- Initial schema for XRPL Scanner

-- Accounts table
CREATE TABLE accounts (
    id BIGSERIAL PRIMARY KEY,
    address VARCHAR(35) NOT NULL UNIQUE,
    balance DECIMAL(20, 6),
    sequence BIGINT,
    owner_count INTEGER,
    previous_txn_id VARCHAR(64),
    previous_txn_lgr_seq BIGINT,
    first_seen_ledger BIGINT,
    last_updated_ledger BIGINT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Ledgers table
CREATE TABLE ledgers (
    id BIGSERIAL PRIMARY KEY,
    ledger_index BIGINT NOT NULL UNIQUE,
    ledger_hash VARCHAR(64) NOT NULL UNIQUE,
    parent_hash VARCHAR(64),
    close_time TIMESTAMP WITH TIME ZONE,
    close_time_resolution INTEGER,
    total_coins DECIMAL(20, 6),
    transaction_count INTEGER DEFAULT 0,
    account_count INTEGER DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Transaction types enum
CREATE TYPE transaction_type AS ENUM (
    'Payment',
    'OfferCreate',
    'OfferCancel',
    'TrustSet',
    'AccountSet',
    'SetRegularKey',
    'SignerListSet',
    'EscrowCreate',
    'EscrowFinish',
    'EscrowCancel',
    'PaymentChannelCreate',
    'PaymentChannelFund',
    'PaymentChannelClaim',
    'CheckCreate',
    'CheckCash',
    'CheckCancel',
    'DepositPreauth',
    'TicketCreate',
    'NFTokenMint',
    'NFTokenBurn',
    'NFTokenCreateOffer',
    'NFTokenCancelOffer',
    'NFTokenAcceptOffer',
    'AMMCreate',
    'AMMDeposit',
    'AMMWithdraw',
    'AMMVote',
    'AMMBid',
    'AMMDelete',
    'Clawback',
    'XChainCreateBridge',
    'XChainModifyBridge',
    'XChainCreateClaimId',
    'XChainCommit',
    'XChainClaim',
    'XChainAccountCreateCommit',
    'XChainAddClaimAttestation',
    'XChainAddAccountCreateAttestation',
    'Unknown'
);

-- Transaction status enum
CREATE TYPE transaction_status AS ENUM (
    'VALIDATED',
    'PENDING',
    'FAILED'
);

-- Transactions table
CREATE TABLE transactions (
    id BIGSERIAL PRIMARY KEY,
    hash VARCHAR(64) NOT NULL UNIQUE,
    transaction_type transaction_type NOT NULL,
    status transaction_status NOT NULL DEFAULT 'PENDING',
    account_id BIGINT REFERENCES accounts(id),
    account_address VARCHAR(35) NOT NULL,
    destination_address VARCHAR(35),
    destination_id BIGINT REFERENCES accounts(id),
    amount DECIMAL(20, 6),
    fee DECIMAL(20, 6),
    currency VARCHAR(40) DEFAULT 'XRP',
    issuer VARCHAR(35),
    sequence BIGINT,
    ledger_index BIGINT,
    ledger_id BIGINT REFERENCES ledgers(id),
    source_tag BIGINT,
    destination_tag BIGINT,
    flags BIGINT,
    memos JSONB,
    raw_transaction JSONB,
    result_code VARCHAR(50),
    result_message TEXT,
    close_time TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Transaction events table (for Kafka event sourcing)
CREATE TABLE transaction_events (
    id BIGSERIAL PRIMARY KEY,
    event_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    transaction_id BIGINT REFERENCES transactions(id),
    event_type VARCHAR(50) NOT NULL,
    payload JSONB NOT NULL,
    published BOOLEAN DEFAULT FALSE,
    published_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Analytics aggregation table
CREATE TABLE transaction_analytics (
    id BIGSERIAL PRIMARY KEY,
    period_start TIMESTAMP WITH TIME ZONE NOT NULL,
    period_end TIMESTAMP WITH TIME ZONE NOT NULL,
    period_type VARCHAR(20) NOT NULL, -- MINUTE, HOUR, DAY
    transaction_count BIGINT DEFAULT 0,
    total_volume DECIMAL(30, 6) DEFAULT 0,
    avg_fee DECIMAL(20, 6) DEFAULT 0,
    unique_accounts INTEGER DEFAULT 0,
    transaction_types JSONB,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(period_start, period_type)
);

-- Alert rules table
CREATE TABLE alert_rules (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    rule_type VARCHAR(50) NOT NULL,
    conditions JSONB NOT NULL,
    actions JSONB NOT NULL,
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Alerts table
CREATE TABLE alerts (
    id BIGSERIAL PRIMARY KEY,
    alert_rule_id BIGINT REFERENCES alert_rules(id),
    transaction_id BIGINT REFERENCES transactions(id),
    severity VARCHAR(20) NOT NULL,
    message TEXT NOT NULL,
    metadata JSONB,
    acknowledged BOOLEAN DEFAULT FALSE,
    acknowledged_at TIMESTAMP WITH TIME ZONE,
    acknowledged_by VARCHAR(100),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- API keys table for service authentication
CREATE TABLE api_keys (
    id BIGSERIAL PRIMARY KEY,
    key_hash VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    roles JSONB DEFAULT '["READER"]',
    rate_limit INTEGER DEFAULT 100,
    enabled BOOLEAN DEFAULT TRUE,
    expires_at TIMESTAMP WITH TIME ZONE,
    last_used_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Audit log table
CREATE TABLE audit_log (
    id BIGSERIAL PRIMARY KEY,
    action VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id VARCHAR(100),
    actor VARCHAR(100),
    actor_ip VARCHAR(45),
    old_value JSONB,
    new_value JSONB,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Create updated_at trigger function
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

-- Apply updated_at triggers
CREATE TRIGGER update_accounts_updated_at
    BEFORE UPDATE ON accounts
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_alert_rules_updated_at
    BEFORE UPDATE ON alert_rules
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_api_keys_updated_at
    BEFORE UPDATE ON api_keys
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
