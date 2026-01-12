package com.portfolio.scanner.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "accounts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "address", nullable = false, unique = true, length = 35)
    private String address;

    @Column(name = "balance", precision = 20, scale = 6)
    private BigDecimal balance;

    @Column(name = "sequence")
    private Long sequence;

    @Column(name = "owner_count")
    private Integer ownerCount;

    @Column(name = "previous_txn_id", length = 64)
    private String previousTxnId;

    @Column(name = "previous_txn_lgr_seq")
    private Long previousTxnLgrSeq;

    @Column(name = "first_seen_ledger")
    private Long firstSeenLedger;

    @Column(name = "last_updated_ledger")
    private Long lastUpdatedLedger;

    @OneToMany(mappedBy = "account", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Transaction> sentTransactions = new ArrayList<>();

    @OneToMany(mappedBy = "destination", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Transaction> receivedTransactions = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public void addSentTransaction(Transaction transaction) {
        sentTransactions.add(transaction);
        transaction.setAccount(this);
    }

    public void addReceivedTransaction(Transaction transaction) {
        receivedTransactions.add(transaction);
        transaction.setDestination(this);
    }
}
