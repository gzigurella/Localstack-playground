package com.hr.analytics.career.infrastructure.persistence.postgresql;

import com.hr.analytics.career.infrastructure.config.ReplayProperties;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import javax.sql.DataSource;
import java.util.logging.Logger;

/**
 * CDI producer for PostgreSQL DataSource.
 * 
 * <p>Creates and manages a HikariCP connection pool for PostgreSQL
 * connections used by the snapshot store.</p>
 */
@ApplicationScoped
public class PostgreSQLClientProducer {

    private static final Logger LOGGER = Logger.getLogger(PostgreSQLClientProducer.class.getName());

    private final ReplayProperties properties;

    public PostgreSQLClientProducer(ReplayProperties properties) {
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
        config.setPoolName("career-replay-pool");
        
        // Additional HikariCP settings
        config.setMinimumIdle(2);
        config.setConnectionTimeout(30000);
        config.setMaxLifetime(1800000);
        config.setLeakDetectionThreshold(60000);
        
        HikariDataSource ds = new HikariDataSource(config);
        
        LOGGER.info("PostgreSQL DataSource created with pool size: " + properties.getPostgresPoolSize());
        return ds;
    }
}
