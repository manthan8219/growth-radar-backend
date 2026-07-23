package com.growthradar.configuration;

import com.growthradar.common.constants.Constants;
import com.growthradar.configuration.properties.TemporalProperties;
import com.growthradar.workflow.CampaignActivitiesImpl;
import com.growthradar.workflow.CampaignWorkflowImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Temporal SDK configuration.
 * Only active when temporal.enabled=true is set in application properties.
 * This keeps the application startable without a running Temporal server in development.
 */
@Slf4j
@Configuration
@ConditionalOnProperty(name = "temporal.enabled", havingValue = "true")
@EnableConfigurationProperties(TemporalProperties.class)
public class TemporalConfiguration {

    @Bean
    public WorkflowServiceStubs workflowServiceStubs(TemporalProperties props) {
        log.info("Connecting to Temporal at {}", props.target());
        return WorkflowServiceStubs.newServiceStubs(
                WorkflowServiceStubsOptions.newBuilder()
                        .setTarget(props.target())
                        .build()
        );
    }

    @Bean
    public WorkflowClient workflowClient(WorkflowServiceStubs stubs) {
        return WorkflowClient.newInstance(stubs);
    }

    @Bean
    public WorkerFactory workerFactory(WorkflowClient workflowClient) {
        return WorkerFactory.newInstance(workflowClient);
    }

    @Bean
    public Worker campaignWorker(WorkerFactory workerFactory, CampaignActivitiesImpl activities) {
        Worker worker = workerFactory.newWorker(Constants.CAMPAIGN_TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(CampaignWorkflowImpl.class);
        worker.registerActivitiesImplementations(activities);
        // Note: activities.execute() maps to CampaignWorkflow.execute()
        workerFactory.start();
        log.info("Temporal campaign worker started on queue: {}", Constants.CAMPAIGN_TASK_QUEUE);
        return worker;
    }
}
