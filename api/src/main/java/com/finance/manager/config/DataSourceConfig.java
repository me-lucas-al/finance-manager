package com.finance.manager.config;

import javax.sql.DataSource;

import com.finance.manager.config.properties.DatabaseProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSourceConfig {

    @Bean
    public DataSource dataSource(DatabaseProperties database) {
        String url = "jdbc:postgresql://%s:%d/%s"
                .formatted(database.host(), database.port(), database.name());

        return DataSourceBuilder.create()
                .url(url)
                .username(database.user())
                .password(database.password())
                .build();
    }
}