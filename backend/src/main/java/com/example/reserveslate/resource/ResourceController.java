package com.example.reserveslate.resource;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ResourceController {

    private final JdbcClient jdbc;

    public ResourceController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping(path = "/api/resources", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<ResourceSummary> listResources() {
        return jdbc.sql("""
                SELECT resource_key, display_name
                FROM bookable_resource
                WHERE listed
                ORDER BY resource_key
                """)
                .query(ResourceSummary.class)
                .list();
    }

    public record ResourceSummary(String resourceKey, String displayName) {}
}