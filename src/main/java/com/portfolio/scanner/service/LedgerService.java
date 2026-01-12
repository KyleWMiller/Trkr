package com.portfolio.scanner.service;

import com.portfolio.scanner.api.dto.LedgerResponse;
import com.portfolio.scanner.api.dto.PageResponse;
import com.portfolio.scanner.api.mapper.EntityMapper;
import com.portfolio.scanner.domain.entity.Ledger;
import com.portfolio.scanner.domain.repository.LedgerRepository;
import com.portfolio.scanner.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class LedgerService {

    private final LedgerRepository ledgerRepository;
    private final EntityMapper entityMapper;

    @Cacheable(value = "ledgers", key = "#ledgerIndex")
    public LedgerResponse getByIndex(Long ledgerIndex) {
        log.debug("Fetching ledger by index: {}", ledgerIndex);
        Ledger ledger = ledgerRepository.findByLedgerIndex(ledgerIndex)
                .orElseThrow(() -> new ResourceNotFoundException("Ledger", "index", ledgerIndex));
        return entityMapper.toLedgerResponse(ledger);
    }

    @Cacheable(value = "ledgers", key = "'hash:' + #ledgerHash")
    public LedgerResponse getByHash(String ledgerHash) {
        log.debug("Fetching ledger by hash: {}", ledgerHash);
        Ledger ledger = ledgerRepository.findByLedgerHash(ledgerHash)
                .orElseThrow(() -> new ResourceNotFoundException("Ledger", "hash", ledgerHash));
        return entityMapper.toLedgerResponse(ledger);
    }

    public PageResponse<LedgerResponse> findAll(Pageable pageable) {
        log.debug("Fetching all ledgers, page: {}", pageable);
        Page<Ledger> page = ledgerRepository.findAll(pageable);
        return PageResponse.from(page, entityMapper::toLedgerResponse);
    }

    public PageResponse<LedgerResponse> findLatest(Pageable pageable) {
        log.debug("Fetching latest ledgers");
        Page<Ledger> page = ledgerRepository.findLatestLedgers(pageable);
        return PageResponse.from(page, entityMapper::toLedgerResponse);
    }

    public Optional<LedgerResponse> getLatestLedger() {
        return ledgerRepository.findLatestLedger()
                .map(entityMapper::toLedgerResponse);
    }

    public Optional<Long> getMaxLedgerIndex() {
        return ledgerRepository.findMaxLedgerIndex();
    }

    public List<LedgerResponse> findByIndexRange(Long start, Long end) {
        log.debug("Fetching ledgers from {} to {}", start, end);
        return ledgerRepository.findByLedgerIndexBetween(start, end)
                .stream()
                .map(entityMapper::toLedgerResponse)
                .toList();
    }

    public PageResponse<LedgerResponse> findByTimeRange(Instant start, Instant end, Pageable pageable) {
        log.debug("Fetching ledgers between {} and {}", start, end);
        Page<Ledger> page = ledgerRepository.findByCloseTimeBetween(start, end, pageable);
        return PageResponse.from(page, entityMapper::toLedgerResponse);
    }

    public long countLedgersSince(Instant since) {
        return ledgerRepository.countLedgersSince(since);
    }

    @Transactional
    public Ledger save(Ledger ledger) {
        log.debug("Saving ledger: {}", ledger.getLedgerIndex());
        return ledgerRepository.save(ledger);
    }

    public boolean exists(Long ledgerIndex) {
        return ledgerRepository.existsByLedgerIndex(ledgerIndex);
    }

    public Optional<Ledger> findByIndex(Long ledgerIndex) {
        return ledgerRepository.findByLedgerIndex(ledgerIndex);
    }
}
