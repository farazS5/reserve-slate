package com.example.reserveslate.guest;

import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuestSessionTokenTests {

    // Synthetic fixture made from the consecutive bytes 0xe0 through 0xff.
    private static final String EXAMPLE = "4OHi4-Tl5ufo6err7O3u7_Dx8vP09fb3-Pn6-_z9_v8";

    @Test
    void generates32BytesEncodedAsUnpaddedBase64Url() {
        var value = GuestSessionToken.generate().valueForClient();

        assertTrue(value.matches("[A-Za-z0-9_-]{43}"));
        assertEquals(32, Base64.getUrlDecoder().decode(value).length);
    }

    @Test
    void generatesFreshTokensForSeparateSessions() {
        var first = GuestSessionToken.generate();
        var second = GuestSessionToken.generate();

        assertFalse(first.valueForClient().equals(second.valueForClient()));
        assertFalse(Arrays.equals(first.tokenHash(), second.tokenHash()));
    }

    @Test
    void recoversTheSameLookupHashWhenTheClientReturnsTheToken() {
        var issued = GuestSessionToken.generate();
        var returned = GuestSessionToken.parse(issued.valueForClient()).orElseThrow();

        assertEquals(32, issued.tokenHash().length);
        assertArrayEquals(issued.tokenHash(), returned.tokenHash());
    }

    @Test
    void hashesTheExactEncodedTextWithSha256() {
        var token = GuestSessionToken.parse(EXAMPLE).orElseThrow();
        var expected = HexFormat.of().parseHex(
                "d90bad97384181273203dd0f8cc30e16a817bef7a51b026eb6bf0a7fcba3312a");

        assertArrayEquals(expected, token.tokenHash());
    }

    @Test
    void changingAReturnedHashDoesNotAffectLaterLookups() {
        var token = GuestSessionToken.parse(EXAMPLE).orElseThrow();
        var hash = token.tokenHash();
        var original = hash.clone();
        hash[0] ^= 1;

        assertArrayEquals(original, token.tokenHash());
    }

    @Test
    void redactsTheSecretInStringOutput() {
        var token = GuestSessionToken.parse(EXAMPLE).orElseThrow();

        assertEquals("GuestSessionToken[redacted]", token.toString());
    }

    @Test
    void rejectsMissingAndTruncatedTokens() {
        assertTrue(GuestSessionToken.parse(null).isEmpty());
        assertTrue(GuestSessionToken.parse("").isEmpty());
        assertTrue(GuestSessionToken.parse(EXAMPLE.substring(1)).isEmpty());
    }

    @Test
    void rejectsPaddingAndExtraCharacters() {
        assertTrue(GuestSessionToken.parse(EXAMPLE + "=").isEmpty());
        assertTrue(GuestSessionToken.parse(EXAMPLE + "A").isEmpty());
    }

    @Test
    void rejectsStandardBase64SymbolsAndWhitespace() {
        assertTrue(GuestSessionToken.parse(EXAMPLE.replace('-', '+')).isEmpty());
        assertTrue(GuestSessionToken.parse(EXAMPLE.replace('_', '/')).isEmpty());
        assertTrue(GuestSessionToken.parse(EXAMPLE.replace('-', ' ')).isEmpty());
    }

    @Test
    void rejectsNonCanonicalTrailingBits() {
        // The final '9' changes only the unused bits of the original '8'.
        var alternate = EXAMPLE.substring(0, EXAMPLE.length() - 1) + "9";

        assertTrue(GuestSessionToken.parse(alternate).isEmpty());
    }
}
