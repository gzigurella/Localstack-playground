package com.hr.analytics.employee;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

import java.util.HashSet;
import java.util.Set;

@ApplicationPath("/api")
public class EmployeeProcessingApplication extends Application {

    @Override
    public Set<Class<?>> getClasses() {
        Set<Class<?>> classes = new HashSet<>();
        classes.add(com.hr.analytics.employee.infrastructure.rest.EmployeeResource.class);
        return classes;
    }
}
