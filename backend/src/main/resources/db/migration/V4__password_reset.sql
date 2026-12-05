-- Quên mật khẩu: token đặt lại mật khẩu dùng một lần. Chỉ lưu băm SHA-256 của token, không lưu token gốc.
CREATE TABLE password_reset_token (
    id BIGINT IDENTITY(1,1) NOT NULL,
    user_id BIGINT NOT NULL,
    token_hash NVARCHAR(64) NOT NULL,
    expires_at DATETIME2(3) NOT NULL,
    used_at DATETIME2(3) NULL,
    created_at DATETIME2(3) NOT NULL CONSTRAINT df_prt_created_at DEFAULT SYSDATETIME(),
    CONSTRAINT pk_password_reset_token PRIMARY KEY (id),
    CONSTRAINT uq_prt_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES app_user (id)
);
CREATE INDEX ix_prt_user ON password_reset_token (user_id, used_at);
