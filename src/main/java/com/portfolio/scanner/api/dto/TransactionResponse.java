package com.portfolio.scanner.api.dto;

import com.portfolio.scanner.domain.entity.TransactionStatus;
import com.portfolio.scanner.domain.entity.TransactionType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Data
@Builder
public class TransactionResponse {
    private Long id;
    private String hash;
    private TransactionType transactionType;
    private TransactionStatus status;
    private String accountAddress;
    private String destinationAddress;
    private BigDecimal amount;
    private BigDecimal fee;
    private String currency;
    private String issuer;
    private Long sequence;
    private Long ledgerIndex;
    private Long sourceTag;
    private Long destinationTag;
    private String resultCode;
    private String resultMessage;
    private Instant closeTime;
    private Instant createdAt;
    private Map<String, Object> memos;
}
