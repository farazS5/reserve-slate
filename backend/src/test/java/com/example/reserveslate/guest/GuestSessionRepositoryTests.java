package com.example.reserveslate.guest;

import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class GuestSessionRepositoryTests {

    private static final Instant CREATED_AT = Instant.parse("2027-01-05T14:00:00.123456Z");
    private static final Instant EXPIRES_AT = Instant.parse("2027-01-05T15:00:00.123456Z");

    @Autowired
    GuestSessionRepository sessions;

    @Autowired
    JdbcTemplate jdbc;

    private final GuestSessionToken token = GuestSessionToken.generate();

    @Test
    void storesTheTokenHashAndTimesAtPostgresPrecision() {
        var id = sessions.insert(token, CREATED_AT.plusNanos(999), EXPIRES_AT.plusNanos(999));

        var storedHash = jdbc.queryForObject("""
                SELECT token_hash FROM guest_session
                WHERE id = ? AND created_at = ? AND expires_at = ?
                """, byte[].class, id,
                CREATED_AT.atOffset(ZoneOffset.UTC), EXPIRES_AT.atOffset(ZoneOffset.UTC));

        assertThat(id).isPositive();
        assertArrayEquals(token.tokenHash(), storedHash);
    }

    @Test
    void recognizesTheReturnedTokenAtTheExactCreationTime() {
        var id = sessions.insert(token, CREATED_AT, EXPIRES_AT);
        var returned = GuestSessionToken.parse(token.valueForClient()).orElseThrow();

        assertThat(sessions.findActiveId(returned, CREATED_AT)).contains(id);
    }

    @Test
    void distinguishesTwoSessionsWithTheSameLifetime() {
        var other = GuestSessionToken.generate();
        var firstId = sessions.insert(token, CREATED_AT, EXPIRES_AT);
        var secondId = sessions.insert(other, CREATED_AT, EXPIRES_AT);
        var now = CREATED_AT.plusSeconds(60);

        assertThat(firstId).isNotEqualTo(secondId);
        assertThat(sessions.findActiveId(token, now)).contains(firstId);
        assertThat(sessions.findActiveId(other, now)).contains(secondId);
    }

    @Test
    void rejectsAnUnknownTokenWhileAnotherSessionIsActive() {
        sessions.insert(token, CREATED_AT, EXPIRES_AT);
        var unknown = GuestSessionToken.generate();

        assertThat(sessions.findActiveId(unknown, CREATED_AT.plusSeconds(60))).isEmpty();
    }

    @Test
    void rejectsTheTokenImmediatelyBeforeCreation() {
        sessions.insert(token, CREATED_AT, EXPIRES_AT);

        assertThat(sessions.findActiveId(token, CREATED_AT.minusNanos(1))).isEmpty();
    }

    @Test
    void acceptsTheTokenImmediatelyBeforeExpiry() {
        var id = sessions.insert(token, CREATED_AT, EXPIRES_AT);

        assertThat(sessions.findActiveId(token, EXPIRES_AT.minusNanos(1))).contains(id);
    }

    @Test
    void rejectsTheTokenAtTheExactExpiryTime() {
        sessions.insert(token, CREATED_AT, EXPIRES_AT);

        assertThat(sessions.findActiveId(token, EXPIRES_AT)).isEmpty();
    }

    @Test
    void anExpiredLookupLeavesTheStoredSessionIntact() {
        var id = sessions.insert(token, CREATED_AT, EXPIRES_AT);

        assertThat(sessions.findActiveId(token, EXPIRES_AT.plusSeconds(1))).isEmpty();
        var storedHash = jdbc.queryForObject(
                "SELECT token_hash FROM guest_session WHERE id = ?", byte[].class, id);
        assertArrayEquals(token.tokenHash(), storedHash);
    }

    @Test
    void rejectsReusingTheSameTokenForANewPeriod() {
        sessions.insert(token, CREATED_AT, EXPIRES_AT);

        assertThrows(DuplicateKeyException.class,
                () -> sessions.insert(token, EXPIRES_AT, EXPIRES_AT.plusSeconds(60)));
    }
}
