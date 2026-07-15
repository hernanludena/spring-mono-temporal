package com.bancor.workflow;

import com.bancor.activities.CreditApprovalActivities;
import com.bancor.dto.CreditApplicationRequest;
import com.bancor.entity.CreditApplication;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Saga;
import io.temporal.workflow.SignalMethod;
import io.temporal.workflow.Workflow;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
@Slf4j
public class CreditApprovalWorkflowImpl implements CreditApprovalWorkflow {

    private String approveSignalReceived = null;
    private String rejectReason = null;
    private boolean requestMoreDocs = false;

    @SignalMethod
    public void approveSignal() {
        log.info("📩 Received approval signal");
        approveSignalReceived = "APPROVED";
    }

    @SignalMethod
    public void rejectSignal(String reason) {
        log.info("📩 Received rejection signal - Reason: {}", reason);
        rejectReason = reason;
    }

    @SignalMethod
    public void requestMoreDocsSignal() {
        log.info("📩 Received request for more documents signal");
        requestMoreDocs = true;
    }

    @Override
    public void processCredit(CreditApplicationRequest request) {
        log.info("🚀 Starting credit approval workflow for: {}", request.getName());

        CreditApplication application = new CreditApplication();
        application.setId(UUID.fromString(request.getApplicationId()));
        application.setName(request.getName());
        application.setDocumentId(request.getDocumentId());
        application.setEmail(request.getEmail());
        application.setLoanAmount(request.getLoanAmount());
        application.setLoanDuration(request.getLoanDuration());
        application.setMonthlyIncome(request.getMonthlyIncome());

        CreditApprovalActivities activities = Workflow.newActivityStub(CreditApprovalActivities.class,
                ActivityOptions.newBuilder()
                        .setRetryOptions(RetryOptions.newBuilder()
                                .setMaximumAttempts(3)
                                .build())
                        .setStartToCloseTimeout(Duration.ofSeconds(10))
                        .build());

        Saga.Options sagaOptions = new Saga.Options.Builder()
                .setParallelCompensation(false)
                .build();

        Saga saga = new Saga(sagaOptions);

        try {
            // Step 1: Validate identity
            activities.validateIdentity(request);
            saga.addCompensation(() -> {});

            // Step 2: Consult bureau
            String riskLevel = activities.consultBureau(application.getId(), request.getDocumentId());
            application.setRiskLevel(riskLevel);
            saga.addCompensation(() -> {});

            // Step 3: Calculate score
            Integer creditScore = activities.calculateScore(
                    application.getId(),
                    request.getMonthlyIncome(),
                    request.getLoanAmount(),
                    riskLevel);
            application.setCreditScore(creditScore);
            saga.addCompensation(() -> {});

            // Step 4: Pre-approve and block funds
            activities.preApproveAndBlockFunds(application);
            saga.addCompensation(() -> activities.invalidateFundReservation(application));

            // Step 5: Wait for operator signal (48 hours)
            log.info("⏳ Waiting for operator decision (48 hours)...");
            boolean operatorDecided = Workflow.await(
                    Duration.ofHours(48),
                    () -> approveSignalReceived != null || rejectReason != null
            );

            if (!operatorDecided) {
                log.info("🛑 Timeout: Auto-cancelling application for: {}", request.getName());
                activities.invalidateFundReservation(application);
                saga.compensate();
            } else if (rejectReason != null) {
                log.info("❌ Application rejected by operator: {}", request.getName());
                activities.rejectApplication(application, rejectReason);
                saga.compensate();
            } else if (approveSignalReceived != null) {
                log.info("✅ Application approved by operator: {}", request.getName());
                activities.disburseMoney(application);
            }

        } catch (Exception e) {
            log.error("❌ Error during credit approval for: {}. Error: {}", request.getName(), e.getMessage());
            saga.compensate();
        }

        log.info("✅ Credit approval workflow completed for: {}", request.getName());
    }
}
