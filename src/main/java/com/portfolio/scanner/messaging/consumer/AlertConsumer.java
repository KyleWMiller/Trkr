package com.portfolio.scanner.messaging.consumer;

import com.portfolio.scanner.messaging.event.TransactionEventMessage;
import com.portfolio.scanner.service.AlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AlertConsumer {

    private final AlertService alertService;

    @KafkaListener(
            topics = "${app.kafka.topics.transactions}",
            groupId = "scanner-alerts-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeForAlerts(
            ConsumerRecord<String, TransactionEventMessage> record,
            Acknowledgment ack
    ) {
        try {
            log.debug("Received transaction event for alerts: {}", record.key());

            TransactionEventMessage message = record.value();
            alertService.evaluateAlertRules(message);

            ack.acknowledge();
            log.debug("Alert evaluation completed for transaction: {}", record.key());

        } catch (Exception e) {
            log.error("Failed to evaluate alerts for transaction: {}", record.key(), e);
            // Don't acknowledge - will be retried or sent to DLQ
        }
    }
}
