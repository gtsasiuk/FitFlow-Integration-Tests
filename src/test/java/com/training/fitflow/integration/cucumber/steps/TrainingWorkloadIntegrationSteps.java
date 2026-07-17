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

    // --------------------- GIVEN ---------------------

    @Given("a trainee {string} exists in the main service")
    public void aTraineeExistsInMainService(String alias) {
        Map<String, Object> body = new HashMap<>();
        body.put("firstName", capitalize(alias.split("\\.")[0]));
        body.put("lastName", capitalize(alias.split("\\.")[1]));

        Response response = RestAssured.given()
                .port(testContext.getMainServicePort())
                .contentType(ContentType.JSON)
                .body(body)
                .post("/api/v1/trainees");

        assertThat(response.getStatusCode())
                .as("Trainee creation failed: %s", response.asString())
                .isEqualTo(201);

        String username = response.jsonPath().getString("username");
        String password = response.jsonPath().getString("password"); // ← перевір поле в TraineeCreateResponse
        assertThat(username).isNotBlank();
        assertThat(password).as("Password missing in trainee response: %s", response.asString()).isNotBlank();

        testContext.getTraineeUsernames().put(alias, username);
        testContext.getTraineePasswords().put(alias, password);
    }

    @Given("a trainer {string} with specialization {string} exists in the main service")
    public void aTrainerExistsInMainService(String alias, String specializationName) {
        TrainingTypeRepository trainingTypeRepository =
                testContext.getMainContext().getBean(TrainingTypeRepository.class);

        TrainingType type = trainingTypeRepository.findAll().stream()
                .filter(t -> t.getName().equalsIgnoreCase(specializationName))
                .findFirst()
                .orElseGet(() -> trainingTypeRepository.save(new TrainingType(null, specializationName)));

        Map<String, Object> body = new HashMap<>();
        body.put("firstName", capitalize(alias.split("\\.")[0]));
        body.put("lastName", capitalize(alias.split("\\.")[1]));
        body.put("specializationId", type.getId()); // ← перевір поле в TrainerCreateRequest

        Response response = RestAssured.given()
                .port(testContext.getMainServicePort())
                .contentType(ContentType.JSON)
                .body(body)
                .post("/api/v1/trainers");

        assertThat(response.getStatusCode())
                .as("Trainer creation failed: %s", response.asString())
                .isEqualTo(201);

        String username = response.jsonPath().getString("username");
        String password = response.jsonPath().getString("password"); // ← перевір поле в TrainerCreateResponse
        assertThat(username).isNotBlank();
        assertThat(password).as("Password missing in trainer response: %s", response.asString()).isNotBlank();

        testContext.getTrainerUsernames().put(alias, username);
        testContext.getTrainerPasswords().put(alias, password);
    }

    // --------------------- WHEN ---------------------

    @When("a training is created for trainee {string} with trainer {string} on {string} for {int} minutes")
    public void aTrainingIsCreated(String traineeAlias, String trainerAlias, String date, int minutes) {
        String traineeUsername = testContext.getTraineeUsernames().get(traineeAlias);
        String traineePassword = testContext.getTraineePasswords().get(traineeAlias);
        String trainerUsername = testContext.getTrainerUsernames().get(trainerAlias);

        String token = testContext.loginAs(traineeUsername, traineePassword);

        Map<String, Object> body = new HashMap<>();
        body.put("traineeUsername", traineeUsername);
        body.put("trainerUsername", trainerUsername);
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

    @When("a training is created without authentication for trainee {string} with trainer {string} on {string} for {int} minutes")
    public void aTrainingIsCreatedWithoutAuth(String traineeAlias, String trainerAlias, String date, int minutes) {
        String traineeUsername = testContext.getTraineeUsernames().get(traineeAlias);
        String trainerUsername = testContext.getTrainerUsernames().get(trainerAlias);

        Map<String, Object> body = new HashMap<>();
        body.put("traineeUsername", traineeUsername);
        body.put("trainerUsername", trainerUsername);
        body.put("trainingName", "Integration Test Training");
        body.put("trainingDate", date);
        body.put("trainingDuration", minutes);

        Response response = RestAssured.given()
                .port(testContext.getMainServicePort())
                .contentType(ContentType.JSON)
                .body(body)
                .post("/api/v1/trainings");

        testContext.setLastResponse(response);
    }

    @When("the trainee {string} is deleted from the main service")
    public void theTraineeIsDeleted(String traineeAlias) {
        String traineeUsername = testContext.getTraineeUsernames().get(traineeAlias);
        String traineePassword = testContext.getTraineePasswords().get(traineeAlias);

        String token = testContext.loginAs(traineeUsername, traineePassword);

        Response response = RestAssured.given()
                .port(testContext.getMainServicePort())
                .header("Authorization", "Bearer " + token)
                .delete("/api/v1/trainees/{username}", traineeUsername);

        assertThat(response.getStatusCode())
                .as("Trainee deletion failed: %s", response.asString())
                .isEqualTo(204);
    }

    // --------------------- THEN ---------------------

    @Then("eventually the workload service should show {int} minutes for trainer {string} in year {int} month {int}")
    public void eventuallyWorkloadShouldShow(int expectedMinutes, String trainerAlias, int year, int month) {
        String trainerUsername = testContext.getTrainerUsernames().get(trainerAlias);

        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(300))
                .untilAsserted(() -> {
                    Response response = RestAssured.given()
                            .port(testContext.getWorkloadServicePort())
                            .queryParam("year", year)
                            .queryParam("month", month)
                            .get("/api/v1/workload/{username}", trainerUsername);

                    assertThat(response.getStatusCode())
                            .as("Workload GET failed: %s", response.asString())
                            .isEqualTo(200);
                    Long duration = response.jsonPath().getLong("years[0].months[0].trainingsSummaryDuration");
                    assertThat(duration).isEqualTo((long) expectedMinutes);
                });
    }

    @Then("eventually the workload service should have no workload for trainer {string} in year {int} month {int}")
    public void eventuallyWorkloadShouldHaveNoWorkload(String trainerAlias, int year, int month) {
        String trainerUsername = testContext.getTrainerUsernames().get(trainerAlias);

        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(300))
                .untilAsserted(() -> {
                    Response response = RestAssured.given()
                            .port(testContext.getWorkloadServicePort())
                            .queryParam("year", year)
                            .queryParam("month", month)
                            .get("/api/v1/workload/{username}", trainerUsername);

                    int status = response.getStatusCode();
                    if (status == 404) {
                        // trainer summary was removed or never existed — OK
                        return;
                    }
                    assertThat(status).isEqualTo(200);
                    var years = response.jsonPath().getList("years");
                    assertThat(years)
                            .as("Expected no workload but got: %s", response.asString())
                            .isEmpty();
                });
    }

    @Then("the last request should fail with status {int}")
    public void theLastRequestShouldFailWithStatus(int expectedStatus) {
        assertThat(testContext.getLastResponse()).isNotNull();
        assertThat(testContext.getLastResponse().getStatusCode()).isEqualTo(expectedStatus);
    }

    // --------------------- HELPERS ---------------------

    private String capitalize(String s) {
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}