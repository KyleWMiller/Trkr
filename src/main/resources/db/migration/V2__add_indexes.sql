-- Performance indexes for XRPL Scanner

-- Accounts indexes
CREATE INDEX idx_accounts_address ON accounts(address);
CREATE INDEX idx_accounts_last_updated_ledger ON accounts(last_updated_ledger);
CREATE INDEX idx_accounts_created_at ON accounts(created_at);

-- Ledgers indexes
CREATE INDEX idx_ledgers_ledger_index ON ledgers(ledger_index);
CREATE INDEX idx_ledgers_ledger_hash ON ledgers(ledger_hash);
CREATE INDEX idx_ledgers_close_time ON ledgers(close_time);

-- Transactions indexes
CREATE INDEX idx_transactions_hash ON transactions(hash);
CREATE INDEX idx_transactions_account_address ON transactions(account_address);
CREATE INDEX idx_transactions_destination_address ON transactions(destination_address);
CREATE INDEX idx_transactions_ledger_index ON transactions(ledger_index);
CREATE INDEX idx_transactions_transaction_type ON transactions(transaction_type);
CREATE INDEX idx_transactions_status ON transactions(status);
CREATE INDEX idx_transactions_close_time ON transactions(close_time);
CREATE INDEX idx_transactions_created_at ON transactions(created_at);
CREATE INDEX idx_transactions_currency ON transactions(currency);

-- Composite indexes for common queries
CREATE INDEX idx_transactions_account_type ON transactions(account_address, transaction_type);
CREATE INDEX idx_transactions_account_time ON transactions(account_address, close_time DESC);
CREATE INDEX idx_transactions_ledger_type ON transactions(ledger_index, transaction_type);

-- Transaction events indexes
CREATE INDEX idx_transaction_events_transaction_id ON transaction_events(transaction_id);
CREATE INDEX idx_transaction_events_published ON transaction_events(published) WHERE published = FALSE;
CREATE INDEX idx_transaction_events_created_at ON transaction_events(created_at);

-- Analytics indexes
CREATE INDEX idx_analytics_period ON transaction_analytics(period_start, period_type);

-- Alerts indexes
CREATE INDEX idx_alerts_rule_id ON alerts(alert_rule_id);
CREATE INDEX idx_alerts_transaction_id ON alerts(transaction_id);
CREATE INDEX idx_alerts_acknowledged ON alerts(acknowledged) WHERE acknowledged = FALSE;
CREATE INDEX idx_alerts_created_at ON alerts(created_at);
CREATE INDEX idx_alerts_severity ON alerts(severity);

-- API keys indexes
CREATE INDEX idx_api_keys_key_hash ON api_keys(key_hash);
CREATE INDEX idx_api_keys_enabled ON api_keys(enabled) WHERE enabled = TRUE;

-- Audit log indexes
CREATE INDEX idx_audit_log_entity ON audit_log(entity_type, entity_id);
CREATE INDEX idx_audit_log_actor ON audit_log(actor);
CREATE INDEX idx_audit_log_created_at ON audit_log(created_at);

-- Note: Partial index for "recent transactions" with rolling window not possible in PostgreSQL
-- because CURRENT_TIMESTAMP is not IMMUTABLE. Use idx_transactions_created_at instead.
