package com.bancor.starter;

import com.bancor.dto.CreditApplicationRequest;
import com.bancor.workflow.CreditApprovalWorkflow;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class CreditWorkflowStarter {

    @Autowired
    private WorkflowServiceStubs serviceStubs;

    public void startWorkflow(String applicationId, CreditApplicationRequest request) {
        WorkflowClient client = WorkflowClient.newInstance(serviceStubs);

        CreditApprovalWorkflow workflow = client.newWorkflowStub(
                CreditApprovalWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setTaskQueue("CREDIT_APPROVAL_QUEUE")
                        .setWorkflowId("credit_" + applicationId)
                        .build()
        );

        WorkflowClient.start(workflow::processCredit, request);
    }

    public void sendApprovalSignal(String applicationId) {
        WorkflowClient client = WorkflowClient.newInstance(serviceStubs);
        String workflowId = "credit_" + applicationId;
        CreditApprovalWorkflow workflow = client.newWorkflowStub(CreditApprovalWorkflow.class, workflowId);
        workflow.approveSignal();
    }

    public void sendRejectionSignal(String applicationId, String reason) {
        WorkflowClient client = WorkflowClient.newInstance(serviceStubs);
        String workflowId = "credit_" + applicationId;
        CreditApprovalWorkflow workflow = client.newWorkflowStub(CreditApprovalWorkflow.class, workflowId);
        workflow.rejectSignal(reason);
    }

    public void sendRequestMoreDocsSignal(String applicationId) {
        WorkflowClient client = WorkflowClient.newInstance(serviceStubs);
        String workflowId = "credit_" + applicationId;
        CreditApprovalWorkflow workflow = client.newWorkflowStub(CreditApprovalWorkflow.class, workflowId);
        workflow.requestMoreDocsSignal();
    }
}
