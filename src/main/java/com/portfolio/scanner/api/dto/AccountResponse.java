package com.portfolio.scanner.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
public class AccountResponse {
    private Long id;
    private String address;
    private BigDecimal balance;
    private Long sequence;
    private Integer ownerCount;
    private Long firstSeenLedger;
    private Long lastUpdatedLedger;
    private Instant createdAt;
    private Instant updatedAt;
    private Long transactionCount;
}
