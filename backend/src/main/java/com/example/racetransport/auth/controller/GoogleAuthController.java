package com.example.racetransport.auth.controller;

import com.example.racetransport.auth.dto.AuthDtos.AuthResponse;
import com.example.racetransport.auth.dto.GoogleLoginRequest;
import com.example.racetransport.auth.service.GoogleAuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
public class GoogleAuthController {

    private final GoogleAuthService googleAuth;

    public GoogleAuthController(GoogleAuthService googleAuth) {
        this.googleAuth = googleAuth;
    }

    /** Public: đăng nhập bằng tài khoản Google/Gmail, trả JWT của hệ thống. */
    @PostMapping("/google")
    public AuthResponse google(@Valid @RequestBody GoogleLoginRequest req) {
        return googleAuth.login(req.credential());
    }
}
