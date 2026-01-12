package com.portfolio.scanner.domain.repository;

import com.portfolio.scanner.domain.entity.Account;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByAddress(String address);

    boolean existsByAddress(String address);

    Page<Account> findByBalanceGreaterThan(BigDecimal minBalance, Pageable pageable);

    @Query("SELECT a FROM Account a WHERE a.lastUpdatedLedger >= :ledgerIndex")
    List<Account> findByLastUpdatedLedgerGreaterThanEqual(@Param("ledgerIndex") Long ledgerIndex);

    @Query("SELECT a FROM Account a WHERE a.createdAt >= :since ORDER BY a.createdAt DESC")
    Page<Account> findRecentAccounts(@Param("since") Instant since, Pageable pageable);

    @Query("SELECT a FROM Account a WHERE a.address IN :addresses")
    List<Account> findByAddressIn(@Param("addresses") List<String> addresses);

    @Query("SELECT COUNT(a) FROM Account a WHERE a.createdAt >= :since")
    long countNewAccountsSince(@Param("since") Instant since);

    @Query(value = """
            SELECT a.* FROM accounts a
            JOIN transactions t ON a.id = t.account_id
            GROUP BY a.id
            ORDER BY COUNT(t.id) DESC
            LIMIT :limit
            """, nativeQuery = true)
    List<Account> findMostActiveAccounts(@Param("limit") int limit);

    @Query("SELECT a FROM Account a ORDER BY a.balance DESC")
    Page<Account> findTopByBalance(Pageable pageable);
}
