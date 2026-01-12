package com.portfolio.scanner.domain.repository;

import com.portfolio.scanner.domain.entity.Ledger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface LedgerRepository extends JpaRepository<Ledger, Long> {

    Optional<Ledger> findByLedgerIndex(Long ledgerIndex);

    Optional<Ledger> findByLedgerHash(String ledgerHash);

    boolean existsByLedgerIndex(Long ledgerIndex);

    boolean existsByLedgerHash(String ledgerHash);

    @Query("SELECT l FROM Ledger l ORDER BY l.ledgerIndex DESC")
    Page<Ledger> findLatestLedgers(Pageable pageable);

    @Query("SELECT l FROM Ledger l ORDER BY l.ledgerIndex DESC LIMIT 1")
    Optional<Ledger> findLatestLedger();

    @Query("SELECT MAX(l.ledgerIndex) FROM Ledger l")
    Optional<Long> findMaxLedgerIndex();

    @Query("SELECT l FROM Ledger l WHERE l.ledgerIndex >= :start AND l.ledgerIndex <= :end ORDER BY l.ledgerIndex")
    List<Ledger> findByLedgerIndexBetween(@Param("start") Long start, @Param("end") Long end);

    @Query("SELECT l FROM Ledger l WHERE l.closeTime >= :start AND l.closeTime < :end ORDER BY l.closeTime")
    Page<Ledger> findByCloseTimeBetween(
            @Param("start") Instant start,
            @Param("end") Instant end,
            Pageable pageable
    );

    @Query("SELECT COUNT(l) FROM Ledger l WHERE l.closeTime >= :since")
    long countLedgersSince(@Param("since") Instant since);

    @Query("SELECT SUM(l.transactionCount) FROM Ledger l WHERE l.closeTime >= :since")
    Long sumTransactionCountSince(@Param("since") Instant since);

    @Query(value = """
            SELECT DATE_TRUNC('hour', close_time) as hour,
                   COUNT(*) as ledger_count,
                   SUM(transaction_count) as total_transactions,
                   AVG(transaction_count) as avg_transactions_per_ledger
            FROM ledgers
            WHERE close_time >= :since
            GROUP BY DATE_TRUNC('hour', close_time)
            ORDER BY hour DESC
            """, nativeQuery = true)
    List<Object[]> getHourlyLedgerStats(@Param("since") Instant since);
}
