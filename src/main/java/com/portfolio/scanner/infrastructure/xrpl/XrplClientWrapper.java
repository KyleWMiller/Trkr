package com.portfolio.scanner.infrastructure.xrpl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.primitives.UnsignedInteger;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.xrpl.xrpl4j.client.JsonRpcClientErrorException;
import org.xrpl.xrpl4j.client.XrplClient;
import org.xrpl.xrpl4j.model.client.accounts.AccountInfoRequestParams;
import org.xrpl.xrpl4j.model.client.accounts.AccountInfoResult;
import org.xrpl.xrpl4j.model.client.accounts.AccountTransactionsRequestParams;
import org.xrpl.xrpl4j.model.client.accounts.AccountTransactionsResult;
import org.xrpl.xrpl4j.model.client.common.LedgerIndexBound;
import org.xrpl.xrpl4j.model.client.common.LedgerSpecifier;
import org.xrpl.xrpl4j.model.client.ledger.LedgerRequestParams;
import org.xrpl.xrpl4j.model.client.ledger.LedgerResult;
import org.xrpl.xrpl4j.model.client.serverinfo.ServerInfoResult;
import org.xrpl.xrpl4j.model.client.transactions.TransactionRequestParams;
import org.xrpl.xrpl4j.model.client.transactions.TransactionResult;
import org.xrpl.xrpl4j.model.transactions.Address;
import org.xrpl.xrpl4j.model.transactions.Hash256;

import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class XrplClientWrapper {

    private final XrplClient xrplClient;
    private final ObjectMapper objectMapper;

    @CircuitBreaker(name = "xrplConnection", fallbackMethod = "getServerInfoFallback")
    @Retry(name = "xrplConnection")
    public ServerInfoResult getServerInfo() throws JsonRpcClientErrorException {
        log.debug("Fetching XRPL server info");
        return xrplClient.serverInformation();
    }

    @CircuitBreaker(name = "xrplConnection", fallbackMethod = "getLedgerFallback")
    @Retry(name = "xrplConnection")
    public LedgerResult getLedger(LedgerSpecifier ledgerSpecifier) throws JsonRpcClientErrorException {
        log.debug("Fetching ledger: {}", ledgerSpecifier);
        LedgerRequestParams params = LedgerRequestParams.builder()
                .ledgerSpecifier(ledgerSpecifier)
                .transactions(true)
                .build();
        return xrplClient.ledger(params);
    }

    @CircuitBreaker(name = "xrplConnection", fallbackMethod = "getLatestValidatedLedgerFallback")
    @Retry(name = "xrplConnection")
    public LedgerResult getLatestValidatedLedger() throws JsonRpcClientErrorException {
        log.debug("Fetching latest validated ledger");
        LedgerRequestParams params = LedgerRequestParams.builder()
                .ledgerSpecifier(LedgerSpecifier.VALIDATED)
                .transactions(true)
                .build();
        return xrplClient.ledger(params);
    }

    @CircuitBreaker(name = "xrplConnection", fallbackMethod = "getAccountInfoFallback")
    @Retry(name = "xrplConnection")
    public AccountInfoResult getAccountInfo(String address) throws JsonRpcClientErrorException {
        log.debug("Fetching account info for: {}", address);
        AccountInfoRequestParams params = AccountInfoRequestParams.builder()
                .account(Address.of(address))
                .ledgerSpecifier(LedgerSpecifier.VALIDATED)
                .build();
        return xrplClient.accountInfo(params);
    }

    @CircuitBreaker(name = "xrplConnection", fallbackMethod = "getAccountTransactionsFallback")
    @Retry(name = "xrplConnection")
    public AccountTransactionsResult getAccountTransactions(
            String address,
            Optional<Long> minLedger,
            Optional<Long> maxLedger,
            int limit
    ) throws JsonRpcClientErrorException {
        log.debug("Fetching transactions for account: {}", address);

        LedgerIndexBound minBound = minLedger.map(l -> LedgerIndexBound.of(l.intValue()))
                .orElse(LedgerIndexBound.of(-1));
        LedgerIndexBound maxBound = maxLedger.map(l -> LedgerIndexBound.of(l.intValue()))
                .orElse(LedgerIndexBound.of(-1));

        AccountTransactionsRequestParams params = AccountTransactionsRequestParams.builder(minBound, maxBound)
                .account(Address.of(address))
                .limit(UnsignedInteger.valueOf(limit))
                .build();

        return xrplClient.accountTransactions(params);
    }

    @CircuitBreaker(name = "xrplConnection", fallbackMethod = "getTransactionFallback")
    @Retry(name = "xrplConnection")
    public TransactionResult<?> getTransaction(String hash) throws JsonRpcClientErrorException {
        log.debug("Fetching transaction: {}", hash);
        TransactionRequestParams params = TransactionRequestParams.of(Hash256.of(hash));
        return xrplClient.transaction(params, org.xrpl.xrpl4j.model.transactions.Transaction.class);
    }

    @CircuitBreaker(name = "xrplConnection")
    @Retry(name = "xrplConnection")
    public Long getCurrentLedgerIndex() throws JsonRpcClientErrorException {
        ServerInfoResult serverInfo = getServerInfo();
        return serverInfo.info().validatedLedger()
                .map(vl -> (long) vl.sequence().unsignedIntegerValue().intValue())
                .orElseThrow(() -> new RuntimeException("Could not get current ledger index"));
    }

    // Fallback methods
    private ServerInfoResult getServerInfoFallback(Exception e) {
        log.error("Failed to get server info, circuit breaker fallback triggered", e);
        throw new RuntimeException("XRPL connection unavailable", e);
    }

    private LedgerResult getLedgerFallback(LedgerSpecifier ledgerSpecifier, Exception e) {
        log.error("Failed to get ledger {}, circuit breaker fallback triggered", ledgerSpecifier, e);
        throw new RuntimeException("XRPL connection unavailable", e);
    }

    private LedgerResult getLatestValidatedLedgerFallback(Exception e) {
        log.error("Failed to get latest validated ledger, circuit breaker fallback triggered", e);
        throw new RuntimeException("XRPL connection unavailable", e);
    }

    private AccountInfoResult getAccountInfoFallback(String address, Exception e) {
        log.error("Failed to get account info for {}, circuit breaker fallback triggered", address, e);
        throw new RuntimeException("XRPL connection unavailable", e);
    }

    private AccountTransactionsResult getAccountTransactionsFallback(
            String address, Optional<Long> minLedger, Optional<Long> maxLedger, int limit, Exception e) {
        log.error("Failed to get transactions for account {}, circuit breaker fallback triggered", address, e);
        throw new RuntimeException("XRPL connection unavailable", e);
    }

    private TransactionResult<?> getTransactionFallback(String hash, Exception e) {
        log.error("Failed to get transaction {}, circuit breaker fallback triggered", hash, e);
        throw new RuntimeException("XRPL connection unavailable", e);
    }
}
