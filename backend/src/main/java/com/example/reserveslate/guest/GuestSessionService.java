package com.example.reserveslate.guest;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class GuestSessionService {

    private final GuestSessionRepository sessions;
    private final Clock clock;
    private final Duration lifetime;

    GuestSessionService(GuestSessionRepository sessions, Clock clock,
            @Value("${reserve-slate.guest-session.lifetime-minutes:480}") int lifetimeMinutes) {
        if (lifetimeMinutes <= 0) {
            throw new IllegalArgumentException("Guest session lifetime must be positive");
        }
        this.sessions = sessions;
        this.clock = clock;
        this.lifetime = Duration.ofMinutes(lifetimeMinutes);
    }

    IssuedSession issue() {
        var token = GuestSessionToken.generate();
        // Report the same expiry instant that PostgreSQL stores.
        var createdAt = clock.instant().truncatedTo(ChronoUnit.MICROS);
        var expiresAt = createdAt.plus(lifetime);
        sessions.insert(token, createdAt, expiresAt);
        return new IssuedSession(token, expiresAt);
    }

    public Optional<Long> findActiveId(String presentedToken) {
        return GuestSessionToken.parse(presentedToken)
                .flatMap(token -> sessions.findActiveId(token, clock.instant()));
    }

    // Keep the token wrapped so its redacted string representation is preserved.
    record IssuedSession(GuestSessionToken token, Instant expiresAt) {
    }
}
