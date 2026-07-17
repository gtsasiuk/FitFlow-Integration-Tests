package com.training.fitflow.integration.cucumber.steps;

import com.training.fitflow.integration.cucumber.context.TestContext;
import com.training.fitflow.model.TrainingType;
import com.training.fitflow.repository.TrainingTypeRepository;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import lombok.RequiredArgsConstructor;
import org.awaitility.Awaitility;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor
public class TrainingWorkloadIntegrationSteps {
    private final TestContext testContext;

    @Given("a trainee {string} exists in the main service")
    public void aTraineeExistsInMainService(String username) {
        Map<String, Object> body = new HashMap<>();
        body.put("firstName", capitalize(username.split("\\.")[0]));
        body.put("lastName", capitalize(username.split("\\.")[1]));

        Response response = RestAssured.given()
                .port(testContext.getMainServicePort())
                .contentType(ContentType.JSON)
                .body(body)
                .post("/api/v1/trainees");

        assertThat(response.getStatusCode())
                .as("Trainee creation failed: %s", response.asString())
                .isEqualTo(201);

        testContext.setLastTraineeUsername(response.jsonPath().getString("username"));
        testContext.setLastTraineePassword(response.jsonPath().getString("password")); // ← TODO поле
    }

    @Given("a trainer {string} with specialization {string} exists in the main service")
    public void aTrainerExistsInMainService(String username, String specializationName) {
        TrainingTypeRepository trainingTypeRepository =
                testContext.getMainContext().getBean(TrainingTypeRepository.class);

        TrainingType type = trainingTypeRepository.findAll().stream()
                .filter(t -> t.getName().equalsIgnoreCase(specializationName))
                .findFirst()
                .orElseGet(() -> trainingTypeRepository.save(new TrainingType(null, specializationName)));

        Map<String, Object> body = new HashMap<>();
        body.put("firstName", capitalize(username.split("\\.")[0]));
        body.put("lastName", capitalize(username.split("\\.")[1]));
        body.put("specializationId", type.getId());

        Response response = RestAssured.given()
                .port(testContext.getMainServicePort())
                .contentType(ContentType.JSON)
                .body(body)
                .post("/api/v1/trainers");

        assertThat(response.getStatusCode())
                .as("Trainer creation failed: %s", response.asString())
                .isEqualTo(201);

        testContext.setLastTrainerUsername(response.jsonPath().getString("username"));
        testContext.setLastTrainerPassword(response.jsonPath().getString("password")); // ← TODO поле
    }

    @When("a training is created for trainee {string} with trainer {string} on {string} for {int} minutes")
    public void aTrainingIsCreated(String traineeAlias, String trainerAlias, String date, int minutes) {
        // логінимось (можна trainee або trainer — залежить від того, кого дозволяє API)
        String token = testContext.loginAs(
                testContext.getLastTraineeUsername(),
                testContext.getLastTraineePassword()
        );

        Map<String, Object> body = new HashMap<>();
        body.put("traineeUsername", testContext.getLastTraineeUsername());
        body.put("trainerUsername", testContext.getLastTrainerUsername());
        body.put("trainingName", "Integration Test Training");
        body.put("trainingDate", date);
        body.put("trainingDuration", minutes);

        Response response = RestAssured.given()
                .port(testContext.getMainServicePort())
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + token)
                .body(body)
                .post("/api/v1/trainings");

        testContext.setLastResponse(response);
        assertThat(response.getStatusCode())
                .as("Training creation failed: %s", response.asString())
                .isEqualTo(201);
    }

    @When("the trainee {string} is deleted from the main service")
    public void theTraineeIsDeleted(String traineeAlias) {
        String token = testContext.getJwtToken();
        if (token == null) {
            token = testContext.loginAs(
                    testContext.getLastTraineeUsername(),
                    testContext.getLastTraineePassword()
            );
        }

        Response response = RestAssured.given()
                .port(testContext.getMainServicePort())
                .header("Authorization", "Bearer " + token)
                .delete("/api/v1/trainees/{username}", testContext.getLastTraineeUsername());

        assertThat(response.getStatusCode())
                .as("Trainee deletion failed: %s", response.asString())
                .isEqualTo(204);
    }

    @Then("eventually the workload service should show {int} minutes for trainer {string} in year {int} month {int}")
    public void eventuallyWorkloadShouldShow(int expectedMinutes, String trainerAlias, int year, int month) {
        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    Response response = RestAssured.given()
                            .port(testContext.getWorkloadServicePort())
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
                    Response response = RestAssured.given()
                            .port(testContext.getWorkloadServicePort())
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