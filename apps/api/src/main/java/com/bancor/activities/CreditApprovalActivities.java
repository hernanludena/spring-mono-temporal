package com.bancor.activities;

import com.bancor.dto.CreditApplicationRequest;
import com.bancor.entity.CreditApplication;
import io.temporal.activity.ActivityInterface;
import java.math.BigDecimal;
import java.util.UUID;

@ActivityInterface
public interface CreditApprovalActivities {

    void validateIdentity(CreditApplicationRequest request);

    String consultBureau(UUID applicationId, String documentId);

    Integer calculateScore(UUID applicationId, BigDecimal income, BigDecimal amount, String riskLevel);

    void preApproveAndBlockFunds(CreditApplication application);

    void disburseMoney(CreditApplication application);

    void rejectApplication(CreditApplication application, String reason);

    void invalidateFundReservation(CreditApplication application);
}
