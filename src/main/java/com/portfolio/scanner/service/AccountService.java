package com.portfolio.scanner.service;

import com.portfolio.scanner.api.dto.AccountResponse;
import com.portfolio.scanner.api.dto.BalanceResponse;
import com.portfolio.scanner.api.dto.PageResponse;
import com.portfolio.scanner.api.mapper.EntityMapper;
import com.portfolio.scanner.domain.entity.Account;
import com.portfolio.scanner.domain.repository.AccountRepository;
import com.portfolio.scanner.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class AccountService {

    private final AccountRepository accountRepository;
    private final EntityMapper entityMapper;

    @Cacheable(value = "accounts", key = "#address")
    public AccountResponse getByAddress(String address) {
        log.debug("Fetching account by address: {}", address);
        Account account = accountRepository.findByAddress(address)
                .orElseThrow(() -> new ResourceNotFoundException("Account", "address", address));
        return entityMapper.toAccountResponseWithoutTransactions(account);
    }

    @Cacheable(value = "balances", key = "#address")
    public BalanceResponse getBalance(String address) {
        log.debug("Fetching balance for address: {}", address);
        Account account = accountRepository.findByAddress(address)
                .orElseThrow(() -> new ResourceNotFoundException("Account", "address", address));

        return BalanceResponse.builder()
                .address(account.getAddress())
                .balance(account.getBalance())
                .currency("XRP")
                .lastUpdatedLedger(account.getLastUpdatedLedger())
                .updatedAt(account.getUpdatedAt())
                .build();
    }

    public PageResponse<AccountResponse> findAll(Pageable pageable) {
        log.debug("Fetching all accounts, page: {}", pageable);
        Page<Account> page = accountRepository.findAll(pageable);
        return PageResponse.from(page, entityMapper::toAccountResponseWithoutTransactions);
    }

    public PageResponse<AccountResponse> findByMinBalance(BigDecimal minBalance, Pageable pageable) {
        log.debug("Fetching accounts with balance >= {}", minBalance);
        Page<Account> page = accountRepository.findByBalanceGreaterThan(minBalance, pageable);
        return PageResponse.from(page, entityMapper::toAccountResponseWithoutTransactions);
    }

    public PageResponse<AccountResponse> findTopByBalance(Pageable pageable) {
        log.debug("Fetching top accounts by balance");
        Page<Account> page = accountRepository.findTopByBalance(pageable);
        return PageResponse.from(page, entityMapper::toAccountResponseWithoutTransactions);
    }

    public List<AccountResponse> findMostActive(int limit) {
        log.debug("Fetching {} most active accounts", limit);
        return accountRepository.findMostActiveAccounts(limit)
                .stream()
                .map(entityMapper::toAccountResponseWithoutTransactions)
                .toList();
    }

    public long countNewAccountsSince(Instant since) {
        return accountRepository.countNewAccountsSince(since);
    }

    @Transactional
    @CacheEvict(value = {"accounts", "balances"}, key = "#account.address")
    public Account save(Account account) {
        log.debug("Saving account: {}", account.getAddress());
        return accountRepository.save(account);
    }

    @Transactional
    public Account getOrCreate(String address) {
        return accountRepository.findByAddress(address)
                .orElseGet(() -> {
                    log.debug("Creating new account: {}", address);
                    Account newAccount = Account.builder()
                            .address(address)
                            .balance(BigDecimal.ZERO)
                            .build();
                    return accountRepository.save(newAccount);
                });
    }

    public Optional<Account> findByAddress(String address) {
        return accountRepository.findByAddress(address);
    }

    public boolean exists(String address) {
        return accountRepository.existsByAddress(address);
    }
}
