package com.training.fitflow.integration.cucumber.support;

import org.springframework.boot.actuate.autoconfigure.security.servlet.ManagementWebSecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableAutoConfiguration(exclude = {
        MongoAutoConfiguration.class,
        MongoDataAutoConfiguration.class,
        MongoRepositoriesAutoConfiguration.class,
})
@EntityScan(basePackages = "com.training.fitflow.model")
@EnableJpaRepositories(basePackages = "com.training.fitflow.repository")
@ComponentScan(basePackages = {
        "com.training.fitflow.config",
        "com.training.fitflow.controller",
        "com.training.fitflow.dto",
        "com.training.fitflow.exception",
        "com.training.fitflow.health",
        "com.training.fitflow.logging",
        "com.training.fitflow.mapper",
        "com.training.fitflow.messaging",
        "com.training.fitflow.model",
        "com.training.fitflow.repository",
        "com.training.fitflow.security",
        "com.training.fitflow.service",
        "com.training.fitflow.util"
})
public class MainServiceTestBootstrap {
}