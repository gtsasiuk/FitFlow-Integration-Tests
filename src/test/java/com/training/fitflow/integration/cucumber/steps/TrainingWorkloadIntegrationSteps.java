package com.training.fitflow.integration.cucumber.steps;

import com.training.fitflow.integration.cucumber.CucumberSpringConfiguration;
import com.training.fitflow.integration.cucumber.context.TestContext;
import com.training.fitflow.model.TrainingType;
import com.training.fitflow.repository.TrainingTypeRepository;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.awaitility.Awaitility;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class TrainingWorkloadIntegrationSteps {

    private final CucumberSpringConfiguration config;
    private final TestContext testContext;

    public TrainingWorkloadIntegrationSteps(CucumberSpringConfiguration config, TestContext testContext) {
        this.config = config;
        this.testContext = testContext;
    }

    @Given("a trainee {string} exists in the main service")
    public void aTraineeExistsInMainService(String username) {
        Map<String, Object> body = new HashMap<>();
        body.put("firstName", capitalize(username.split("\\.")[0]));
        body.put("lastName", capitalize(username.split("\\.")[1]));

        var response = RestAssured.given()
                .port(config.getMainServicePort())
                .contentType(ContentType.JSON)
                .body(body)
                .post("/api/v1/trainees");

        assertThat(response.getStatusCode()).isEqualTo(201);
        testContext.setLastTraineeUsername(response.jsonPath().getString("username"));
    }

    @Given("a trainer {string} with specialization {string} exists in the main service")
    public void aTrainerExistsInMainService(String username, String specializationName) {
        TrainingTypeRepository trainingTypeRepository =
                config.getMainContext().getBean(TrainingTypeRepository.class);

        TrainingType type = trainingTypeRepository.findAll().stream()
                .filter(t -> t.getName().equalsIgnoreCase(specializationName))
                .findFirst()
                .orElseGet(() -> trainingTypeRepository.save(new TrainingType(null, specializationName)));

        Map<String, Object> body = new HashMap<>();
        body.put("firstName", capitalize(username.split("\\.")[0]));
        body.put("lastName", capitalize(username.split("\\.")[1]));
        body.put("specializationId", type.getId());

        var response = RestAssured.given()
                .port(config.getMainServicePort())
                .contentType(ContentType.JSON)
                .body(body)
                .post("/api/v1/trainers");

        assertThat(response.getStatusCode()).isEqualTo(201);
        testContext.setLastTrainerUsername(response.jsonPath().getString("username"));
    }

    @When("a training is created for trainee {string} with trainer {string} on {string} for {int} minutes")
    public void aTrainingIsCreated(String traineeAlias, String trainerAlias, String date, int minutes) {
        Map<String, Object> body = new HashMap<>();
        body.put("traineeUsername", testContext.getLastTraineeUsername());
        body.put("trainerUsername", testContext.getLastTrainerUsername());
        body.put("trainingName", "Integration Test Training");
        body.put("trainingDate", date);
        body.put("trainingDuration", minutes);

        var response = RestAssured.given()
                .port(config.getMainServicePort())
                .contentType(ContentType.JSON)
                .body(body)
                .post("/api/v1/trainings");

        testContext.setLastResponse(response);
        assertThat(response.getStatusCode()).isEqualTo(201);
    }

    @When("the trainee {string} is deleted from the main service")
    public void theTraineeIsDeleted(String traineeAlias) {
        var response = RestAssured.given()
                .port(config.getMainServicePort())
                .delete("/api/v1/trainees/{username}", testContext.getLastTraineeUsername());

        assertThat(response.getStatusCode()).isEqualTo(204);
    }

    @Then("eventually the workload service should show {int} minutes for trainer {string} in year {int} month {int}")
    public void eventuallyWorkloadShouldShow(int expectedMinutes, String trainerAlias, int year, int month) {
        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    var response = RestAssured.given()
                            .port(config.getWorkloadServicePort())
                            .queryParam("year", year)
                            .queryParam("month", month)
                            .get("/api/v1/workload/{username}", testContext.getLastTrainerUsername());

                    assertThat(response.getStatusCode()).isEqualTo(200);
                    Long duration = response.jsonPath().getLong("years[0].months[0].trainingsSummaryDuration");
                    assertThat(duration).isEqualTo((long) expectedMinutes);
                });
    }

    @Then("eventually the workload service should show no workload entry for trainer {string} in year {int} month {int}")
    public void eventuallyWorkloadShouldShowNoEntry(String trainerAlias, int year, int month) {
        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    var response = RestAssured.given()
                            .port(config.getWorkloadServicePort())
                            .queryParam("year", year)
                            .get("/api/v1/workload/{username}", testContext.getLastTrainerUsername());

                    assertThat(response.getStatusCode()).isEqualTo(200);
                    var years = response.jsonPath().getList("years");
                    assertThat(years).isEmpty();
                });
    }

    private String capitalize(String s) {
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}