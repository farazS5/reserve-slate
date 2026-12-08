package com.example.reserveslate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ReserveSlateApplicationTests {

    @Test
    void queriesPostgres(@Autowired JdbcClient jdbc) {
        String version = jdbc.sql("SELECT version()")
                .query(String.class)
                .single();

        assertThat(version).startsWith("PostgreSQL 18.");
    }
}