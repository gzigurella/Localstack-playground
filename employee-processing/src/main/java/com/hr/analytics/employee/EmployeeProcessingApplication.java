package com.hr.analytics.employee;

import com.hr.analytics.employee.infrastructure.config.InfrastructureProperties;
import com.hr.analytics.employee.infrastructure.persistence.mongodb.MongoClientProducer;
import com.hr.analytics.employee.infrastructure.persistence.postgresql.PostgreSQLClientProducer;
import com.hr.analytics.employee.infrastructure.messaging.sqs.SqsClientProducer;
import jakarta.enterprise.inject.se.Se;
import jakarta.enterprise.inject.se.SeSelector;
import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;
import org.jboss.weld.environment.se.WeldContainer;

import java.util.HashSet;
import java.util.Set;

@ApplicationPath("/api")
public class EmployeeProcessingApplication implements Application {

    private final WeldContainer weld;

    public EmployeeProcessingApplication() {
        this.weld = new WeldContainer();
        this.weld.initialize();
    }

    @Override
    public Set<Class<?>> getClasses() {
        Set<Class<?>> classes = new HashSet<>();
        classes.add(com.hr.analytics.employee.infrastructure.rest.EmployeeResource.class);
        return classes;
    }

    public void shutdown() {
        if (weld != null) {
            weld.shutdown();
        }
    }
}
