package com.example.reserveslate.guest;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

final class GuestSessionToken {

    private static final int TOKEN_BYTES = 32;
    private static final int TOKEN_CHARS = 43; // 32 bytes in unpadded Base64url
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final String value;

    private GuestSessionToken(String value) {
        this.value = value;
    }

    static GuestSessionToken generate() {
        var bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return new GuestSessionToken(ENCODER.encodeToString(bytes));
    }

    // Checks the format only. The session must still exist and be unexpired.
    static Optional<GuestSessionToken> parse(String value) {
        if (value == null || value.length() != TOKEN_CHARS) {
            return Optional.empty();
        }

        try {
            var bytes = Base64.getUrlDecoder().decode(value);
            // Re-encoding rejects alternate spellings of the same bytes.
            if (bytes.length != TOKEN_BYTES || !ENCODER.encodeToString(bytes).equals(value)) {
                return Optional.empty();
            }
            return Optional.of(new GuestSessionToken(value));
        } catch (IllegalArgumentException invalidBase64) {
            return Optional.empty();
        }
    }

    String valueForClient() {
        return value;
    }

    byte[] tokenHash() {
        // Hash the exact text the client sends, both at creation and at lookup.
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException("SHA-256 is required for guest sessions", unavailable);
        }
    }

    @Override
    public String toString() {
        return "GuestSessionToken[redacted]";
    }
}
