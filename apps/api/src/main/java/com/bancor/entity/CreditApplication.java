package com.bancor.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "credit_applications")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreditApplication {

    @Id
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String documentId;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private BigDecimal loanAmount;

    @Column(nullable = false)
    private Integer loanDuration;

    @Column(nullable = false)
    private BigDecimal monthlyIncome;

    @Column(nullable = false)
    private Integer creditScore = 300;

    @Column(nullable = false)
    private String riskLevel = "MEDIUM";

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private CreditStatus status = CreditStatus.PENDING;

    @Column(nullable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime approvedAt;
    private String rejectionReason;
    private BigDecimal disbursementAmount;
    private LocalDateTime fundReservedAt;

    public enum CreditStatus {
        PENDING, APPROVED, DISBURSED, REJECTED, CANCELLED
    }
}
