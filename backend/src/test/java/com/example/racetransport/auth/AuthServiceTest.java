package com.example.racetransport.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.racetransport.auth.dto.AuthDtos.RegisterRequest;
import com.example.racetransport.auth.service.AuthService;
import com.example.racetransport.common.exception.ConflictException;
import com.example.racetransport.config.AppProperties;
import com.example.racetransport.security.JwtService;
import com.example.racetransport.user.entity.AppUser;
import com.example.racetransport.user.entity.CustomerProfile;
import com.example.racetransport.user.entity.Role;
import com.example.racetransport.user.repository.AppUserRepository;
import com.example.racetransport.user.repository.CustomerProfileRepository;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AuthServiceTest {

    private final AppUserRepository users = mock(AppUserRepository.class);
    private final CustomerProfileRepository customers = mock(CustomerProfileRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtService jwt = new JwtService(new AppProperties("Asia/Ho_Chi_Minh",
            new AppProperties.Jwt("test-auth-signing-key-123456789012345", 60, "irtms"),
            null, null, null, null), new MockEnvironment());
    private final AuthService service = new AuthService(users, customers, encoder,
            mock(AuthenticationManager.class), jwt, Clock.systemUTC());

    @Test
    void registerNormalizesEmailHashesPasswordAndCreatesCustomerProfile() {
        when(users.save(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser user = invocation.getArgument(0);
            user.setId(7L);
            return user;
        });

        var response = service.register(registration("New.Customer@Example.test"));

        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(saved.capture());
        AppUser user = saved.getValue();
        assertEquals("new.customer@example.test", user.getEmail());
        assertEquals(Role.CUSTOMER, user.getRole());
        assertTrue(encoder.matches("TestPass123", user.getPasswordHash()));
        assertEquals(7L, jwt.parseUserId(response.accessToken()).orElseThrow());
        ArgumentCaptor<CustomerProfile> profile = ArgumentCaptor.forClass(CustomerProfile.class);
        verify(customers).save(profile.capture());
        assertEquals(user, profile.getValue().getUser());
    }

    @Test
    void duplicateEmailDoesNotCreateAnotherProfile() {
        when(users.existsByEmailIgnoreCase("existing@example.test")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.register(registration("Existing@Example.test")));
        verifyNoInteractions(customers);
    }

    private static RegisterRequest registration(String email) {
        return new RegisterRequest(email, "TestPass123", "Test Customer", null, null, null, "VN", true);
    }
}
