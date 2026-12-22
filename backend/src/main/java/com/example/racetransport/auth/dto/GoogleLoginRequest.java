package com.example.racetransport.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Đăng nhập bằng Google: {@code credential} là ID token (JWT) do Google Identity Services trả về. */
public record GoogleLoginRequest(@NotBlank @Size(max = 4000) String credential) { }
