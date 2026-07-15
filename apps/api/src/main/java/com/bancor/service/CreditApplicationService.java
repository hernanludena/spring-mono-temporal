package com.bancor.service;

import com.bancor.dto.CreditApplicationRequest;
import com.bancor.dto.ApprovalResponse;
import com.bancor.dto.StatusDto;
import com.bancor.entity.CreditApplication;
import com.bancor.repository.CreditApplicationRepository;
import com.bancor.starter.CreditWorkflowStarter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class CreditApplicationService {

    @Autowired
    private CreditApplicationRepository repository;

    @Autowired
    private CreditWorkflowStarter workflowStarter;

    public ApprovalResponse submitApplication(CreditApplicationRequest request) {
        UUID applicationId = UUID.randomUUID();

        CreditApplication application = new CreditApplication();
        application.setId(applicationId);
        application.setName(request.getName());
        application.setDocumentId(request.getDocumentId());
        application.setEmail(request.getEmail());
        application.setLoanAmount(request.getLoanAmount());
        application.setLoanDuration(request.getLoanDuration());
        application.setMonthlyIncome(request.getMonthlyIncome());
        application.setStatus(CreditApplication.CreditStatus.PENDING);
        application.setCreatedAt(LocalDateTime.now());

        repository.save(application);
        request.setApplicationId(applicationId.toString());
        workflowStarter.startWorkflow(applicationId.toString(), request);

        return new ApprovalResponse(
                applicationId.toString(),
                "PENDING",
                "Credit application submitted successfully"
        );
    }

    public CreditApplication getApplication(UUID id) {
        return repository.findById(id).orElse(null);
    }

    public StatusDto getApplicationStatus(UUID id) {
        CreditApplication app = repository.findById(id).orElse(null);
        if (app == null) {
            return null;
        }

        StatusDto dto = new StatusDto();
        dto.setId(app.getId().toString());
        dto.setStatus(app.getStatus().name());
        dto.setCreditScore(app.getCreditScore());
        dto.setRejectionReason(app.getRejectionReason());
        dto.setStatusUpdatedAt(app.getApprovedAt() != null ? app.getApprovedAt() : app.getCreatedAt());

        return dto;
    }
}
