package com.portfolio.scanner.messaging.consumer;

import com.portfolio.scanner.messaging.event.TransactionEventMessage;
import com.portfolio.scanner.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AnalyticsConsumer {

    private final AnalyticsService analyticsService;

    @KafkaListener(
            topics = "${app.kafka.topics.transactions}",
            groupId = "scanner-analytics-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeForAnalytics(
            ConsumerRecord<String, TransactionEventMessage> record,
            Acknowledgment ack
    ) {
        try {
            log.debug("Received transaction event for analytics: {}", record.key());

            TransactionEventMessage message = record.value();
            analyticsService.processTransactionForAnalytics(message);

            ack.acknowledge();
            log.debug("Analytics processing completed for transaction: {}", record.key());

        } catch (Exception e) {
            log.error("Failed to process analytics for transaction: {}", record.key(), e);
            // Don't acknowledge - will be retried or sent to DLQ
        }
    }
}
