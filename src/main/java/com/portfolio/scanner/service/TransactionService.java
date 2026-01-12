package com.portfolio.scanner.service;

import com.portfolio.scanner.api.dto.PageResponse;
import com.portfolio.scanner.api.dto.TransactionResponse;
import com.portfolio.scanner.api.mapper.EntityMapper;
import com.portfolio.scanner.domain.entity.Transaction;
import com.portfolio.scanner.domain.entity.TransactionStatus;
import com.portfolio.scanner.domain.entity.TransactionType;
import com.portfolio.scanner.domain.repository.TransactionRepository;
import com.portfolio.scanner.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final EntityMapper entityMapper;

    @Cacheable(value = "transactions", key = "#hash")
    public TransactionResponse getByHash(String hash) {
        log.debug("Fetching transaction by hash: {}", hash);
        Transaction transaction = transactionRepository.findByHash(hash)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", "hash", hash));
        return entityMapper.toTransactionResponse(transaction);
    }

    public PageResponse<TransactionResponse> findAll(Pageable pageable) {
        log.debug("Fetching all transactions, page: {}", pageable);
        Page<Transaction> page = transactionRepository.findAll(pageable);
        return PageResponse.from(page, entityMapper::toTransactionResponse);
    }

    public PageResponse<TransactionResponse> findByAccount(String address, Pageable pageable) {
        log.debug("Fetching transactions for account: {}", address);
        Page<Transaction> page = transactionRepository.findByAccountOrDestination(address, pageable);
        return PageResponse.from(page, entityMapper::toTransactionResponse);
    }

    public PageResponse<TransactionResponse> findByType(TransactionType type, Pageable pageable) {
        log.debug("Fetching transactions by type: {}", type);
        Page<Transaction> page = transactionRepository.findByTransactionType(type, pageable);
        return PageResponse.from(page, entityMapper::toTransactionResponse);
    }

    public PageResponse<TransactionResponse> findByLedger(Long ledgerIndex, Pageable pageable) {
        log.debug("Fetching transactions for ledger: {}", ledgerIndex);
        Page<Transaction> page = transactionRepository.findByLedgerIndex(ledgerIndex, pageable);
        return PageResponse.from(page, entityMapper::toTransactionResponse);
    }

    public PageResponse<TransactionResponse> search(
            String accountAddress,
            String destinationAddress,
            TransactionType type,
            TransactionStatus status,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            String currency,
            Instant startTime,
            Instant endTime,
            Pageable pageable
    ) {
        log.debug("Searching transactions with filters");

        Specification<Transaction> spec = Specification.where(null);

        if (accountAddress != null) {
            spec = spec.and((root, query, cb) ->
                    cb.or(
                            cb.equal(root.get("accountAddress"), accountAddress),
                            cb.equal(root.get("destinationAddress"), accountAddress)
                    )
            );
        }

        if (destinationAddress != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("destinationAddress"), destinationAddress));
        }

        if (type != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("transactionType"), type));
        }

        if (status != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("status"), status));
        }

        if (minAmount != null) {
            spec = spec.and((root, query, cb) ->
                    cb.greaterThanOrEqualTo(root.get("amount"), minAmount));
        }

        if (maxAmount != null) {
            spec = spec.and((root, query, cb) ->
                    cb.lessThanOrEqualTo(root.get("amount"), maxAmount));
        }

        if (currency != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("currency"), currency));
        }

        if (startTime != null) {
            spec = spec.and((root, query, cb) ->
                    cb.greaterThanOrEqualTo(root.get("closeTime"), startTime));
        }

        if (endTime != null) {
            spec = spec.and((root, query, cb) ->
                    cb.lessThan(root.get("closeTime"), endTime));
        }

        Page<Transaction> page = transactionRepository.findAll(spec, pageable);
        return PageResponse.from(page, entityMapper::toTransactionResponse);
    }

    public List<TransactionResponse> getRecentTransactions(int limit) {
        log.debug("Fetching {} recent transactions", limit);
        return transactionRepository.findTop100ByOrderByCreatedAtDesc()
                .stream()
                .limit(limit)
                .map(entityMapper::toTransactionResponse)
                .toList();
    }

    @Transactional
    public Transaction save(Transaction transaction) {
        log.debug("Saving transaction: {}", transaction.getHash());
        return transactionRepository.save(transaction);
    }

    public boolean exists(String hash) {
        return transactionRepository.existsByHash(hash);
    }
}
