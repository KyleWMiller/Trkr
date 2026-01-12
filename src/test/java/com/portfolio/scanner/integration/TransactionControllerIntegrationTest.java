package com.portfolio.scanner.integration;

import com.portfolio.scanner.domain.entity.Transaction;
import com.portfolio.scanner.domain.entity.TransactionStatus;
import com.portfolio.scanner.domain.entity.TransactionType;
import com.portfolio.scanner.domain.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
@DisplayName("Transaction Controller Integration Tests")
class TransactionControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("scanner_test")
            .withUsername("scanner")
            .withPassword("scanner");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TransactionRepository transactionRepository;

    private Transaction testTransaction;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();

        testTransaction = Transaction.builder()
                .hash("TESTHASH123456789012345678901234567890123456789012345678901234")
                .transactionType(TransactionType.Payment)
                .status(TransactionStatus.VALIDATED)
                .accountAddress("rTestSourceAddress123456789012")
                .destinationAddress("rTestDestAddress12345678901234")
                .amount(new BigDecimal("100.000000"))
                .fee(new BigDecimal("0.000012"))
                .currency("XRP")
                .sequence(1L)
                .ledgerIndex(50000000L)
                .resultCode("tesSUCCESS")
                .closeTime(Instant.now())
                .build();

        testTransaction = transactionRepository.save(testTransaction);
    }

    @Test
    @DisplayName("GET /api/v1/transactions should return paginated transactions")
    void listTransactions_ReturnsPagedResults() throws Exception {
        mockMvc.perform(get("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page", is(0)))
                .andExpect(jsonPath("$.totalElements", is(1)));
    }

    @Test
    @DisplayName("GET /api/v1/transactions/{hash} should return transaction")
    void getTransaction_WithValidHash_ReturnsTransaction() throws Exception {
        mockMvc.perform(get("/api/v1/transactions/{hash}", testTransaction.getHash())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hash", is(testTransaction.getHash())))
                .andExpect(jsonPath("$.transactionType", is("Payment")))
                .andExpect(jsonPath("$.status", is("VALIDATED")));
    }

    @Test
    @DisplayName("GET /api/v1/transactions/{hash} should return 404 for non-existent hash")
    void getTransaction_WithInvalidHash_Returns404() throws Exception {
        mockMvc.perform(get("/api/v1/transactions/{hash}", "NONEXISTENT")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Not Found")));
    }

    @Test
    @DisplayName("GET /api/v1/transactions/by-account/{address} should return account transactions")
    void getTransactionsByAccount_ReturnsResults() throws Exception {
        mockMvc.perform(get("/api/v1/transactions/by-account/{address}", testTransaction.getAccountAddress())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].accountAddress", is(testTransaction.getAccountAddress())));
    }

    @Test
    @DisplayName("GET /api/v1/transactions/by-type/{type} should filter by type")
    void getTransactionsByType_FiltersCorrectly() throws Exception {
        mockMvc.perform(get("/api/v1/transactions/by-type/{type}", "Payment")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].transactionType", is("Payment")));
    }

    @Test
    @DisplayName("GET /api/v1/transactions/recent should return recent transactions")
    void getRecentTransactions_ReturnsResults() throws Exception {
        mockMvc.perform(get("/api/v1/transactions/recent")
                        .param("limit", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }
}
