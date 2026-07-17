package com.training.fitflow.integration.cucumber;

import com.training.fitflow.integration.cucumber.config.CucumberTestConfig;
import com.training.fitflow.integration.cucumber.support.MainServiceTestBootstrap;
import com.training.fitflow.integration.cucumber.support.WorkloadServiceTestBootstrap;
import com.training.fitflow.integration.testcontainers.MongoTestContainer;
import com.training.fitflow.integration.testcontainers.PostgresTestContainer;
import io.cucumber.spring.CucumberContextConfiguration;
import lombok.Getter;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ContextConfiguration;

@CucumberContextConfiguration
@ContextConfiguration(classes = CucumberTestConfig.class)
@Getter
public class CucumberSpringConfiguration {
    private static ConfigurableApplicationContext mainContext;
    private static ConfigurableApplicationContext workloadContext;

    static {
        System.setProperty("spring.profiles.active", "test");

        PostgresTestContainer.POSTGRES.start();
        MongoTestContainer.MONGO.start();

        mainContext = new SpringApplicationBuilder(MainServiceTestBootstrap.class)
                .profiles("test")
                .run(
                        "--server.port=0",
                        "--spring.datasource.url=" + PostgresTestContainer.POSTGRES.getJdbcUrl(),
                        "--spring.datasource.username=" + PostgresTestContainer.POSTGRES.getUsername(),
                        "--spring.datasource.password=" + PostgresTestContainer.POSTGRES.getPassword(),
                        "--spring.datasource.driver-class-name=org.postgresql.Driver",
                        "--spring.flyway.url=" + PostgresTestContainer.POSTGRES.getJdbcUrl(),
                        "--spring.flyway.user=" + PostgresTestContainer.POSTGRES.getUsername(),
                        "--spring.flyway.password=" + PostgresTestContainer.POSTGRES.getPassword(),
                        "--spring.flyway.locations=classpath:db/migration",
                        "--spring.jpa.hibernate.ddl-auto=validate",
                        "--spring.activemq.broker-url=vm://shared-broker?broker.persistent=false",
                        "--jwt.secret=integration-test-secret-key-32-chars-min",
                        "--jwt.expiration=3600000"
                );

        workloadContext = new SpringApplicationBuilder(WorkloadServiceTestBootstrap.class)
                .profiles("test")
                .run(
                        "--server.port=0",
                        "--spring.data.mongodb.uri=" + MongoTestContainer.MONGO.getReplicaSetUrl(),
                        "--spring.activemq.broker-url=vm://shared-broker?broker.persistent=false"
                );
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

    public static ConfigurableApplicationContext getMainContextStatic() { return mainContext; }
    public static ConfigurableApplicationContext getWorkloadContextStatic() { return workloadContext; }
}