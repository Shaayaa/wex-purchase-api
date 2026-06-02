package com.wex.transactions.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

// JPA entity for a purchase transaction.
@Entity
@Table(name = "purchase_transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
@ToString
public class PurchaseTransaction {

    // Transaction ID
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    // Transaction description
    @Column(name = "description", nullable = false, length = 50)
    private String description;

    // Date of purchase
    @Column(name = "transaction_date", nullable = false)
    private LocalDate transactionDate;

    // Purchase amount in USD
    @Column(name = "purchase_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal purchaseAmount;

    // Record creation timestamp
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}