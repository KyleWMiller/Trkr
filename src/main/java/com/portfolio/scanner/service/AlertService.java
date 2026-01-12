package com.portfolio.scanner.service;

import com.portfolio.scanner.messaging.event.TransactionEventMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertService {

    // Watched addresses for monitoring
    private final Set<String> watchedAddresses = ConcurrentHashMap.newKeySet();

    // Large transaction threshold (in XRP)
    private static final BigDecimal LARGE_TX_THRESHOLD = new BigDecimal("10000");

    // Alert listeners (for WebSocket notification)
    private final List<AlertListener> alertListeners = new ArrayList<>();

    public interface AlertListener {
        void onAlert(Alert alert);
    }

    public record Alert(
            String type,
            String severity,
            String message,
            String transactionHash,
            Map<String, Object> metadata
    ) {}

    public void evaluateAlertRules(TransactionEventMessage message) {
        log.debug("Evaluating alert rules for transaction: {}", message.getTransactionHash());

        Map<String, Object> payload = message.getPayload();
        String accountAddress = (String) payload.get("accountAddress");
        String destinationAddress = (String) payload.get("destinationAddress");

        // Check watched addresses
        if (watchedAddresses.contains(accountAddress) || watchedAddresses.contains(destinationAddress)) {
            triggerAlert(new Alert(
                    "WATCHED_ADDRESS_ACTIVITY",
                    "INFO",
                    "Activity detected on watched address",
                    message.getTransactionHash(),
                    payload
            ));
        }

        // Check for large transactions
        Object amountObj = payload.get("amount");
        if (amountObj != null) {
            BigDecimal amount;
            if (amountObj instanceof Number) {
                amount = BigDecimal.valueOf(((Number) amountObj).doubleValue());
            } else {
                amount = new BigDecimal(amountObj.toString());
            }

            if (amount.compareTo(LARGE_TX_THRESHOLD) > 0) {
                triggerAlert(new Alert(
                        "LARGE_TRANSACTION",
                        "WARNING",
                        "Large transaction detected: " + amount + " XRP",
                        message.getTransactionHash(),
                        payload
                ));
            }
        }

        // Check for failed transactions
        String status = (String) payload.get("status");
        String resultCode = (String) payload.get("resultCode");
        if ("FAILED".equals(status) || (resultCode != null && !resultCode.startsWith("tes"))) {
            triggerAlert(new Alert(
                    "FAILED_TRANSACTION",
                    "WARNING",
                    "Failed transaction: " + resultCode,
                    message.getTransactionHash(),
                    payload
            ));
        }
    }

    private void triggerAlert(Alert alert) {
        log.info("Alert triggered: {} - {}", alert.type(), alert.message());

        // Notify all listeners
        for (AlertListener listener : alertListeners) {
            try {
                listener.onAlert(alert);
            } catch (Exception e) {
                log.error("Failed to notify alert listener", e);
            }
        }
    }

    public void addWatchedAddress(String address) {
        watchedAddresses.add(address);
        log.info("Added watched address: {}", address);
    }

    public void removeWatchedAddress(String address) {
        watchedAddresses.remove(address);
        log.info("Removed watched address: {}", address);
    }

    public Set<String> getWatchedAddresses() {
        return Set.copyOf(watchedAddresses);
    }

    public void addAlertListener(AlertListener listener) {
        alertListeners.add(listener);
    }

    public void removeAlertListener(AlertListener listener) {
        alertListeners.remove(listener);
    }
}
