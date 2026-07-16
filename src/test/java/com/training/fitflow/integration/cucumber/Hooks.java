package com.training.fitflow.integration.cucumber;

import com.training.fitflow.repository.TraineeRepository;
import com.training.fitflow.repository.TrainerRepository;
import com.training.fitflow.repository.TrainingRepository;
import com.training.fitflow.workloadservice.repository.WorkloadRepository;
import io.cucumber.java.Before;
import io.restassured.RestAssured;

public class Hooks {

    private final CucumberSpringConfiguration config;

    public Hooks(CucumberSpringConfiguration config) {
        this.config = config;
    }

    @Before
    public void setUp() {
        RestAssured.reset();

        TrainingRepository trainingRepository = config.getMainContext().getBean(TrainingRepository.class);
        TraineeRepository traineeRepository = config.getMainContext().getBean(TraineeRepository.class);
        TrainerRepository trainerRepository = config.getMainContext().getBean(TrainerRepository.class);
        WorkloadRepository workloadRepository = config.getWorkloadContext().getBean(WorkloadRepository.class);

        trainingRepository.deleteAll();
        traineeRepository.deleteAll();
        trainerRepository.deleteAll();
        workloadRepository.deleteAll();
    }
}