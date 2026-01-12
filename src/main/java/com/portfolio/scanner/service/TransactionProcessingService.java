package com.portfolio.scanner.service;

import com.google.common.primitives.UnsignedLong;
import com.portfolio.scanner.domain.entity.*;
import com.portfolio.scanner.domain.repository.AccountRepository;
import com.portfolio.scanner.domain.repository.LedgerRepository;
import com.portfolio.scanner.domain.repository.TransactionEventRepository;
import com.portfolio.scanner.domain.repository.TransactionRepository;
import com.portfolio.scanner.infrastructure.xrpl.TransactionParser;
import com.portfolio.scanner.infrastructure.xrpl.XrplClientWrapper;
import com.portfolio.scanner.messaging.producer.TransactionEventProducer;
import com.portfolio.scanner.metrics.TransactionMetrics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.xrpl.xrpl4j.model.client.ledger.LedgerResult;
import org.xrpl.xrpl4j.model.client.transactions.TransactionResult;
import org.xrpl.xrpl4j.model.transactions.Hash256;
import org.xrpl.xrpl4j.model.transactions.XrpCurrencyAmount;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionProcessingService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final LedgerRepository ledgerRepository;
    private final TransactionEventRepository transactionEventRepository;
    private final TransactionParser transactionParser;
    private final TransactionEventProducer eventProducer;
    private final TransactionMetrics metrics;
    private final XrplClientWrapper xrplClient;

    private static final long RIPPLE_EPOCH_OFFSET = 946684800L;

    @Transactional
    public void processLedger(LedgerResult ledgerResult) {
        long startTime = System.currentTimeMillis();

        try {
            // Create or update ledger record
            Ledger ledger = createLedgerFromResult(ledgerResult);

            // Process transactions in the ledger - transactions() returns List directly in xrpl4j 3.x
            List<? extends TransactionResult<?>> transactions = ledgerResult.ledger().transactions();
            if (!transactions.isEmpty()) {
                log.debug("Processing {} transactions from ledger {}",
                        transactions.size(), ledger.getLedgerIndex());

                for (var txResult : transactions) {
                    try {
                        processTransactionHash(txResult.hash().value(), ledger);
                    } catch (Exception e) {
                        log.error("Failed to process transaction {} in ledger {}",
                                txResult.hash().value(), ledger.getLedgerIndex(), e);
                        metrics.recordError("transaction_processing");
                    }
                }
            }

            metrics.recordLedgerProcessed(ledger.getLedgerIndex());
            metrics.recordProcessingTime(System.currentTimeMillis() - startTime);

        } catch (Exception e) {
            log.error("Failed to process ledger", e);
            metrics.recordError("ledger_processing");
            throw new RuntimeException("Failed to process ledger", e);
        }
    }

    private Ledger createLedgerFromResult(LedgerResult ledgerResult) {
        // Get ledger index - try result level first, then ledger header
        Long ledgerIndex = ledgerResult.ledgerIndex()
                .map(li -> (long) li.unsignedIntegerValue().intValue())
                .orElseGet(() -> {
                    // ledgerIndex() on header returns LedgerIndex directly (not Optional)
                    return (long) ledgerResult.ledger().ledgerIndex().unsignedIntegerValue().intValue();
                });

        String ledgerHash = ledgerResult.ledgerHash()
                .map(Hash256::value)
                .orElseGet(() -> ledgerResult.ledger().ledgerHash()
                        .map(Hash256::value)
                        .orElse(""));

        // Check if ledger already exists (idempotency)
        Optional<Ledger> existingLedger = ledgerRepository.findByLedgerIndex(ledgerIndex);
        if (existingLedger.isPresent()) {
            log.debug("Ledger {} already exists, skipping creation", ledgerIndex);
            return existingLedger.get();
        }

        // Extract closeTime safely
        Instant closeTime = ledgerResult.ledger().closeTime()
                .map(ct -> rippleTimeToInstant(ct.longValue()))
                .orElse(Instant.now());

        // Extract closeTimeResolution safely
        int closeTimeResolution = ledgerResult.ledger().closeTimeResolution()
                .map(ctr -> ctr.intValue())
                .orElse(10);

        // Extract totalCoins safely
        BigDecimal totalCoins = ledgerResult.ledger().totalCoins()
                .map(XrpCurrencyAmount::toXrp)
                .orElse(BigDecimal.ZERO);

        // Count transactions - transactions() returns List directly
        int txCount = ledgerResult.ledger().transactions().size();

        Ledger ledger = Ledger.builder()
                .ledgerIndex(ledgerIndex)
                .ledgerHash(ledgerHash)
                .parentHash(ledgerResult.ledger().parentHash().value())
                .closeTime(closeTime)
                .closeTimeResolution(closeTimeResolution)
                .totalCoins(totalCoins)
                .transactionCount(txCount)
                .build();

        return ledgerRepository.save(ledger);
    }

    @Async
    protected void processTransactionHash(String txHash, Ledger ledger) {
        // Check idempotency
        if (transactionRepository.existsByHash(txHash)) {
            log.debug("Transaction {} already exists, skipping", txHash);
            return;
        }

        try {
            TransactionResult<?> txResult = xrplClient.getTransaction(txHash);
            Transaction transaction = transactionParser.parse(txResult, ledger.getLedgerIndex());

            // Link to ledger
            transaction.setLedger(ledger);

            // Create or update account records
            Account sourceAccount = getOrCreateAccount(transaction.getAccountAddress());
            transaction.setAccount(sourceAccount);

            if (transaction.getDestinationAddress() != null) {
                Account destAccount = getOrCreateAccount(transaction.getDestinationAddress());
                transaction.setDestination(destAccount);
            }

            // Save transaction
            Transaction savedTx = transactionRepository.save(transaction);

            // Create and publish event
            createAndPublishEvent(savedTx);

            metrics.recordTransactionProcessed(transaction.getTransactionType().name());

            log.debug("Processed transaction {} of type {}",
                    txHash, transaction.getTransactionType());

        } catch (Exception e) {
            log.error("Failed to process transaction {}", txHash, e);
            throw new RuntimeException("Failed to process transaction " + txHash, e);
        }
    }

    private Account getOrCreateAccount(String address) {
        return accountRepository.findByAddress(address)
                .orElseGet(() -> {
                    Account newAccount = Account.builder()
                            .address(address)
                            .balance(BigDecimal.ZERO)
                            .build();
                    return accountRepository.save(newAccount);
                });
    }

    private void createAndPublishEvent(Transaction transaction) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("transactionId", transaction.getId());
        payload.put("hash", transaction.getHash());
        payload.put("type", transaction.getTransactionType().name());
        payload.put("accountAddress", transaction.getAccountAddress());
        payload.put("destinationAddress", transaction.getDestinationAddress());
        payload.put("amount", transaction.getAmount());
        payload.put("currency", transaction.getCurrency());
        payload.put("ledgerIndex", transaction.getLedgerIndex());
        payload.put("closeTime", transaction.getCloseTime());
        payload.put("status", transaction.getStatus().name());
        payload.put("resultCode", transaction.getResultCode());

        TransactionEvent event = TransactionEvent.builder()
                .transaction(transaction)
                .eventType("TRANSACTION_CREATED")
                .payload(payload)
                .build();

        TransactionEvent savedEvent = transactionEventRepository.save(event);

        // Publish to Kafka
        try {
            eventProducer.publishTransactionEvent(savedEvent);
            savedEvent.markAsPublished();
            transactionEventRepository.save(savedEvent);
        } catch (Exception e) {
            log.error("Failed to publish event for transaction {}", transaction.getHash(), e);
            // Event will be retried by outbox pattern
        }
    }

    @Transactional
    public void syncAccountFromXrpl(String address) {
        try {
            var accountInfo = xrplClient.getAccountInfo(address);

            Account account = accountRepository.findByAddress(address)
                    .orElse(Account.builder().address(address).build());

            account.setBalance(accountInfo.accountData().balance().toXrp());
            account.setSequence(accountInfo.accountData().sequence().longValue());
            account.setOwnerCount(accountInfo.accountData().ownerCount().intValue());
            account.setLastUpdatedLedger(accountInfo.ledgerIndex()
                    .map(li -> (long) li.unsignedIntegerValue().intValue())
                    .orElse(null));

            accountRepository.save(account);
            log.info("Synced account {} from XRPL", address);

        } catch (Exception e) {
            log.error("Failed to sync account {} from XRPL", address, e);
            throw new RuntimeException("Failed to sync account", e);
        }
    }

    private BigDecimal parseDropsToXrp(UnsignedLong drops) {
        return new BigDecimal(drops.toString()).divide(BigDecimal.valueOf(1_000_000));
    }

    private BigDecimal parseDropsToXrp(String drops) {
        return new BigDecimal(drops).divide(BigDecimal.valueOf(1_000_000));
    }

    private Instant rippleTimeToInstant(long rippleTime) {
        return Instant.ofEpochSecond(rippleTime + RIPPLE_EPOCH_OFFSET);
    }
}
