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

    @Test
    void createsBookableResourceTable(@Autowired JdbcClient jdbc) {
        var columns = jdbc.sql("""
                SELECT column_name
                FROM information_schema.columns
                WHERE table_schema = 'public'
                AND table_name = 'bookable_resource'
                """)
                .query(String.class)
                .list();

        assertThat(columns).contains("resource_key", "display_name");
    }
}