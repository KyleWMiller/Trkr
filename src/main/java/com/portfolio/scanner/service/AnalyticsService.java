package com.portfolio.scanner.service;

import com.portfolio.scanner.messaging.event.TransactionEventMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {

    // In-memory counters for real-time analytics
    // In production, these would be stored in Redis or a time-series database
    private final Map<String, AtomicLong> transactionCountByType = new ConcurrentHashMap<>();
    private final Map<String, BigDecimal> volumeByType = new ConcurrentHashMap<>();
    private final AtomicLong totalTransactions = new AtomicLong(0);

    public void processTransactionForAnalytics(TransactionEventMessage message) {
        log.debug("Processing analytics for transaction: {}", message.getTransactionHash());

        Map<String, Object> payload = message.getPayload();

        // Update transaction count by type
        String txType = (String) payload.getOrDefault("type", "Unknown");
        transactionCountByType.computeIfAbsent(txType, k -> new AtomicLong(0)).incrementAndGet();

        // Update volume if amount present
        Object amountObj = payload.get("amount");
        if (amountObj != null) {
            BigDecimal amount;
            if (amountObj instanceof Number) {
                amount = BigDecimal.valueOf(((Number) amountObj).doubleValue());
            } else {
                amount = new BigDecimal(amountObj.toString());
            }

            volumeByType.merge(txType, amount, BigDecimal::add);
        }

        // Update total counter
        totalTransactions.incrementAndGet();

        log.debug("Analytics updated - Total: {}, Type: {}", totalTransactions.get(), txType);
    }

    public Map<String, Long> getTransactionCountsByType() {
        Map<String, Long> counts = new ConcurrentHashMap<>();
        transactionCountByType.forEach((type, count) -> counts.put(type, count.get()));
        return counts;
    }

    public Map<String, BigDecimal> getVolumeByType() {
        return new ConcurrentHashMap<>(volumeByType);
    }

    public long getTotalTransactions() {
        return totalTransactions.get();
    }

    public void resetCounters() {
        transactionCountByType.clear();
        volumeByType.clear();
        totalTransactions.set(0);
        log.info("Analytics counters reset");
    }
}
