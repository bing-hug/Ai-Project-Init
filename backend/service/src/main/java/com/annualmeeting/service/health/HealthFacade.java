package com.annualmeeting.service.health;

import com.annualmeeting.contract.health.HealthResponse;
import com.annualmeeting.contract.health.IHealthFacade;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class HealthFacade implements IHealthFacade {

    private final String serviceName;

    public HealthFacade(@Value("${spring.application.name:annual-meeting-service}") String serviceName) {
        this.serviceName = serviceName;
    }

    @Override
    public HealthResponse health() {
        return new HealthResponse("UP", serviceName, System.currentTimeMillis());
    }
}
