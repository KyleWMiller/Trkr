package com.portfolio.scanner.api.rest;

import com.portfolio.scanner.api.dto.PageResponse;
import com.portfolio.scanner.api.dto.TransactionResponse;
import com.portfolio.scanner.domain.entity.TransactionStatus;
import com.portfolio.scanner.domain.entity.TransactionType;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@Tag(name = "Transactions", description = "XRPL Transaction operations")
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping
    @Operation(summary = "List all transactions", description = "Retrieve paginated list of transactions with optional filters")
    public ResponseEntity<PageResponse<TransactionResponse>> listTransactions(
            @Parameter(description = "Page number (0-indexed)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field")
            @RequestParam(defaultValue = "closeTime") String sortBy,
            @Parameter(description = "Sort direction")
            @RequestParam(defaultValue = "DESC") Sort.Direction direction
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(direction, sortBy));
        return ResponseEntity.ok(transactionService.findAll(pageable));
    }

    @GetMapping("/{hash}")
    @Operation(summary = "Get transaction by hash", description = "Retrieve a single transaction by its hash")
    public ResponseEntity<TransactionResponse> getTransaction(
            @Parameter(description = "Transaction hash", required = true)
            @PathVariable String hash
    ) {
        return ResponseEntity.ok(transactionService.getByHash(hash));
    }

    @GetMapping("/search")
    @Operation(summary = "Search transactions", description = "Search transactions with multiple filters")
    public ResponseEntity<PageResponse<TransactionResponse>> searchTransactions(
            @Parameter(description = "Account address (sender or receiver)")
            @RequestParam(required = false) String account,
            @Parameter(description = "Destination address")
            @RequestParam(required = false) String destination,
            @Parameter(description = "Transaction type")
            @RequestParam(required = false) TransactionType type,
            @Parameter(description = "Transaction status")
            @RequestParam(required = false) TransactionStatus status,
            @Parameter(description = "Minimum amount")
            @RequestParam(required = false) BigDecimal minAmount,
            @Parameter(description = "Maximum amount")
            @RequestParam(required = false) BigDecimal maxAmount,
            @Parameter(description = "Currency (e.g., XRP)")
            @RequestParam(required = false) String currency,
            @Parameter(description = "Start time (ISO-8601)")
            @RequestParam(required = false) Instant startTime,
            @Parameter(description = "End time (ISO-8601)")
            @RequestParam(required = false) Instant endTime,
            @Parameter(description = "Page number")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field")
            @RequestParam(defaultValue = "closeTime") String sortBy,
            @Parameter(description = "Sort direction")
            @RequestParam(defaultValue = "DESC") Sort.Direction direction
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(direction, sortBy));
        PageResponse<TransactionResponse> result = transactionService.search(
                account, destination, type, status,
                minAmount, maxAmount, currency,
                startTime, endTime, pageable
        );
        return ResponseEntity.ok(result);
    }

    @GetMapping("/recent")
    @Operation(summary = "Get recent transactions", description = "Retrieve most recent transactions")
    public ResponseEntity<List<TransactionResponse>> getRecentTransactions(
            @Parameter(description = "Number of transactions to retrieve")
            @RequestParam(defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(transactionService.getRecentTransactions(Math.min(limit, 100)));
    }

    @GetMapping("/by-account/{address}")
    @Operation(summary = "Get transactions by account", description = "Retrieve transactions for a specific account")
    public ResponseEntity<PageResponse<TransactionResponse>> getTransactionsByAccount(
            @Parameter(description = "Account address", required = true)
            @PathVariable String address,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "closeTime"));
        return ResponseEntity.ok(transactionService.findByAccount(address, pageable));
    }

    @GetMapping("/by-type/{type}")
    @Operation(summary = "Get transactions by type", description = "Retrieve transactions of a specific type")
    public ResponseEntity<PageResponse<TransactionResponse>> getTransactionsByType(
            @Parameter(description = "Transaction type", required = true)
            @PathVariable TransactionType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "closeTime"));
        return ResponseEntity.ok(transactionService.findByType(type, pageable));
    }

    @GetMapping("/by-ledger/{ledgerIndex}")
    @Operation(summary = "Get transactions by ledger", description = "Retrieve transactions in a specific ledger")
    public ResponseEntity<PageResponse<TransactionResponse>> getTransactionsByLedger(
            @Parameter(description = "Ledger index", required = true)
            @PathVariable Long ledgerIndex,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.ASC, "sequence"));
        return ResponseEntity.ok(transactionService.findByLedger(ledgerIndex, pageable));
    }
}
