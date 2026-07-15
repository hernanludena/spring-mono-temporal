package com.bancor.config;

import com.bancor.activities.CreditApprovalActivitiesImpl;
import com.bancor.workflow.CreditApprovalWorkflow;
import com.bancor.workflow.CreditApprovalWorkflowImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TemporalConfig {

    private final CreditApprovalActivitiesImpl creditApprovalActivities;

    public TemporalConfig(CreditApprovalActivitiesImpl creditApprovalActivities) {
        this.creditApprovalActivities = creditApprovalActivities;
    }

    @Bean
    public WorkerFactory workerFactory(WorkflowServiceStubs serviceStubs) {
        WorkflowClient client = WorkflowClient.newInstance(serviceStubs);
        WorkerFactory factory = WorkerFactory.newInstance(client);

        Worker worker = factory.newWorker("CREDIT_APPROVAL_QUEUE");
        worker.registerWorkflowImplementationTypes(CreditApprovalWorkflowImpl.class);
        worker.registerActivitiesImplementations(creditApprovalActivities);

        return factory;
    }

    @Bean
    public WorkflowServiceStubs serviceStubs() {
        return WorkflowServiceStubs.newInstance();
    }

    @Bean
    public ApplicationRunner startTemporalWorker(WorkerFactory workerFactory) {
        return args -> workerFactory.start();
    }
}
