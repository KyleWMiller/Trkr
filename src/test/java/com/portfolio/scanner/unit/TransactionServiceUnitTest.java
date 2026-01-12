package com.portfolio.scanner.unit;

import com.portfolio.scanner.api.dto.PageResponse;
import com.portfolio.scanner.api.dto.TransactionResponse;
import com.portfolio.scanner.api.mapper.EntityMapper;
import com.portfolio.scanner.domain.entity.Transaction;
import com.portfolio.scanner.domain.entity.TransactionStatus;
import com.portfolio.scanner.domain.entity.TransactionType;
import com.portfolio.scanner.domain.repository.TransactionRepository;
import com.portfolio.scanner.exception.ResourceNotFoundException;
import com.portfolio.scanner.service.TransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionService Unit Tests")
class TransactionServiceUnitTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private EntityMapper entityMapper;

    @InjectMocks
    private TransactionService transactionService;

    private Transaction sampleTransaction;
    private TransactionResponse sampleResponse;

    @BeforeEach
    void setUp() {
        sampleTransaction = Transaction.builder()
                .id(1L)
                .hash("ABC123DEF456")
                .transactionType(TransactionType.Payment)
                .status(TransactionStatus.VALIDATED)
                .accountAddress("rSourceAccount123")
                .destinationAddress("rDestAccount456")
                .amount(new BigDecimal("100.00"))
                .fee(new BigDecimal("0.000012"))
                .currency("XRP")
                .sequence(12345L)
                .ledgerIndex(50000000L)
                .resultCode("tesSUCCESS")
                .closeTime(Instant.now())
                .createdAt(Instant.now())
                .build();

        sampleResponse = TransactionResponse.builder()
                .id(1L)
                .hash("ABC123DEF456")
                .transactionType(TransactionType.Payment)
                .status(TransactionStatus.VALIDATED)
                .accountAddress("rSourceAccount123")
                .destinationAddress("rDestAccount456")
                .amount(new BigDecimal("100.00"))
                .fee(new BigDecimal("0.000012"))
                .currency("XRP")
                .build();
    }

    @Test
    @DisplayName("Should return transaction when hash exists")
    void getByHash_WhenExists_ReturnsTransaction() {
        // Given
        when(transactionRepository.findByHash("ABC123DEF456")).thenReturn(Optional.of(sampleTransaction));
        when(entityMapper.toTransactionResponse(sampleTransaction)).thenReturn(sampleResponse);

        // When
        TransactionResponse result = transactionService.getByHash("ABC123DEF456");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getHash()).isEqualTo("ABC123DEF456");
        assertThat(result.getTransactionType()).isEqualTo(TransactionType.Payment);
        verify(transactionRepository).findByHash("ABC123DEF456");
    }

    @Test
    @DisplayName("Should throw exception when hash not found")
    void getByHash_WhenNotExists_ThrowsException() {
        // Given
        when(transactionRepository.findByHash("NONEXISTENT")).thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> transactionService.getByHash("NONEXISTENT"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Transaction")
                .hasMessageContaining("hash")
                .hasMessageContaining("NONEXISTENT");
    }

    @Test
    @DisplayName("Should return paginated transactions")
    void findAll_ReturnsPaginatedResults() {
        // Given
        PageRequest pageRequest = PageRequest.of(0, 10);
        Page<Transaction> page = new PageImpl<>(List.of(sampleTransaction), pageRequest, 1);

        when(transactionRepository.findAll(pageRequest)).thenReturn(page);
        when(entityMapper.toTransactionResponse(any(Transaction.class))).thenReturn(sampleResponse);

        // When
        PageResponse<TransactionResponse> result = transactionService.findAll(pageRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getPage()).isEqualTo(0);
    }

    @Test
    @DisplayName("Should save transaction")
    void save_SavesAndReturnsTransaction() {
        // Given
        when(transactionRepository.save(sampleTransaction)).thenReturn(sampleTransaction);

        // When
        Transaction result = transactionService.save(sampleTransaction);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getHash()).isEqualTo("ABC123DEF456");
        verify(transactionRepository).save(sampleTransaction);
    }

    @Test
    @DisplayName("Should check if transaction exists")
    void exists_ReturnsCorrectResult() {
        // Given
        when(transactionRepository.existsByHash("ABC123DEF456")).thenReturn(true);
        when(transactionRepository.existsByHash("NONEXISTENT")).thenReturn(false);

        // When/Then
        assertThat(transactionService.exists("ABC123DEF456")).isTrue();
        assertThat(transactionService.exists("NONEXISTENT")).isFalse();
    }
}
