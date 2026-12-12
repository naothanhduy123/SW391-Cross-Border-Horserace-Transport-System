package com.example.racetransport.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.racetransport.config.AppProperties;
import com.example.racetransport.user.entity.AppUser;
import com.example.racetransport.user.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class JwtServiceTest {

    private static final String SECRET = "jwt-test-signing-key-0123456789abcdef";

    @Test
    void validTokenReturnsUserId() {
        JwtService service = service(SECRET, 60);

        assertEquals(42L, service.parseUserId(service.generateToken(principal())).orElseThrow());
    }

    @Test
    void modifiedSignatureAndForeignTokensAreRejected() {
        JwtService service = service(SECRET, 60);
        String token = service.generateToken(principal());
        int signatureStart = token.lastIndexOf('.') + 1;
        char replacement = token.charAt(signatureStart) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, signatureStart) + replacement + token.substring(signatureStart + 1);

        assertTrue(service.parseUserId(tampered).isEmpty());
        assertTrue(service("different-jwt-test-key-0123456789abcdef", 60).parseUserId(token).isEmpty());
        assertTrue(service.parseUserId("invalid").isEmpty());
    }

    @Test
    void expiredTokenIsRejected() {
        String expired = service(SECRET, -1).generateToken(principal());
        assertTrue(service(SECRET, 60).parseUserId(expired).isEmpty());
    }

    @Test
    void shortSecretIsRejected() {
        assertThrows(IllegalStateException.class, () -> service("short", 60));
    }

    private static JwtService service(String secret, long expirationMinutes) {
        AppProperties props = new AppProperties("Asia/Ho_Chi_Minh",
                new AppProperties.Jwt(secret, expirationMinutes, "irtms"), null, null, null, null);
        return new JwtService(props, new MockEnvironment());
    }

    private static UserPrincipal principal() {
        AppUser user = new AppUser();
        user.setId(42L);
        user.setEmail("jwt@example.test");
        user.setRole(Role.CUSTOMER);
        user.setFullName("Test Customer");
        return UserPrincipal.from(user);
    }
}
