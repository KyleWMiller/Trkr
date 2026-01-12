package com.portfolio.scanner.messaging.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionEventMessage implements Serializable {
    private String eventId;
    private String eventType;
    private Long transactionId;
    private String transactionHash;
    private Map<String, Object> payload;
    private Instant timestamp;
}
