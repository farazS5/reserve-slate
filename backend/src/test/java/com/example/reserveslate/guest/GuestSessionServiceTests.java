package com.example.reserveslate.guest;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = "reserve-slate.guest-session.lifetime-minutes=90")
@Transactional
class GuestSessionServiceTests {

    private static final Instant CREATED_AT = Instant.parse("2027-01-05T14:00:00.123456Z");
    private static final Instant EXPIRES_AT = Instant.parse("2027-01-05T15:30:00.123456Z");

    @Autowired
    GuestSessionService service;

    @Autowired
    GuestSessionRepository sessions;

    @TestBean
    Clock clock;

    static Clock clock() {
        return Clock.fixed(CREATED_AT.plusNanos(789), ZoneOffset.UTC);
    }

    @Test
    void issuesAnImmediatelyUsableSessionWithTheConfiguredExpiry() {
        var issued = service.issue();
        var id = sessions.findActiveId(issued.token(), CREATED_AT).orElseThrow();

        assertEquals(EXPIRES_AT, issued.expiresAt());
        assertThat(service.findActiveId(issued.token().valueForClient())).contains(id);
    }

    @Test
    void distinguishesGuestsEvenWhenTheyStartAtTheSameInstant() {
        var first = service.issue();
        var second = service.issue();

        var firstId = service.findActiveId(first.token().valueForClient()).orElseThrow();
        var secondId = service.findActiveId(second.token().valueForClient()).orElseThrow();
        assertThat(firstId).isNotEqualTo(secondId);
    }

    @Test
    void aLookupJustBeforeExpiryDoesNotExtendTheSession() {
        var issued = service.issue();
        var value = issued.token().valueForClient();
        var id = service.findActiveId(value).orElseThrow();

        assertThat(at(EXPIRES_AT.minusNanos(1)).findActiveId(value)).contains(id);
        assertThat(at(EXPIRES_AT).findActiveId(value)).isEmpty();
        assertThat(at(EXPIRES_AT.plusSeconds(1)).findActiveId(value)).isEmpty();
    }

    @Test
    void rejectsASessionBeforeItsCreationTime() {
        var value = service.issue().token().valueForClient();

        assertThat(at(CREATED_AT.minusNanos(1)).findActiveId(value)).isEmpty();
    }

    @Test
    void increasingTheLifetimeOnlyAffectsNewSessions() {
        var previous = service.issue();
        var later = new GuestSessionService(sessions, Clock.fixed(EXPIRES_AT, ZoneOffset.UTC), 180);

        assertThat(later.findActiveId(previous.token().valueForClient())).isEmpty();
        assertEquals(EXPIRES_AT.plus(Duration.ofHours(3)), later.issue().expiresAt());
    }

    @Test
    void rejectsMissingAndMalformedTokens() {
        assertThat(service.findActiveId(null)).isEmpty();
        assertThat(service.findActiveId("")).isEmpty();
        assertThat(service.findActiveId("malformed")).isEmpty();
    }

    @Test
    void lookingUpAnUnknownTokenDoesNotRegisterIt() {
        var unknown = GuestSessionToken.generate();

        assertThat(service.findActiveId(unknown.valueForClient())).isEmpty();
        assertThat(sessions.findActiveId(unknown, clock.instant())).isEmpty();
    }

    @Test
    void stringOutputDoesNotRevealTheIssuedToken() {
        var issued = service.issue();

        assertFalse(issued.toString().contains(issued.token().valueForClient()));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveLifetimes(int minutes) {
        assertThrows(IllegalArgumentException.class,
                () -> new GuestSessionService(sessions, clock, minutes));
    }

    private GuestSessionService at(Instant instant) {
        return new GuestSessionService(sessions, Clock.fixed(instant, ZoneOffset.UTC), 90);
    }
}
