package com.example.reserveslate.business;

import com.example.reserveslate.business.BusinessSettings.ResourceDefinition;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessCatalogSettingsTests {

    @TestConfiguration(proxyBeanMethods = false)
    @EnableConfigurationProperties(BusinessSettings.class)
    static class SettingsOnly {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(SettingsOnly.class);

    @Test
    void coworkingExampleLoadsTwoRooms() {
        assertCatalog("coworking.yaml",
                new ResourceDefinition("cedar-room", "Cedar Room"),
                new ResourceDefinition("maple-room", "Maple Room"));
    }

    @Test
    void cameraRentalExampleLoadsTwoKits() {
        assertCatalog("camera-rental.yaml",
                new ResourceDefinition("mirrorless-kit", "Mirrorless Camera Kit"),
                new ResourceDefinition("cinema-kit", "Cinema Camera Kit"));
    }

    @Test
    void duplicateResourceKeysPreventStartup() {
        runner.withPropertyValues(
                "reserve-slate.business.display-name=Test Rental",
                "reserve-slate.business.time-zone=UTC",
                "reserve-slate.business.resources[0].resource-key=kit",
                "reserve-slate.business.resources[0].display-name=First Kit",
                "reserve-slate.business.resources[1].resource-key=kit",
                "reserve-slate.business.resources[1].display-name=Second Kit")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseMessage("Duplicate resource key: kit");
                });
    }

    private void assertCatalog(String filename, ResourceDefinition... expected) {
        runner.withPropertyValues(
                "spring.config.additional-location=file:../examples/businesses/" + filename)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    var settings = context.getBean(BusinessSettings.class);
                    assertThat(settings.resources()).containsExactlyInAnyOrder(expected);
                });
    }
}