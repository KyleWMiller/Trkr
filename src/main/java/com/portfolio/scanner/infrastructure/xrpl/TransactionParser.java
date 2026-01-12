package com.portfolio.scanner.infrastructure.xrpl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.primitives.UnsignedLong;
import com.portfolio.scanner.domain.entity.Transaction;
import com.portfolio.scanner.domain.entity.TransactionStatus;
import com.portfolio.scanner.domain.entity.TransactionType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.xrpl.xrpl4j.model.client.transactions.TransactionResult;
import org.xrpl.xrpl4j.model.transactions.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionParser {

    private final ObjectMapper objectMapper;

    // XRPL epoch starts at Jan 1, 2000 00:00:00 UTC
    private static final long RIPPLE_EPOCH_OFFSET = 946684800L;

    public Transaction parse(TransactionResult<?> txResult, Long ledgerIndex) {
        org.xrpl.xrpl4j.model.transactions.Transaction tx = txResult.transaction();

        Transaction.TransactionBuilder builder = Transaction.builder()
                .hash(txResult.hash().value())
                .transactionType(parseTransactionType(tx))
                .status(parseStatus(txResult))
                .accountAddress(tx.account().value())
                .fee(parseDropsToXrp(tx.fee().value()))
                .sequence(tx.sequence().longValue())
                .ledgerIndex(ledgerIndex)
                .flags(0L); // Default flags value

        // Parse result code
        txResult.metadata().ifPresent(meta -> {
            builder.resultCode(meta.transactionResult());
        });

        // Parse close time
        txResult.closeDate().ifPresent(closeDate -> {
            builder.closeTime(rippleTimeToInstant(closeDate.longValue()));
        });

        // Parse specific transaction type fields
        if (tx instanceof Payment payment) {
            parsePayment(payment, builder);
        } else if (tx instanceof OfferCreate offerCreate) {
            parseOfferCreate(offerCreate, builder);
        } else if (tx instanceof TrustSet trustSet) {
            parseTrustSet(trustSet, builder);
        }

        // Store raw transaction as JSON
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> rawTx = objectMapper.convertValue(tx, Map.class);
            builder.rawTransaction(rawTx);
        } catch (Exception e) {
            log.warn("Failed to serialize raw transaction", e);
        }

        return builder.build();
    }

    private void parsePayment(Payment payment, Transaction.TransactionBuilder builder) {
        builder.destinationAddress(payment.destination().value());

        payment.destinationTag().ifPresent(tag -> builder.destinationTag(tag.longValue()));
        payment.sourceTag().ifPresent(tag -> builder.sourceTag(tag.longValue()));

        // Parse amount
        CurrencyAmount amount = payment.amount();
        if (amount instanceof XrpCurrencyAmount xrpAmount) {
            builder.amount(parseDropsToXrp(xrpAmount.value()));
            builder.currency("XRP");
        } else if (amount instanceof IssuedCurrencyAmount issuedAmount) {
            builder.amount(new BigDecimal(issuedAmount.value()));
            builder.currency(issuedAmount.currency());
            builder.issuer(issuedAmount.issuer().value());
        }
    }

    private void parseOfferCreate(OfferCreate offer, Transaction.TransactionBuilder builder) {
        // Parse taker gets/pays amounts
        CurrencyAmount takerGets = offer.takerGets();
        if (takerGets instanceof XrpCurrencyAmount xrpAmount) {
            builder.amount(parseDropsToXrp(xrpAmount.value()));
            builder.currency("XRP");
        } else if (takerGets instanceof IssuedCurrencyAmount issuedAmount) {
            builder.amount(new BigDecimal(issuedAmount.value()));
            builder.currency(issuedAmount.currency());
            builder.issuer(issuedAmount.issuer().value());
        }
    }

    private void parseTrustSet(TrustSet trustSet, Transaction.TransactionBuilder builder) {
        IssuedCurrencyAmount limitAmount = trustSet.limitAmount();
        builder.amount(new BigDecimal(limitAmount.value()));
        builder.currency(limitAmount.currency());
        builder.issuer(limitAmount.issuer().value());
    }

    private TransactionType parseTransactionType(org.xrpl.xrpl4j.model.transactions.Transaction tx) {
        String typeName = tx.getClass().getSimpleName();
        try {
            return TransactionType.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            log.warn("Unknown transaction type: {}", typeName);
            return TransactionType.Unknown;
        }
    }

    private TransactionStatus parseStatus(TransactionResult<?> txResult) {
        if (txResult.validated()) {
            return txResult.metadata()
                    .map(meta -> "tesSUCCESS".equals(meta.transactionResult())
                            ? TransactionStatus.VALIDATED
                            : TransactionStatus.FAILED)
                    .orElse(TransactionStatus.VALIDATED);
        }
        return TransactionStatus.PENDING;
    }

    private BigDecimal parseDropsToXrp(UnsignedLong drops) {
        return new BigDecimal(drops.toString()).divide(BigDecimal.valueOf(1_000_000));
    }

    private BigDecimal parseDropsToXrp(String drops) {
        return new BigDecimal(drops).divide(BigDecimal.valueOf(1_000_000));
    }

    private BigDecimal parseDropsToXrp(long drops) {
        return BigDecimal.valueOf(drops).divide(BigDecimal.valueOf(1_000_000));
    }

    private Instant rippleTimeToInstant(long rippleTime) {
        return Instant.ofEpochSecond(rippleTime + RIPPLE_EPOCH_OFFSET);
    }
}
