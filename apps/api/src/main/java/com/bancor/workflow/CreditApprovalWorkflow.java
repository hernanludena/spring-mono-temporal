package com.bancor.workflow;

import com.bancor.dto.CreditApplicationRequest;
import io.temporal.workflow.SignalMethod;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface CreditApprovalWorkflow {

    @WorkflowMethod
    void processCredit(CreditApplicationRequest request);

    @SignalMethod
    void approveSignal();

    @SignalMethod
    void rejectSignal(String reason);

    @SignalMethod
    void requestMoreDocsSignal();
}
