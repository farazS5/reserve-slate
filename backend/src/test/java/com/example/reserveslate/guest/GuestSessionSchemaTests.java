package com.example.reserveslate.guest;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class GuestSessionSchemaTests {

    private static final String CREATED_AT = "2027-01-05T09:00:00-05:00";
    private static final String EXPIRES_AT = "2027-01-05T15:00:00Z";
    private static final String CHECK_VIOLATION = "23514";

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void findsTheGeneratedSessionIdByTokenHash() {
        var tokenHash = new byte[32];
        insert(tokenHash, CREATED_AT, EXPIRES_AT);

        var id = jdbc.queryForObject(
                "SELECT id FROM guest_session WHERE token_hash = ?", Long.class, tokenHash);

        assertThat(id).isPositive();
    }

    @Test
    void rejectsReusingTheSameHashForADifferentSessionPeriod() {
        var tokenHash = new byte[32];
        insert(tokenHash, CREATED_AT, EXPIRES_AT);

        assertThrows(DuplicateKeyException.class,
                () -> insert(tokenHash, EXPIRES_AT, "2027-01-05T16:00:00Z"));
    }

    @ParameterizedTest
    @ValueSource(ints = {31, 33})
    void rejectsHashesOfTheWrongSize(int bytes) {
        assertCheckViolation(() -> insert(new byte[bytes], CREATED_AT, EXPIRES_AT));
    }

    @ParameterizedTest
    @CsvSource({
            "2027-01-05T09:00:00-05:00, 2027-01-05T13:59:59Z",
            "2027-01-05T09:00:00-05:00, 2027-01-05T14:00:00Z",
            "-infinity,                 2027-01-05T15:00:00Z",
            "2027-01-05T09:00:00-05:00, infinity"
    })
    void requiresAFiniteExpiryAfterCreation(String createdAt, String expiresAt) {
        assertCheckViolation(() -> insert(new byte[32], createdAt, expiresAt));
    }

    private void insert(byte[] tokenHash, String createdAt, String expiresAt) {
        jdbc.update("""
                INSERT INTO guest_session (token_hash, created_at, expires_at)
                VALUES (?, CAST(? AS TIMESTAMPTZ), CAST(? AS TIMESTAMPTZ))
                """, tokenHash, createdAt, expiresAt);
    }

    private static void assertCheckViolation(Executable insert) {
        var failure = assertThrows(DataIntegrityViolationException.class, insert);
        var sqlError = assertInstanceOf(SQLException.class, failure.getMostSpecificCause());
        assertEquals(CHECK_VIOLATION, sqlError.getSQLState());
    }
}
