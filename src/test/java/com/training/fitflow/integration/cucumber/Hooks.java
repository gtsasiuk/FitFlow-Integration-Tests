package com.training.fitflow.integration.cucumber;

import com.training.fitflow.integration.cucumber.context.TestContext;
import com.training.fitflow.repository.TraineeRepository;
import com.training.fitflow.repository.TrainerRepository;
import com.training.fitflow.repository.TrainingRepository;
import com.training.fitflow.workloadservice.repository.WorkloadRepository;
import io.cucumber.java.Before;
import io.restassured.RestAssured;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class Hooks {
    private final TestContext testContext;

    @Before
    public void setUp() {
        RestAssured.reset();

        var mainContext = testContext.getMainContext();
        var workloadContext = testContext.getWorkloadContext();

        mainContext.getBean(TrainingRepository.class).deleteAll();
        mainContext.getBean(TraineeRepository.class).deleteAll();
        mainContext.getBean(TrainerRepository.class).deleteAll();
        workloadContext.getBean(WorkloadRepository.class).deleteAll();

        testContext.getTraineeUsernames().clear();
        testContext.getTraineePasswords().clear();
        testContext.getTrainerUsernames().clear();
        testContext.getTrainerPasswords().clear();
        testContext.setJwtToken(null);
        testContext.setLastResponse(null);

    }
}