package com.example.reserveslate.resource;

import java.util.List;

import com.example.reserveslate.business.BusinessSettings;
import com.example.reserveslate.business.BusinessSettings.ResourceDefinition;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class ResourceCatalogLoader implements ApplicationRunner {

    private final BusinessSettings settings;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;

    public ResourceCatalogLoader(
            BusinessSettings settings,
            JdbcTemplate jdbc,
            TransactionTemplate transactions) {
        this.settings = settings;
        this.jdbc = jdbc;
        this.transactions = transactions;
    }

    @Override
    public void run(ApplicationArguments args) {
        apply(settings.resources());
    }

    void apply(List<ResourceDefinition> resources) {
        transactions.executeWithoutResult(transaction -> {
            jdbc.execute("LOCK TABLE bookable_resource IN SHARE ROW EXCLUSIVE MODE");
            jdbc.update("UPDATE bookable_resource SET listed = false WHERE listed");

            for (var resource : resources) {
                jdbc.update("""
                        INSERT INTO bookable_resource (resource_key, display_name, listed)
                        VALUES (?, ?, true)
                        ON CONFLICT (resource_key) DO UPDATE
                        SET display_name = EXCLUDED.display_name,
                            listed = true
                        """, resource.resourceKey(), resource.displayName());
            }
        });
    }
}