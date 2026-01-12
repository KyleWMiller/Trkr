package com.portfolio.scanner.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ledgers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ledger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ledger_index", nullable = false, unique = true)
    private Long ledgerIndex;

    @Column(name = "ledger_hash", nullable = false, unique = true, length = 64)
    private String ledgerHash;

    @Column(name = "parent_hash", length = 64)
    private String parentHash;

    @Column(name = "close_time")
    private Instant closeTime;

    @Column(name = "close_time_resolution")
    private Integer closeTimeResolution;

    @Column(name = "total_coins", precision = 20, scale = 6)
    private BigDecimal totalCoins;

    @Column(name = "transaction_count")
    @Builder.Default
    private Integer transactionCount = 0;

    @Column(name = "account_count")
    @Builder.Default
    private Integer accountCount = 0;

    @OneToMany(mappedBy = "ledger", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Transaction> transactions = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public void addTransaction(Transaction transaction) {
        transactions.add(transaction);
        transaction.setLedger(this);
        this.transactionCount = transactions.size();
    }
}
