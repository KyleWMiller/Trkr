package com.portfolio.scanner.infrastructure.xrpl;

import com.google.common.primitives.UnsignedInteger;
import com.portfolio.scanner.service.TransactionProcessingService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.xrpl.xrpl4j.client.JsonRpcClientErrorException;
import org.xrpl.xrpl4j.model.client.common.LedgerIndex;
import org.xrpl.xrpl4j.model.client.common.LedgerSpecifier;
import org.xrpl.xrpl4j.model.client.ledger.LedgerResult;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Component
@RequiredArgsConstructor
@Slf4j
public class LedgerSubscriber {

    private final XrplClientWrapper xrplClient;
    private final TransactionProcessingService transactionProcessingService;

    @Value("${xrpl.connection.reconnect-delay-ms:5000}")
    private long reconnectDelayMs;

    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private final AtomicLong lastProcessedLedger = new AtomicLong(0);
    private final AtomicLong consecutiveErrors = new AtomicLong(0);

    @PostConstruct
    public void init() {
        log.info("Initializing XRPL Ledger Subscriber");
        isRunning.set(true);
    }

    @PreDestroy
    public void shutdown() {
        log.info("Shutting down XRPL Ledger Subscriber");
        isRunning.set(false);
    }

    @Scheduled(fixedDelayString = "${xrpl.polling.interval-ms:4000}")
    public void pollForNewLedgers() {
        if (!isRunning.get()) {
            return;
        }

        try {
            Long currentLedger = xrplClient.getCurrentLedgerIndex();
            long lastProcessed = lastProcessedLedger.get();

            if (lastProcessed == 0) {
                // First run - start from current ledger
                lastProcessedLedger.set(currentLedger);
                log.info("Starting ledger subscription from ledger {}", currentLedger);
                return;
            }

            // Process any missed ledgers
            if (currentLedger > lastProcessed) {
                long gap = currentLedger - lastProcessed;
                if (gap > 100) {
                    log.warn("Large ledger gap detected: {} ledgers behind. Processing last 100 only.", gap);
                    lastProcessed = currentLedger - 100;
                }

                for (long ledgerIndex = lastProcessed + 1; ledgerIndex <= currentLedger; ledgerIndex++) {
                    processLedger(ledgerIndex);
                }
            }

            consecutiveErrors.set(0);

        } catch (Exception e) {
            long errors = consecutiveErrors.incrementAndGet();
            log.error("Error polling for ledgers (consecutive errors: {})", errors, e);

            if (errors >= 10) {
                log.error("Too many consecutive errors, backing off...");
                try {
                    Thread.sleep(reconnectDelayMs * 2);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    private void processLedger(long ledgerIndex) {
        try {
            log.debug("Processing ledger {}", ledgerIndex);

            LedgerResult ledgerResult = xrplClient.getLedger(
                    LedgerSpecifier.of(LedgerIndex.of(UnsignedInteger.valueOf(ledgerIndex)))
            );

            transactionProcessingService.processLedger(ledgerResult);
            lastProcessedLedger.set(ledgerIndex);

            // transactions() returns List directly in xrpl4j 3.x
            int txCount = ledgerResult.ledger().transactions().size();

            log.debug("Successfully processed ledger {} with {} transactions",
                    ledgerIndex, txCount);

        } catch (JsonRpcClientErrorException e) {
            log.error("Failed to process ledger {}", ledgerIndex, e);
            throw new RuntimeException("Failed to process ledger " + ledgerIndex, e);
        }
    }

    public long getLastProcessedLedger() {
        return lastProcessedLedger.get();
    }

    public boolean isRunning() {
        return isRunning.get();
    }

    public void pause() {
        isRunning.set(false);
        log.info("Ledger subscriber paused");
    }

    public void resume() {
        isRunning.set(true);
        log.info("Ledger subscriber resumed");
    }
}
