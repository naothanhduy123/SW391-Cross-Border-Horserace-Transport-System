package com.example.racetransport.auth.service;

import com.example.racetransport.auth.dto.AuthDtos.AuthResponse;
import com.example.racetransport.common.exception.BadRequestException;
import com.example.racetransport.security.JwtService;
import com.example.racetransport.security.UserPrincipal;
import com.example.racetransport.user.entity.AppUser;
import com.example.racetransport.user.entity.CustomerProfile;
import com.example.racetransport.user.entity.CustomerType;
import com.example.racetransport.user.entity.Role;
import com.example.racetransport.user.repository.AppUserRepository;
import com.example.racetransport.user.repository.CustomerProfileRepository;
import com.example.racetransport.user.service.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Đăng nhập bằng Google (Gmail). Frontend gửi ID token; backend nhờ Google kiểm tra chữ ký/hạn dùng
 * (endpoint tokeninfo), rồi đối chiếu audience = Client ID của app và email đã xác minh.
 * Email đã có tài khoản → đăng nhập tài khoản đó; chưa có → tạo tài khoản CUSTOMER mới.
 */
@Service
public class GoogleAuthService {

    private static final Logger log = LoggerFactory.getLogger(GoogleAuthService.class);
    private static final String TOKENINFO_URL = "https://oauth2.googleapis.com/tokeninfo?id_token=";

    private final AppUserRepository users;
    private final CustomerProfileRepository customers;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final String clientId;

    public GoogleAuthService(AppUserRepository users, CustomerProfileRepository customers, PasswordEncoder passwordEncoder,
                             JwtService jwtService, Clock clock, @Value("${app.google.client-id:}") String clientId) {
        this.users = users;
        this.customers = customers;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
        this.clientId = clientId == null ? "" : clientId.trim();
    }

    @Transactional
    public AuthResponse login(String credential) {
        if (clientId.isEmpty()) {
            throw new BadRequestException("Đăng nhập Google chưa được cấu hình (thiếu GOOGLE_CLIENT_ID).");
        }
        JsonNode info = verify(credential);
        if (!clientId.equals(info.path("aud").asText())
                || !"true".equalsIgnoreCase(info.path("email_verified").asText())
                || info.path("email").asText("").isBlank()) {
            throw new BadCredentialsException("Google token không hợp lệ");
        }
        String email = info.path("email").asText().trim().toLowerCase(Locale.ROOT);
        String name = info.path("name").asText("").trim();

        AppUser user = users.findByEmailIgnoreCase(email).orElse(null);
        if (user == null) {
            user = new AppUser();
            user.setEmail(email);
            user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
            user.setFullName(name.isEmpty() ? email : name);
            user.setRole(Role.CUSTOMER);
            user.setEnabled(true);
            user.setLastLoginAt(LocalDateTime.now(clock));
            users.save(user);
            CustomerProfile profile = new CustomerProfile();
            profile.setUser(user);
            profile.setCustomerType(CustomerType.INDIVIDUAL);
            customers.save(profile);
            log.info("Registered new customer via Google id={}", user.getId());
        } else if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BadCredentialsException("Tài khoản đã bị khóa");
        } else {
            user.setLastLoginAt(LocalDateTime.now(clock));
        }
        UserPrincipal principal = UserPrincipal.from(user);
        return new AuthResponse(jwtService.generateToken(principal), "Bearer", jwtService.getExpirationSeconds(),
                UserService.toSummary(user));
    }

    private JsonNode verify(String credential) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(TOKENINFO_URL + URLEncoder.encode(credential, StandardCharsets.UTF_8)))
                    .timeout(Duration.ofSeconds(8)).GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                throw new BadCredentialsException("Google token không hợp lệ hoặc đã hết hạn");
            }
            return mapper.readTree(res.body());
        } catch (BadCredentialsException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BadRequestException("Không kiểm tra được token Google");
        } catch (Exception e) {
            log.warn("Google tokeninfo failed: {}", e.toString());
            throw new BadRequestException("Không kết nối được Google để xác thực. Thử lại sau.");
        }
    }
}
