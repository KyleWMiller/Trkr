package com.portfolio.scanner.api.grpc;

import com.portfolio.scanner.api.dto.AccountResponse;
import com.portfolio.scanner.api.dto.BalanceResponse;
import com.portfolio.scanner.api.dto.PageResponse;
import com.portfolio.scanner.grpc.*;
import com.portfolio.scanner.service.AccountService;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@GrpcService
@RequiredArgsConstructor
@Slf4j
public class AccountGrpcService extends AccountServiceGrpc.AccountServiceImplBase {

    private final AccountService accountService;

    @Override
    public void getAccount(GetAccountRequest request, StreamObserver<com.portfolio.scanner.grpc.AccountResponse> responseObserver) {
        try {
            log.debug("gRPC: Getting account by address: {}", request.getAddress());

            AccountResponse account = accountService.getByAddress(request.getAddress());
            responseObserver.onNext(toProtoAccount(account));
            responseObserver.onCompleted();

        } catch (Exception e) {
            log.error("gRPC error getting account", e);
            responseObserver.onError(e);
        }
    }

    @Override
    public void getBalance(GetBalanceRequest request, StreamObserver<com.portfolio.scanner.grpc.BalanceResponse> responseObserver) {
        try {
            log.debug("gRPC: Getting balance for address: {}", request.getAddress());

            BalanceResponse balance = accountService.getBalance(request.getAddress());

            com.portfolio.scanner.grpc.BalanceResponse response = com.portfolio.scanner.grpc.BalanceResponse.newBuilder()
                    .setAddress(balance.getAddress())
                    .setBalance(balance.getBalance() != null ? balance.getBalance().toPlainString() : "0")
                    .setCurrency(balance.getCurrency())
                    .setLastUpdatedLedger(balance.getLastUpdatedLedger() != null ? balance.getLastUpdatedLedger() : 0)
                    .setUpdatedAt(balance.getUpdatedAt() != null ? balance.getUpdatedAt().toEpochMilli() : 0)
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (Exception e) {
            log.error("gRPC error getting balance", e);
            responseObserver.onError(e);
        }
    }

    @Override
    public void listAccounts(ListAccountsRequest request, StreamObserver<ListAccountsResponse> responseObserver) {
        try {
            log.debug("gRPC: Listing accounts, page: {}, size: {}", request.getPage(), request.getSize());

            Sort.Direction direction = "ASC".equalsIgnoreCase(request.getSortDirection())
                    ? Sort.Direction.ASC
                    : Sort.Direction.DESC;

            String sortBy = request.getSortBy().isEmpty() ? "createdAt" : request.getSortBy();

            PageRequest pageRequest = PageRequest.of(
                    request.getPage(),
                    Math.min(request.getSize(), 100),
                    Sort.by(direction, sortBy)
            );

            PageResponse<AccountResponse> page = accountService.findAll(pageRequest);

            ListAccountsResponse.Builder responseBuilder = ListAccountsResponse.newBuilder()
                    .setPage(page.getPage())
                    .setSize(page.getSize())
                    .setTotalElements(page.getTotalElements())
                    .setTotalPages(page.getTotalPages());

            for (AccountResponse account : page.getContent()) {
                responseBuilder.addAccounts(toProtoAccount(account));
            }

            responseObserver.onNext(responseBuilder.build());
            responseObserver.onCompleted();

        } catch (Exception e) {
            log.error("gRPC error listing accounts", e);
            responseObserver.onError(e);
        }
    }

    private com.portfolio.scanner.grpc.AccountResponse toProtoAccount(AccountResponse account) {
        var builder = com.portfolio.scanner.grpc.AccountResponse.newBuilder()
                .setId(account.getId())
                .setAddress(account.getAddress())
                .setBalance(account.getBalance() != null ? account.getBalance().toPlainString() : "0");

        if (account.getSequence() != null) {
            builder.setSequence(account.getSequence());
        }
        if (account.getOwnerCount() != null) {
            builder.setOwnerCount(account.getOwnerCount());
        }
        if (account.getFirstSeenLedger() != null) {
            builder.setFirstSeenLedger(account.getFirstSeenLedger());
        }
        if (account.getLastUpdatedLedger() != null) {
            builder.setLastUpdatedLedger(account.getLastUpdatedLedger());
        }
        if (account.getCreatedAt() != null) {
            builder.setCreatedAt(account.getCreatedAt().toEpochMilli());
        }
        if (account.getUpdatedAt() != null) {
            builder.setUpdatedAt(account.getUpdatedAt().toEpochMilli());
        }

        return builder.build();
    }
}
