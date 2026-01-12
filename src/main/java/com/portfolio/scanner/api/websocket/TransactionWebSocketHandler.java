package com.portfolio.scanner.api.websocket;

import com.portfolio.scanner.api.dto.TransactionResponse;
import com.portfolio.scanner.messaging.event.TransactionEventMessage;
import com.portfolio.scanner.service.AlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionWebSocketHandler implements AlertService.AlertListener {

    private final SimpMessagingTemplate messagingTemplate;
    private final SubscriptionManager subscriptionManager;

    public void broadcastTransaction(TransactionResponse transaction) {
        // Broadcast to all subscribers
        messagingTemplate.convertAndSend("/topic/transactions", transaction);

        // Send to account-specific topics
        if (transaction.getAccountAddress() != null) {
            messagingTemplate.convertAndSend(
                    "/topic/account/" + transaction.getAccountAddress(),
                    transaction
            );
        }

        if (transaction.getDestinationAddress() != null) {
            messagingTemplate.convertAndSend(
                    "/topic/account/" + transaction.getDestinationAddress(),
                    transaction
            );
        }

        // Send to transaction type topic
        messagingTemplate.convertAndSend(
                "/topic/type/" + transaction.getTransactionType(),
                transaction
        );

        log.debug("Broadcast transaction {} via WebSocket", transaction.getHash());
    }

    @KafkaListener(
            topics = "${app.kafka.topics.transactions}",
            groupId = "scanner-websocket-group"
    )
    public void handleTransactionEvent(TransactionEventMessage message) {
        try {
            Map<String, Object> payload = message.getPayload();

            // Broadcast to all subscribers on transactions topic
            messagingTemplate.convertAndSend("/topic/transactions", payload);

            // Send to account-specific topics
            String accountAddress = (String) payload.get("accountAddress");
            String destinationAddress = (String) payload.get("destinationAddress");

            if (accountAddress != null) {
                messagingTemplate.convertAndSend("/topic/account/" + accountAddress, payload);
            }

            if (destinationAddress != null) {
                messagingTemplate.convertAndSend("/topic/account/" + destinationAddress, payload);
            }

            // Send to type-specific topic
            String txType = (String) payload.get("type");
            if (txType != null) {
                messagingTemplate.convertAndSend("/topic/type/" + txType, payload);
            }

            log.debug("WebSocket broadcast for transaction: {}", message.getTransactionHash());

        } catch (Exception e) {
            log.error("Failed to broadcast transaction via WebSocket", e);
        }
    }

    @Override
    public void onAlert(AlertService.Alert alert) {
        // Broadcast alerts to WebSocket subscribers
        messagingTemplate.convertAndSend("/topic/alerts", Map.of(
                "type", alert.type(),
                "severity", alert.severity(),
                "message", alert.message(),
                "transactionHash", alert.transactionHash(),
                "metadata", alert.metadata()
        ));

        log.debug("Broadcast alert via WebSocket: {}", alert.type());
    }
}
