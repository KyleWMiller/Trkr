package com.portfolio.scanner.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
public class LedgerResponse {
    private Long id;
    private Long ledgerIndex;
    private String ledgerHash;
    private String parentHash;
    private Instant closeTime;
    private Integer closeTimeResolution;
    private BigDecimal totalCoins;
    private Integer transactionCount;
    private Integer accountCount;
    private Instant createdAt;
}
