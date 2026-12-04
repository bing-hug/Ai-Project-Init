package com.aiproject.init.service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AiProjectInitApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiProjectInitApplication.class, args);
    }
}
