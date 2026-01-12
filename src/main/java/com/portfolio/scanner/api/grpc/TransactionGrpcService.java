package com.portfolio.scanner.api.grpc;

import com.portfolio.scanner.api.dto.PageResponse;
import com.portfolio.scanner.api.dto.TransactionResponse;
import com.portfolio.scanner.domain.entity.TransactionType;
import com.portfolio.scanner.grpc.*;
import com.portfolio.scanner.service.TransactionService;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@GrpcService
@RequiredArgsConstructor
@Slf4j
public class TransactionGrpcService extends TransactionServiceGrpc.TransactionServiceImplBase {

    private final TransactionService transactionService;

    @Override
    public void getTransaction(GetTransactionRequest request, StreamObserver<com.portfolio.scanner.grpc.TransactionResponse> responseObserver) {
        try {
            log.debug("gRPC: Getting transaction by hash: {}", request.getHash());

            TransactionResponse tx = transactionService.getByHash(request.getHash());
            responseObserver.onNext(toProtoTransaction(tx));
            responseObserver.onCompleted();

        } catch (Exception e) {
            log.error("gRPC error getting transaction", e);
            responseObserver.onError(e);
        }
    }

    @Override
    public void listTransactions(ListTransactionsRequest request, StreamObserver<ListTransactionsResponse> responseObserver) {
        try {
            log.debug("gRPC: Listing transactions, page: {}, size: {}", request.getPage(), request.getSize());

            Sort.Direction direction = "ASC".equalsIgnoreCase(request.getSortDirection())
                    ? Sort.Direction.ASC
                    : Sort.Direction.DESC;

            String sortBy = request.getSortBy().isEmpty() ? "closeTime" : request.getSortBy();

            PageRequest pageRequest = PageRequest.of(
                    request.getPage(),
                    Math.min(request.getSize(), 100),
                    Sort.by(direction, sortBy)
            );

            PageResponse<TransactionResponse> page = transactionService.findAll(pageRequest);

            ListTransactionsResponse.Builder responseBuilder = ListTransactionsResponse.newBuilder()
                    .setPage(page.getPage())
                    .setSize(page.getSize())
                    .setTotalElements(page.getTotalElements())
                    .setTotalPages(page.getTotalPages());

            for (TransactionResponse tx : page.getContent()) {
                responseBuilder.addTransactions(toProtoTransaction(tx));
            }

            responseObserver.onNext(responseBuilder.build());
            responseObserver.onCompleted();

        } catch (Exception e) {
            log.error("gRPC error listing transactions", e);
            responseObserver.onError(e);
        }
    }

    @Override
    public void getTransactionsByAccount(GetTransactionsByAccountRequest request, StreamObserver<ListTransactionsResponse> responseObserver) {
        try {
            log.debug("gRPC: Getting transactions for account: {}", request.getAddress());

            PageRequest pageRequest = PageRequest.of(
                    request.getPage(),
                    Math.min(request.getSize(), 100),
                    Sort.by(Sort.Direction.DESC, "closeTime")
            );

            PageResponse<TransactionResponse> page = transactionService.findByAccount(
                    request.getAddress(), pageRequest
            );

            ListTransactionsResponse.Builder responseBuilder = ListTransactionsResponse.newBuilder()
                    .setPage(page.getPage())
                    .setSize(page.getSize())
                    .setTotalElements(page.getTotalElements())
                    .setTotalPages(page.getTotalPages());

            for (TransactionResponse tx : page.getContent()) {
                responseBuilder.addTransactions(toProtoTransaction(tx));
            }

            responseObserver.onNext(responseBuilder.build());
            responseObserver.onCompleted();

        } catch (Exception e) {
            log.error("gRPC error getting transactions by account", e);
            responseObserver.onError(e);
        }
    }

    @Override
    public void streamTransactions(StreamTransactionsRequest request, StreamObserver<com.portfolio.scanner.grpc.TransactionResponse> responseObserver) {
        // This would be connected to Kafka consumer for real-time streaming
        // For now, we'll stream recent transactions
        try {
            log.debug("gRPC: Starting transaction stream");

            var recentTransactions = transactionService.getRecentTransactions(100);
            for (TransactionResponse tx : recentTransactions) {
                // Filter by requested accounts if specified
                if (!request.getAccountAddressesList().isEmpty()) {
                    boolean matches = request.getAccountAddressesList().contains(tx.getAccountAddress())
                            || request.getAccountAddressesList().contains(tx.getDestinationAddress());
                    if (!matches) continue;
                }

                // Filter by transaction types if specified
                if (!request.getTransactionTypesList().isEmpty()) {
                    if (!request.getTransactionTypesList().contains(tx.getTransactionType().name())) {
                        continue;
                    }
                }

                responseObserver.onNext(toProtoTransaction(tx));
            }

            responseObserver.onCompleted();

        } catch (Exception e) {
            log.error("gRPC error streaming transactions", e);
            responseObserver.onError(e);
        }
    }

    private com.portfolio.scanner.grpc.TransactionResponse toProtoTransaction(TransactionResponse tx) {
        var builder = com.portfolio.scanner.grpc.TransactionResponse.newBuilder()
                .setId(tx.getId())
                .setHash(tx.getHash())
                .setTransactionType(tx.getTransactionType().name())
                .setStatus(tx.getStatus().name())
                .setAccountAddress(tx.getAccountAddress())
                .setFee(tx.getFee() != null ? tx.getFee().toPlainString() : "0")
                .setCurrency(tx.getCurrency() != null ? tx.getCurrency() : "XRP")
                .setLedgerIndex(tx.getLedgerIndex() != null ? tx.getLedgerIndex() : 0);

        if (tx.getDestinationAddress() != null) {
            builder.setDestinationAddress(tx.getDestinationAddress());
        }
        if (tx.getAmount() != null) {
            builder.setAmount(tx.getAmount().toPlainString());
        }
        if (tx.getIssuer() != null) {
            builder.setIssuer(tx.getIssuer());
        }
        if (tx.getSequence() != null) {
            builder.setSequence(tx.getSequence());
        }
        if (tx.getSourceTag() != null) {
            builder.setSourceTag(tx.getSourceTag());
        }
        if (tx.getDestinationTag() != null) {
            builder.setDestinationTag(tx.getDestinationTag());
        }
        if (tx.getResultCode() != null) {
            builder.setResultCode(tx.getResultCode());
        }
        if (tx.getCloseTime() != null) {
            builder.setCloseTime(tx.getCloseTime().toEpochMilli());
        }
        if (tx.getCreatedAt() != null) {
            builder.setCreatedAt(tx.getCreatedAt().toEpochMilli());
        }

        return builder.build();
    }
}
