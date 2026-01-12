package com.portfolio.scanner.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
public class TransactionMetrics {

    private final MeterRegistry meterRegistry;
    private final Counter totalTransactionsCounter;
    private final Counter totalLedgersCounter;
    private final Counter errorCounter;
    private final Timer processingTimer;
    private final Map<String, Counter> transactionTypeCounters = new ConcurrentHashMap<>();

    public TransactionMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;

        this.totalTransactionsCounter = Counter.builder("scanner_transactions_processed_total")
                .description("Total number of transactions processed")
                .register(meterRegistry);

        this.totalLedgersCounter = Counter.builder("scanner_ledgers_processed_total")
                .description("Total number of ledgers processed")
                .register(meterRegistry);

        this.errorCounter = Counter.builder("scanner_errors_total")
                .description("Total number of errors")
                .tag("type", "general")
                .register(meterRegistry);

        this.processingTimer = Timer.builder("scanner_processing_time")
                .description("Time taken to process ledgers")
                .register(meterRegistry);
    }

    public void recordTransactionProcessed(String transactionType) {
        totalTransactionsCounter.increment();

        transactionTypeCounters.computeIfAbsent(transactionType, type ->
                Counter.builder("scanner_transactions_by_type")
                        .description("Transactions processed by type")
                        .tag("type", type)
                        .register(meterRegistry)
        ).increment();
    }

    public void recordLedgerProcessed(long ledgerIndex) {
        totalLedgersCounter.increment();

        meterRegistry.gauge("scanner_latest_ledger", ledgerIndex);
    }

    public void recordError(String errorType) {
        Counter.builder("scanner_errors_total")
                .description("Total number of errors")
                .tag("type", errorType)
                .register(meterRegistry)
                .increment();
    }

    public void recordProcessingTime(long milliseconds) {
        processingTimer.record(milliseconds, TimeUnit.MILLISECONDS);
    }

    public void recordXrplConnectionStatus(boolean connected) {
        meterRegistry.gauge("scanner_xrpl_connected", connected ? 1 : 0);
    }
}
