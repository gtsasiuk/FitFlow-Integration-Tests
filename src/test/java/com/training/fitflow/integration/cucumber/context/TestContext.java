package com.training.fitflow.integration.cucumber.context;

import io.restassured.response.Response;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TestContext {
    private Response lastResponse;
    private String lastTraineeUsername;
    private String lastTrainerUsername;
}