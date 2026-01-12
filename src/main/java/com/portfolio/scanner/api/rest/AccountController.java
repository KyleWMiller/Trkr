package com.portfolio.scanner.api.rest;

import com.portfolio.scanner.api.dto.AccountResponse;
import com.portfolio.scanner.api.dto.BalanceResponse;
import com.portfolio.scanner.api.dto.PageResponse;
import com.portfolio.scanner.api.dto.TransactionResponse;
import com.portfolio.scanner.service.AccountService;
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
import java.util.List;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
@Tag(name = "Accounts", description = "XRPL Account operations")
public class AccountController {

    private final AccountService accountService;
    private final TransactionService transactionService;

    @GetMapping
    @Operation(summary = "List all accounts", description = "Retrieve paginated list of accounts")
    public ResponseEntity<PageResponse<AccountResponse>> listAccounts(
            @Parameter(description = "Page number (0-indexed)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field")
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction")
            @RequestParam(defaultValue = "DESC") Sort.Direction direction
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(direction, sortBy));
        return ResponseEntity.ok(accountService.findAll(pageable));
    }

    @GetMapping("/{address}")
    @Operation(summary = "Get account by address", description = "Retrieve account information by address")
    public ResponseEntity<AccountResponse> getAccount(
            @Parameter(description = "Account address", required = true)
            @PathVariable String address
    ) {
        return ResponseEntity.ok(accountService.getByAddress(address));
    }

    @GetMapping("/{address}/balance")
    @Operation(summary = "Get account balance", description = "Retrieve current balance for an account")
    public ResponseEntity<BalanceResponse> getAccountBalance(
            @Parameter(description = "Account address", required = true)
            @PathVariable String address
    ) {
        return ResponseEntity.ok(accountService.getBalance(address));
    }

    @GetMapping("/{address}/transactions")
    @Operation(summary = "Get account transactions", description = "Retrieve transaction history for an account")
    public ResponseEntity<PageResponse<TransactionResponse>> getAccountTransactions(
            @Parameter(description = "Account address", required = true)
            @PathVariable String address,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "closeTime"));
        return ResponseEntity.ok(transactionService.findByAccount(address, pageable));
    }

    @GetMapping("/top")
    @Operation(summary = "Get top accounts by balance", description = "Retrieve accounts with highest balance")
    public ResponseEntity<PageResponse<AccountResponse>> getTopAccounts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100));
        return ResponseEntity.ok(accountService.findTopByBalance(pageable));
    }

    @GetMapping("/active")
    @Operation(summary = "Get most active accounts", description = "Retrieve accounts with most transactions")
    public ResponseEntity<List<AccountResponse>> getMostActiveAccounts(
            @Parameter(description = "Number of accounts to retrieve")
            @RequestParam(defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(accountService.findMostActive(Math.min(limit, 50)));
    }

    @GetMapping("/by-min-balance")
    @Operation(summary = "Get accounts by minimum balance", description = "Retrieve accounts with balance above threshold")
    public ResponseEntity<PageResponse<AccountResponse>> getAccountsByMinBalance(
            @Parameter(description = "Minimum balance in XRP", required = true)
            @RequestParam BigDecimal minBalance,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "balance"));
        return ResponseEntity.ok(accountService.findByMinBalance(minBalance, pageable));
    }
}
