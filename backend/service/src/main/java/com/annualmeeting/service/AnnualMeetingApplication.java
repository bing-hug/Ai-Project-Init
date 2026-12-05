package com.annualmeeting.service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AnnualMeetingApplication {

    public static void main(String[] args) {
        SpringApplication.run(AnnualMeetingApplication.class, args);
    }
}
