package com.training.fitflow.integration.cucumber.context;

import com.training.fitflow.integration.cucumber.CucumberSpringConfiguration;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import lombok.Getter;
import lombok.Setter;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Component
@Getter
@Setter
public class TestContext {
    private Response lastResponse;
    private final Map<String, String> traineeUsernames = new LinkedHashMap<>();
    private final Map<String, String> traineePasswords = new LinkedHashMap<>();
    private final Map<String, String> trainerUsernames = new LinkedHashMap<>();
    private final Map<String, String> trainerPasswords = new LinkedHashMap<>();

    private String jwtToken;

    public ConfigurableApplicationContext getMainContext() {
        return CucumberSpringConfiguration.getMainContextStatic();
    }

    public ConfigurableApplicationContext getWorkloadContext() {
        return CucumberSpringConfiguration.getWorkloadContextStatic();
    }

    public int getMainServicePort() {
        return getMainContext().getEnvironment().getProperty("local.server.port", Integer.class);
    }

    public int getWorkloadServicePort() {
        return getWorkloadContext().getEnvironment().getProperty("local.server.port", Integer.class);
    }

    public String loginAs(String username, String password) {
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", password);

        Response response = RestAssured.given()
                .port(getMainServicePort())
                .contentType(ContentType.JSON)
                .body(body)
                .post("/api/v1/auth/login");

        assertThat(response.getStatusCode())
                .as("Login failed for %s: %s", username, response.asString())
                .isEqualTo(200);

        String token = response.jsonPath().getString("token");
        assertThat(token).isNotBlank();
        this.jwtToken = token;
        return token;
    }
}