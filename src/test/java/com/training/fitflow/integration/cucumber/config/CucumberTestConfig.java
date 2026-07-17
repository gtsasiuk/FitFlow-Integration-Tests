package com.training.fitflow.integration.cucumber.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan(basePackages = {
        "com.training.fitflow.integration.cucumber.context",
        "com.training.fitflow.integration.cucumber.steps"
})
public class CucumberTestConfig {
}