package com.portfolio.scanner.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hash", nullable = false, unique = true, length = 64)
    private String hash;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, columnDefinition = "transaction_type")
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private TransactionType transactionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, columnDefinition = "transaction_status")
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Builder.Default
    private TransactionStatus status = TransactionStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id")
    private Account account;

    @Column(name = "account_address", nullable = false, length = 35)
    private String accountAddress;

    @Column(name = "destination_address", length = 35)
    private String destinationAddress;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_id")
    private Account destination;

    @Column(name = "amount", precision = 20, scale = 6)
    private BigDecimal amount;

    @Column(name = "fee", precision = 20, scale = 6)
    private BigDecimal fee;

    @Column(name = "currency", length = 40)
    @Builder.Default
    private String currency = "XRP";

    @Column(name = "issuer", length = 35)
    private String issuer;

    @Column(name = "sequence")
    private Long sequence;

    @Column(name = "ledger_index")
    private Long ledgerIndex;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ledger_id")
    private Ledger ledger;

    @Column(name = "source_tag")
    private Long sourceTag;

    @Column(name = "destination_tag")
    private Long destinationTag;

    @Column(name = "flags")
    private Long flags;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "memos", columnDefinition = "jsonb")
    private Map<String, Object> memos;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_transaction", columnDefinition = "jsonb")
    private Map<String, Object> rawTransaction;

    @Column(name = "result_code", length = 50)
    private String resultCode;

    @Column(name = "result_message")
    private String resultMessage;

    @Column(name = "close_time")
    private Instant closeTime;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public boolean isSuccessful() {
        return "tesSUCCESS".equals(resultCode);
    }

    public boolean isPayment() {
        return transactionType == TransactionType.Payment;
    }
}
