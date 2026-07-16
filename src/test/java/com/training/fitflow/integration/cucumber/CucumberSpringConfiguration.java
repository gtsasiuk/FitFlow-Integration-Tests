package com.training.fitflow.integration.cucumber;

import com.training.fitflow.FitFlowApplication;
import com.training.fitflow.integration.testcontainers.MongoTestContainer;
import com.training.fitflow.integration.testcontainers.PostgresTestContainer;
import com.training.fitflow.workloadservice.WorkloadServiceApplication;
import io.cucumber.spring.CucumberContextConfiguration;
import lombok.Getter;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

@CucumberContextConfiguration
@Getter
public class CucumberSpringConfiguration {

    private static ConfigurableApplicationContext mainContext;
    private static ConfigurableApplicationContext workloadContext;

    static {
        PostgresTestContainer.POSTGRES.start();
        MongoTestContainer.MONGO.start();

        mainContext = new SpringApplicationBuilder(FitFlowApplication.class)
                .profiles("test")
                .properties(
                        "server.port=0",
                        "spring.datasource.url=" + PostgresTestContainer.POSTGRES.getJdbcUrl(),
                        "spring.datasource.username=" + PostgresTestContainer.POSTGRES.getUsername(),
                        "spring.datasource.password=" + PostgresTestContainer.POSTGRES.getPassword(),
                        "spring.flyway.locations=classpath:db/migration",
                        "spring.jpa.hibernate.ddl-auto=validate",
                        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect",
                        "spring.activemq.broker-url=vm://shared-broker?broker.persistent=false",
                        "jwt.secret=integration-test-secret-key-32-chars-min",
                        "jwt.expiration=3600000"
                )
                .run();

        workloadContext = new SpringApplicationBuilder(WorkloadServiceApplication.class)
                .profiles("test")
                .properties(
                        "server.port=0",
                        "spring.data.mongodb.uri=" + MongoTestContainer.MONGO.getReplicaSetUrl(),
                        "spring.activemq.broker-url=vm://shared-broker?broker.persistent=false"
                )
                .run();
    }

    public int getMainServicePort() {
        return mainContext.getEnvironment().getProperty("local.server.port", Integer.class);
    }

    public int getWorkloadServicePort() {
        return workloadContext.getEnvironment().getProperty("local.server.port", Integer.class);
    }

    public ConfigurableApplicationContext getMainContext() {
        return mainContext;
    }

    public ConfigurableApplicationContext getWorkloadContext() {
        return workloadContext;
    }
}