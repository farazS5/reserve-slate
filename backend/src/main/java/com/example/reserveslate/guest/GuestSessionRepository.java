package com.example.reserveslate.guest;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.springframework.dao.support.DataAccessUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class GuestSessionRepository {

    private final JdbcTemplate jdbc;

    GuestSessionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    long insert(GuestSessionToken token, Instant createdAt, Instant expiresAt) {
        return jdbc.queryForObject("""
                INSERT INTO guest_session (token_hash, created_at, expires_at)
                VALUES (?, ?, ?)
                RETURNING id
                """, Long.class, token.tokenHash(), databaseTime(createdAt), databaseTime(expiresAt));
    }

    // The caller supplies the server clock's instant for this request.
    Optional<Long> findActiveId(GuestSessionToken token, Instant now) {
        var at = databaseTime(now);
        var ids = jdbc.queryForList("""
                SELECT id
                FROM guest_session
                WHERE token_hash = ?
                  AND created_at <= ?
                  AND expires_at > ?
                """, Long.class, token.tokenHash(), at, at);
        return DataAccessUtils.optionalResult(ids);
    }

    private static OffsetDateTime databaseTime(Instant instant) {
        // Match PostgreSQL precision without rounding a lookup up to the next microsecond.
        return instant.truncatedTo(ChronoUnit.MICROS).atOffset(ZoneOffset.UTC);
    }
}
