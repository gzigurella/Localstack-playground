package com.hr.analytics.employee.infrastructure.persistence.postgresql;

import com.hr.analytics.employee.infrastructure.config.InfrastructureProperties;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import javax.sql.DataSource;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

@ApplicationScoped
public class PostgreSQLClientProducer {

    private final InfrastructureProperties properties;

    public PostgreSQLClientProducer(InfrastructureProperties properties) {
        this.properties = properties;
    }

    @Produces
    @Singleton
    public DataSource createDataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(properties.getPostgresUrl());
        config.setUsername(properties.getPostgresUsername());
        config.setPassword(properties.getPostgresPassword());
        config.setMaximumPoolSize(properties.getPostgresPoolSize());
        config.setIdleTimeout(properties.getPostgresPoolIdleTimeout());
        
        HikariDataSource ds = new HikariDataSource(config);
        return ds;
    }
}
