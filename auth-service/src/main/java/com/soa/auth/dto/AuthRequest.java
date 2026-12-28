package com.soa.auth.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;

public class AuthRequest {

    @NotBlank(message = "Tên đăng nhập không được để trống")
    @JsonAlias({"userName", "UserName", "email"})
    private String username;

    @NotBlank(message = "Mật khẩu không được để trống")
    @JsonAlias({"Password"})
    private String password;

    public AuthRequest() {
    }

    public AuthRequest(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
