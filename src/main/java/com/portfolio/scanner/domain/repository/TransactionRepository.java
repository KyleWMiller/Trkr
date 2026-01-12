package com.portfolio.scanner.domain.repository;

import com.portfolio.scanner.domain.entity.Transaction;
import com.portfolio.scanner.domain.entity.TransactionStatus;
import com.portfolio.scanner.domain.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByHash(String hash);

    boolean existsByHash(String hash);

    Page<Transaction> findByAccountAddress(String accountAddress, Pageable pageable);

    Page<Transaction> findByDestinationAddress(String destinationAddress, Pageable pageable);

    @Query("SELECT t FROM Transaction t WHERE t.accountAddress = :address OR t.destinationAddress = :address")
    Page<Transaction> findByAccountOrDestination(@Param("address") String address, Pageable pageable);

    Page<Transaction> findByTransactionType(TransactionType transactionType, Pageable pageable);

    Page<Transaction> findByStatus(TransactionStatus status, Pageable pageable);

    Page<Transaction> findByLedgerIndex(Long ledgerIndex, Pageable pageable);

    @Query("SELECT t FROM Transaction t WHERE t.closeTime >= :start AND t.closeTime < :end")
    Page<Transaction> findByCloseTimeBetween(
            @Param("start") Instant start,
            @Param("end") Instant end,
            Pageable pageable
    );

    @Query("SELECT t FROM Transaction t WHERE t.amount >= :minAmount AND t.currency = :currency")
    Page<Transaction> findLargeTransactions(
            @Param("minAmount") BigDecimal minAmount,
            @Param("currency") String currency,
            Pageable pageable
    );

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.transactionType = :type AND t.closeTime >= :since")
    long countByTypeAndCloseTimeAfter(
            @Param("type") TransactionType type,
            @Param("since") Instant since
    );

    @Query("SELECT t.transactionType, COUNT(t) FROM Transaction t WHERE t.closeTime >= :since GROUP BY t.transactionType")
    List<Object[]> countByTransactionTypeSince(@Param("since") Instant since);

    @Query("SELECT SUM(t.amount) FROM Transaction t WHERE t.transactionType = :type AND t.currency = :currency AND t.closeTime >= :since")
    BigDecimal sumAmountByTypeAndCurrencySince(
            @Param("type") TransactionType type,
            @Param("currency") String currency,
            @Param("since") Instant since
    );

    @Query("SELECT t FROM Transaction t WHERE t.createdAt >= :since ORDER BY t.createdAt DESC")
    Page<Transaction> findRecentTransactions(@Param("since") Instant since, Pageable pageable);

    @Query(value = """
            SELECT DATE_TRUNC('hour', close_time) as hour,
                   COUNT(*) as count,
                   SUM(amount) as volume
            FROM transactions
            WHERE close_time >= :since
            GROUP BY DATE_TRUNC('hour', close_time)
            ORDER BY hour DESC
            """, nativeQuery = true)
    List<Object[]> getHourlyStats(@Param("since") Instant since);

    @Query("SELECT t FROM Transaction t WHERE t.accountAddress = :address AND t.transactionType = :type ORDER BY t.closeTime DESC")
    Page<Transaction> findByAccountAndType(
            @Param("address") String address,
            @Param("type") TransactionType type,
            Pageable pageable
    );

    List<Transaction> findTop100ByOrderByCreatedAtDesc();
}
