package com.shopsphere.common;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class SecurityConfigTest {
    @Test void signedTokenValidatesIssuerSubjectAndRoles() {
        var config = new SecurityConfig();
        var key = config.signingKey("a-local-test-secret-with-at-least-32-bytes");
        var now = Instant.now();
        var subject = UUID.randomUUID().toString();
        var claims = JwtClaimsSet.builder().issuer("shopsphere").subject(subject)
                .issuedAt(now).expiresAt(now.plusSeconds(120)).claim("roles", List.of("CUSTOMER")).build();
        var token = config.jwtEncoder(key).encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        var decoded = config.jwtDecoder(key).decode(token.getTokenValue());
        assertEquals(subject, decoded.getSubject());
        assertEquals(List.of("CUSTOMER"), decoded.getClaimAsStringList("roles"));
        var wrong = config.signingKey("a-different-secret-with-at-least-32-bytes-long");
        assertThrows(JwtException.class, () -> config.jwtDecoder(wrong).decode(token.getTokenValue()));
    }

    @Test void shortSigningKeyRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SecurityConfig().signingKey("short"));
    }
}
