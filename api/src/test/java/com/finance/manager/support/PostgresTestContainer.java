package com.finance.manager.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;

public final class PostgresTestContainer {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    static {
        POSTGRES.start();
    }

    private PostgresTestContainer() {
    }

    public static void register(DynamicPropertyRegistry registry) {
        registry.add("app.database.host", POSTGRES::getHost);
        registry.add("app.database.port", POSTGRES::getFirstMappedPort);
        registry.add("app.database.name", POSTGRES::getDatabaseName);
        registry.add("app.database.user", POSTGRES::getUsername);
        registry.add("app.database.password", POSTGRES::getPassword);
    }
}
