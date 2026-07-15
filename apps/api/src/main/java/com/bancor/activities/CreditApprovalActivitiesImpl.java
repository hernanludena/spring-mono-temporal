package com.bancor.activities;

import com.bancor.dto.CreditApplicationRequest;
import com.bancor.entity.CreditApplication;
import com.bancor.repository.CreditApplicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Random;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreditApprovalActivitiesImpl implements CreditApprovalActivities {

    private final CreditApplicationRepository repository;
    private final Random random = new Random();

    @Override
    public void validateIdentity(CreditApplicationRequest request) {
        log.info("✅ Validating identity for: {} ({})", request.getName(), request.getDocumentId());
        if (request.getName() == null || request.getName().isEmpty()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (request.getDocumentId() == null || request.getDocumentId().isEmpty()) {
            throw new IllegalArgumentException("DocumentId is required");
        }
        log.info("✅ Identity validation passed");
    }

    @Override
    public String consultBureau(UUID applicationId, String documentId) {
        log.info("📋 Consulting bureau for documentId: {}", documentId);
        String[] risks = {"LOW", "MEDIUM", "HIGH"};
        String risk = risks[random.nextInt(risks.length)];
        log.info("📋 Bureau consultation result: {}", risk);

        CreditApplication application = requireApplication(applicationId);
        application.setRiskLevel(risk);
        repository.save(application);

        return risk;
    }

    @Override
    public Integer calculateScore(UUID applicationId, BigDecimal income, BigDecimal amount, String riskLevel) {
        log.info("🧮 Calculating credit score - Income: {}, Amount: {}, Risk: {}", income, amount, riskLevel);
        int baseScore = 650;

        if ("LOW".equals(riskLevel)) {
            baseScore += 150;
        } else if ("HIGH".equals(riskLevel)) {
            baseScore -= 150;
        }

        BigDecimal ratio = amount.divide(income, 2, java.math.RoundingMode.HALF_UP);
        if (ratio.compareTo(BigDecimal.valueOf(3)) > 0) {
            baseScore -= 50;
        }

        int finalScore = Math.max(300, Math.min(850, baseScore));
        log.info("🧮 Credit score calculated: {}", finalScore);

        CreditApplication application = requireApplication(applicationId);
        application.setCreditScore(finalScore);
        repository.save(application);

        return finalScore;
    }

    @Override
    public void preApproveAndBlockFunds(CreditApplication application) {
        log.info("💾 Pre-approving and blocking funds for: {} (Amount: {})", application.getName(), application.getLoanAmount());
        CreditApplication persisted = requireApplication(application.getId());
        persisted.setStatus(CreditApplication.CreditStatus.PENDING);
        persisted.setFundReservedAt(LocalDateTime.now());
        repository.save(persisted);
        log.info("💾 Funds blocked: {}", application.getLoanAmount());
    }

    @Override
    public void disburseMoney(CreditApplication application) {
        log.info("💰 Disbursing money to: {} (Amount: {})", application.getName(), application.getLoanAmount());
        CreditApplication persisted = requireApplication(application.getId());
        persisted.setStatus(CreditApplication.CreditStatus.DISBURSED);
        persisted.setDisbursementAmount(application.getLoanAmount());
        persisted.setApprovedAt(LocalDateTime.now());
        repository.save(persisted);
        log.info("💰 Money disbursed successfully");
    }

    @Override
    public void rejectApplication(CreditApplication application, String reason) {
        log.info("❌ Rejecting application for: {} - Reason: {}", application.getName(), reason);
        CreditApplication persisted = requireApplication(application.getId());
        persisted.setStatus(CreditApplication.CreditStatus.REJECTED);
        persisted.setRejectionReason(reason);
        repository.save(persisted);
        log.info("❌ Application rejected");
    }

    @Override
    public void invalidateFundReservation(CreditApplication application) {
        log.info("🔄 Invalidating fund reservation for: {}", application.getName());
        CreditApplication persisted = requireApplication(application.getId());
        if (persisted.getStatus() == CreditApplication.CreditStatus.PENDING) {
            persisted.setStatus(CreditApplication.CreditStatus.CANCELLED);
        }
        persisted.setFundReservedAt(null);
        repository.save(persisted);
        log.info("🔄 Fund reservation invalidated");
    }

    private CreditApplication requireApplication(UUID applicationId) {
        return repository.findById(applicationId)
                .orElseThrow(() -> new IllegalStateException("Application not found: " + applicationId));
    }
}
