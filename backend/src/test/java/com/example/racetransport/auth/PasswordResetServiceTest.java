package com.example.racetransport.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.racetransport.auth.entity.PasswordResetToken;
import com.example.racetransport.auth.repository.PasswordResetTokenRepository;
import com.example.racetransport.auth.service.PasswordResetMailer;
import com.example.racetransport.auth.service.PasswordResetService;
import com.example.racetransport.common.exception.BadRequestException;
import com.example.racetransport.user.entity.AppUser;
import com.example.racetransport.user.entity.Role;
import com.example.racetransport.user.repository.AppUserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class PasswordResetServiceTest {

    private final AppUserRepository users = mock(AppUserRepository.class);
    private final PasswordResetTokenRepository tokens = mock(PasswordResetTokenRepository.class);
    private final PasswordResetMailer mailer = mock(PasswordResetMailer.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final Clock clock = Clock.fixed(Instant.parse("2026-10-09T03:15:30Z"), ZoneOffset.UTC);
    private final PasswordResetService service = new PasswordResetService(users, tokens, encoder, mailer,
            clock, 30, "http://localhost:5173", true);
    private AppUser user;
    private PasswordResetToken stored;

    @BeforeEach
    void setUp() {
        user = new AppUser();
        user.setId(10L);
        user.setEmail("customer@example.test");
        user.setFullName("Test Customer");
        user.setRole(Role.CUSTOMER);
        when(users.findByEmailIgnoreCase(user.getEmail())).thenReturn(Optional.of(user));
        when(tokens.save(any(PasswordResetToken.class))).thenAnswer(invocation -> {
            stored = invocation.getArgument(0);
            return stored;
        });
    }

    @Test
    void unknownEmailDoesNotCreateResetToken() {
        assertNull(service.requestReset("unknown@example.test").devResetToken());
        verifyNoInteractions(tokens, mailer);
    }

    @Test
    void resetTokenIsHashedExpiresAndCanOnlyBeUsedOnce() {
        String raw = service.requestReset(user.getEmail()).devResetToken();
        assertNotNull(raw);
        assertEquals(64, stored.getTokenHash().length());
        assertFalse(stored.getTokenHash().contains(raw));
        assertEquals(LocalDateTime.now(clock).plusMinutes(30), stored.getExpiresAt());
        when(tokens.findByTokenHash(stored.getTokenHash())).thenReturn(Optional.of(stored));

        service.resetPassword(raw, "NewPass123");

        assertTrue(encoder.matches("NewPass123", user.getPasswordHash()));
        assertNotNull(stored.getUsedAt());
        assertThrows(BadRequestException.class, () -> service.resetPassword(raw, "OtherPass456"));
    }

    @Test
    void expiredResetTokenCannotChangePassword() {
        String raw = service.requestReset(user.getEmail()).devResetToken();
        stored.setExpiresAt(LocalDateTime.now(clock));
        when(tokens.findByTokenHash(stored.getTokenHash())).thenReturn(Optional.of(stored));

        assertThrows(BadRequestException.class, () -> service.resetPassword(raw, "NewPass123"));
        assertNull(stored.getUsedAt());
    }
}
