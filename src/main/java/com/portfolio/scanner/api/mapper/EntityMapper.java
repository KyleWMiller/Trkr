package com.portfolio.scanner.api.mapper;

import com.portfolio.scanner.api.dto.AccountResponse;
import com.portfolio.scanner.api.dto.LedgerResponse;
import com.portfolio.scanner.api.dto.TransactionResponse;
import com.portfolio.scanner.domain.entity.Account;
import com.portfolio.scanner.domain.entity.Ledger;
import com.portfolio.scanner.domain.entity.Transaction;
import org.springframework.stereotype.Component;

@Component
public class EntityMapper {

    public TransactionResponse toTransactionResponse(Transaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .hash(transaction.getHash())
                .transactionType(transaction.getTransactionType())
                .status(transaction.getStatus())
                .accountAddress(transaction.getAccountAddress())
                .destinationAddress(transaction.getDestinationAddress())
                .amount(transaction.getAmount())
                .fee(transaction.getFee())
                .currency(transaction.getCurrency())
                .issuer(transaction.getIssuer())
                .sequence(transaction.getSequence())
                .ledgerIndex(transaction.getLedgerIndex())
                .sourceTag(transaction.getSourceTag())
                .destinationTag(transaction.getDestinationTag())
                .resultCode(transaction.getResultCode())
                .resultMessage(transaction.getResultMessage())
                .closeTime(transaction.getCloseTime())
                .createdAt(transaction.getCreatedAt())
                .memos(transaction.getMemos())
                .build();
    }

    public AccountResponse toAccountResponse(Account account) {
        return AccountResponse.builder()
                .id(account.getId())
                .address(account.getAddress())
                .balance(account.getBalance())
                .sequence(account.getSequence())
                .ownerCount(account.getOwnerCount())
                .firstSeenLedger(account.getFirstSeenLedger())
                .lastUpdatedLedger(account.getLastUpdatedLedger())
                .createdAt(account.getCreatedAt())
                .updatedAt(account.getUpdatedAt())
                .transactionCount((long) (account.getSentTransactions().size() + account.getReceivedTransactions().size()))
                .build();
    }

    public AccountResponse toAccountResponseWithoutTransactions(Account account) {
        return AccountResponse.builder()
                .id(account.getId())
                .address(account.getAddress())
                .balance(account.getBalance())
                .sequence(account.getSequence())
                .ownerCount(account.getOwnerCount())
                .firstSeenLedger(account.getFirstSeenLedger())
                .lastUpdatedLedger(account.getLastUpdatedLedger())
                .createdAt(account.getCreatedAt())
                .updatedAt(account.getUpdatedAt())
                .build();
    }

    public LedgerResponse toLedgerResponse(Ledger ledger) {
        return LedgerResponse.builder()
                .id(ledger.getId())
                .ledgerIndex(ledger.getLedgerIndex())
                .ledgerHash(ledger.getLedgerHash())
                .parentHash(ledger.getParentHash())
                .closeTime(ledger.getCloseTime())
                .closeTimeResolution(ledger.getCloseTimeResolution())
                .totalCoins(ledger.getTotalCoins())
                .transactionCount(ledger.getTransactionCount())
                .accountCount(ledger.getAccountCount())
                .createdAt(ledger.getCreatedAt())
                .build();
    }
}
