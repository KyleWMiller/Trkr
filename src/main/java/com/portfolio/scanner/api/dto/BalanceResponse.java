package com.portfolio.scanner.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
public class BalanceResponse {
    private String address;
    private BigDecimal balance;
    private String currency;
    private Long lastUpdatedLedger;
    private Instant updatedAt;
}
