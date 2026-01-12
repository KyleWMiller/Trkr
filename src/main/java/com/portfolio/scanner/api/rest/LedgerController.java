package com.portfolio.scanner.api.rest;

import com.portfolio.scanner.api.dto.LedgerResponse;
import com.portfolio.scanner.api.dto.PageResponse;
import com.portfolio.scanner.api.dto.TransactionResponse;
import com.portfolio.scanner.service.LedgerService;
import com.portfolio.scanner.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/ledgers")
@RequiredArgsConstructor
@Tag(name = "Ledgers", description = "XRPL Ledger operations")
public class LedgerController {

    private final LedgerService ledgerService;
    private final TransactionService transactionService;

    @GetMapping
    @Operation(summary = "List all ledgers", description = "Retrieve paginated list of ledgers")
    public ResponseEntity<PageResponse<LedgerResponse>> listLedgers(
            @Parameter(description = "Page number (0-indexed)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field")
            @RequestParam(defaultValue = "ledgerIndex") String sortBy,
            @Parameter(description = "Sort direction")
            @RequestParam(defaultValue = "DESC") Sort.Direction direction
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(direction, sortBy));
        return ResponseEntity.ok(ledgerService.findAll(pageable));
    }

    @GetMapping("/latest")
    @Operation(summary = "Get latest ledger", description = "Retrieve the most recent ledger")
    public ResponseEntity<LedgerResponse> getLatestLedger() {
        return ledgerService.getLatestLedger()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{index}")
    @Operation(summary = "Get ledger by index", description = "Retrieve a ledger by its index")
    public ResponseEntity<LedgerResponse> getLedgerByIndex(
            @Parameter(description = "Ledger index", required = true)
            @PathVariable Long index
    ) {
        return ResponseEntity.ok(ledgerService.getByIndex(index));
    }

    @GetMapping("/hash/{hash}")
    @Operation(summary = "Get ledger by hash", description = "Retrieve a ledger by its hash")
    public ResponseEntity<LedgerResponse> getLedgerByHash(
            @Parameter(description = "Ledger hash", required = true)
            @PathVariable String hash
    ) {
        return ResponseEntity.ok(ledgerService.getByHash(hash));
    }

    @GetMapping("/{index}/transactions")
    @Operation(summary = "Get ledger transactions", description = "Retrieve transactions in a specific ledger")
    public ResponseEntity<PageResponse<TransactionResponse>> getLedgerTransactions(
            @Parameter(description = "Ledger index", required = true)
            @PathVariable Long index,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.ASC, "sequence"));
        return ResponseEntity.ok(transactionService.findByLedger(index, pageable));
    }

    @GetMapping("/range")
    @Operation(summary = "Get ledgers in range", description = "Retrieve ledgers within a specific index range")
    public ResponseEntity<List<LedgerResponse>> getLedgersInRange(
            @Parameter(description = "Start ledger index", required = true)
            @RequestParam Long start,
            @Parameter(description = "End ledger index", required = true)
            @RequestParam Long end
    ) {
        if (end - start > 1000) {
            throw new IllegalArgumentException("Range cannot exceed 1000 ledgers");
        }
        return ResponseEntity.ok(ledgerService.findByIndexRange(start, end));
    }

    @GetMapping("/by-time")
    @Operation(summary = "Get ledgers by time range", description = "Retrieve ledgers within a specific time range")
    public ResponseEntity<PageResponse<LedgerResponse>> getLedgersByTimeRange(
            @Parameter(description = "Start time (ISO-8601)", required = true)
            @RequestParam Instant startTime,
            @Parameter(description = "End time (ISO-8601)", required = true)
            @RequestParam Instant endTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "closeTime"));
        return ResponseEntity.ok(ledgerService.findByTimeRange(startTime, endTime, pageable));
    }
}
