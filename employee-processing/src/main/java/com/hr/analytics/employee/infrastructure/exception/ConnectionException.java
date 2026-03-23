package com.hr.analytics.employee.infrastructure.exception;

public class ConnectionException extends InfrastructureException {

    private static final long serialVersionUID = 1L;

    private final String resource;

    public ConnectionException(String message, String resource) {
        super(message);
        this.resource = resource;
    }

    public ConnectionException(String message, Throwable cause, String resource) {
        super(message, cause);
        this.resource = resource;
    }

    public String getResource() {
        return resource;
    }
}
