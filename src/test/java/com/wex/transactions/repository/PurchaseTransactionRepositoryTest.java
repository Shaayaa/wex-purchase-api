package com.wex.transactions.repository;

import com.wex.transactions.model.PurchaseTransaction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:repo_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.flyway.enabled=true",
    "spring.flyway.locations=classpath:db/migration"
})
@DisplayName("PurchaseTransactionRepository")
class PurchaseTransactionRepositoryTest {

    @Autowired
    private PurchaseTransactionRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("should save and retrieve a transaction by generated UUID")
    void shouldSaveAndRetrieveTransaction() {
        PurchaseTransaction transaction = PurchaseTransaction.builder()
                .description("Office supplies")
                .transactionDate(LocalDate.of(2024, 3, 15))
                .purchaseAmount(new BigDecimal("149.99"))
                .build();

        PurchaseTransaction saved = repository.save(transaction);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getId()).isInstanceOf(UUID.class);

        Optional<PurchaseTransaction> found = repository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getDescription()).isEqualTo("Office supplies");
        assertThat(found.get().getPurchaseAmount()).isEqualByComparingTo("149.99");
        assertThat(found.get().getTransactionDate()).isEqualTo(LocalDate.of(2024, 3, 15));
    }

    @Test
    @DisplayName("should assign unique IDs to different transactions")
    void shouldAssignUniqueIds() {
        PurchaseTransaction t1 = repository.save(buildTransaction("Transaction 1", "10.00"));
        PurchaseTransaction t2 = repository.save(buildTransaction("Transaction 2", "20.00"));

        assertThat(t1.getId()).isNotEqualTo(t2.getId());
    }

    @Test
    @DisplayName("should persist createdAt timestamp automatically")
    void shouldPersistCreatedAtTimestamp() {
        PurchaseTransaction transaction = buildTransaction("Test", "10.00");
        PurchaseTransaction saved = entityManager.persistAndFlush(transaction);
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("should return empty Optional for non-existent UUID")
    void shouldReturnEmptyForNonExistentId() {
        Optional<PurchaseTransaction> result = repository.findById(UUID.randomUUID());
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("should persist description at exactly 50 characters (max boundary)")
    void shouldPersistMaxLengthDescription() {
        String fiftyChars = "A".repeat(50);
        PurchaseTransaction transaction = repository.save(
                buildTransaction(fiftyChars, "100.00"));

        Optional<PurchaseTransaction> found = repository.findById(transaction.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getDescription()).hasSize(50);
    }

    @Test
    @DisplayName("should store amount with exactly 2 decimal places")
    void shouldStoreAmountWithTwoDecimalPlaces() {
        PurchaseTransaction transaction = repository.save(buildTransaction("Test", "99.99"));

        PurchaseTransaction found = repository.findById(transaction.getId()).orElseThrow();
        assertThat(found.getPurchaseAmount().scale()).isEqualTo(2);
        assertThat(found.getPurchaseAmount()).isEqualByComparingTo("99.99");
    }

    private PurchaseTransaction buildTransaction(String description, String amount) {
        return PurchaseTransaction.builder()
                .description(description)
                .transactionDate(LocalDate.of(2024, 1, 1))
                .purchaseAmount(new BigDecimal(amount))
                .build();
    }
}