package com.example.racetransport.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.racetransport.auth.dto.AuthDtos.ForgotPasswordResponse;
import com.example.racetransport.auth.entity.PasswordResetToken;
import com.example.racetransport.auth.repository.PasswordResetTokenRepository;
import com.example.racetransport.auth.service.PasswordResetMailer;
import com.example.racetransport.auth.service.PasswordResetService;
import com.example.racetransport.common.exception.BadRequestException;
import com.example.racetransport.support.TestData;
import com.example.racetransport.user.entity.AppUser;
import com.example.racetransport.user.entity.Role;
import com.example.racetransport.user.repository.AppUserRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Quên mật khẩu: token một lần, có hạn, chỉ lưu băm; không lộ email có tồn tại hay không. */
class PasswordResetServiceTest {

    private AppUserRepository users;
    private PasswordResetTokenRepository tokens;
    private PasswordResetMailer mailer;
    private PasswordEncoder encoder;
    private PasswordResetService service;
    private AppUser user;
    private final List<PasswordResetToken> store = new ArrayList<>();

    @BeforeEach
    void setUp() {
        users = mock(AppUserRepository.class);
        tokens = mock(PasswordResetTokenRepository.class);
        mailer = mock(PasswordResetMailer.class);
        encoder = new BCryptPasswordEncoder();
        user = TestData.user(7, Role.CUSTOMER, "Tran Thu Ha");
        user.setEmail("ha@irtms.vn");
        user.setEnabled(true);
        when(users.findByEmailIgnoreCase("ha@irtms.vn")).thenReturn(Optional.of(user));
        when(tokens.save(any(PasswordResetToken.class))).thenAnswer(inv -> {
            PasswordResetToken t = inv.getArgument(0);
            store.add(t);
            return t;
        });
        when(tokens.findByTokenHash(anyString())).thenAnswer(inv ->
                store.stream().filter(t -> t.getTokenHash().equals(inv.getArgument(0))).findFirst());
        when(tokens.findByUserIdAndUsedAtIsNull(anyLong())).thenAnswer(inv ->
                store.stream().filter(t -> t.getUsedAt() == null).toList());
        when(tokens.findFirstByUserIdOrderByCreatedAtDesc(anyLong())).thenReturn(Optional.empty());
        service = new PasswordResetService(users, tokens, encoder, mailer, TestData.clock(), 30, "http://localhost:5173", true);
    }

    @Test
    void unknownEmailGetsSameMessageAndNoToken() {
        ForgotPasswordResponse res = service.requestReset("nobody@irtms.vn");
        assertTrue(res.message().startsWith("Nếu email tồn tại"));
        assertNull(res.devResetToken());
        verify(tokens, never()).save(any(PasswordResetToken.class));
        verify(mailer, never()).send(anyString(), anyString(), anyString(), anyLong());
    }

    @Test
    void disabledAccountGetsNoToken() {
        user.setEnabled(false);
        service.requestReset("ha@irtms.vn");
        verify(tokens, never()).save(any(PasswordResetToken.class));
    }

    @Test
    void requestStoresOnlyHashAndSendsLink() {
        when(mailer.send(anyString(), anyString(), anyString(), anyLong())).thenReturn(true);
        ForgotPasswordResponse res = service.requestReset("  HA@irtms.vn ");
        assertNull(res.devResetToken()); // mail gửi được thì không lộ token
        assertEquals(1, store.size());
        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(mailer).send(anyString(), anyString(), link.capture(), anyLong());
        String token = link.getValue().substring(link.getValue().indexOf("token=") + 6);
        assertTrue(link.getValue().startsWith("http://localhost:5173/reset-password?token="));
        assertTrue(!store.get(0).getTokenHash().contains(token) && store.get(0).getTokenHash().length() == 64);
    }

    @Test
    void devModeExposesTokenWhenMailNotConfigured() {
        when(mailer.send(anyString(), anyString(), anyString(), anyLong())).thenReturn(false);
        ForgotPasswordResponse res = service.requestReset("ha@irtms.vn");
        assertNotNull(res.devResetToken());
    }

    @Test
    void resetChangesPasswordAndTokenIsSingleUse() {
        when(mailer.send(anyString(), anyString(), anyString(), anyLong())).thenReturn(false);
        String token = service.requestReset("ha@irtms.vn").devResetToken();
        service.resetPassword(token, "MatKhauMoi99");
        assertTrue(encoder.matches("MatKhauMoi99", user.getPasswordHash()));
        assertThrows(BadRequestException.class, () -> service.resetPassword(token, "KhacNua12345"));
    }

    @Test
    void newRequestInvalidatesOlderToken() {
        when(mailer.send(anyString(), anyString(), anyString(), anyLong())).thenReturn(false);
        String first = service.requestReset("ha@irtms.vn").devResetToken();
        String second = service.requestReset("ha@irtms.vn").devResetToken();
        assertThrows(BadRequestException.class, () -> service.resetPassword(first, "MatKhauMoi99"));
        service.resetPassword(second, "MatKhauMoi99");
    }

    @Test
    void rapidRepeatRequestIsSilentlyThrottled() {
        PasswordResetToken recent = new PasswordResetToken();
        recent.setCreatedAt(LocalDateTime.now(TestData.clock()).minusSeconds(10));
        when(tokens.findFirstByUserIdOrderByCreatedAtDesc(anyLong())).thenReturn(Optional.of(recent));
        ForgotPasswordResponse res = service.requestReset("ha@irtms.vn");
        assertNull(res.devResetToken());
        verify(tokens, never()).save(any(PasswordResetToken.class));
    }

    @Test
    void expiredOrUnknownTokenIsRejected() {
        when(mailer.send(anyString(), anyString(), anyString(), anyLong())).thenReturn(false);
        String token = service.requestReset("ha@irtms.vn").devResetToken();
        store.get(0).setExpiresAt(LocalDateTime.now(TestData.clock()).minusMinutes(1));
        assertThrows(BadRequestException.class, () -> service.resetPassword(token, "MatKhauMoi99"));
        assertThrows(BadRequestException.class, () -> service.resetPassword("khong-ton-tai", "MatKhauMoi99"));
    }
}
