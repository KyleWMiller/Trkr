package com.portfolio.scanner.messaging.producer;

import com.portfolio.scanner.domain.entity.TransactionEvent;
import com.portfolio.scanner.messaging.event.TransactionEventMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionEventProducer {

    private final KafkaTemplate<String, TransactionEventMessage> kafkaTemplate;

    @Value("${app.kafka.topics.transactions}")
    private String transactionsTopic;

    public void publishTransactionEvent(TransactionEvent event) {
        TransactionEventMessage message = TransactionEventMessage.builder()
                .eventId(event.getEventId().toString())
                .eventType(event.getEventType())
                .transactionId(event.getTransaction().getId())
                .transactionHash(event.getTransaction().getHash())
                .payload(event.getPayload())
                .timestamp(event.getCreatedAt())
                .build();

        // Use transaction hash as key for ordering
        String key = event.getTransaction().getHash();

        CompletableFuture<SendResult<String, TransactionEventMessage>> future =
                kafkaTemplate.send(transactionsTopic, key, message);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.debug("Sent message for transaction {} to partition {} with offset {}",
                        key,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            } else {
                log.error("Failed to send message for transaction {}", key, ex);
            }
        });
    }

    public void publishToAnalytics(TransactionEventMessage message) {
        kafkaTemplate.send("xrpl-analytics", message.getTransactionHash(), message)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send analytics message", ex);
                    }
                });
    }

    public void publishAlert(String alertKey, TransactionEventMessage message) {
        kafkaTemplate.send("xrpl-alerts", alertKey, message)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send alert message", ex);
                    }
                });
    }
}
