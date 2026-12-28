package com.soa.auth.controller;

import com.soa.auth.dto.AuthRequest;
import com.soa.auth.dto.AuthResponse;
import com.soa.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping({"/", "/login"})
    public AuthResponse login(@Valid @RequestBody AuthRequest request) {
        return authService.login(request);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody AuthRequest request) {
        return authService.register(request);
    }

    @GetMapping("/auth")
    public Map<String, Object> verifyGet(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @RequestParam(value = "token", required = false) String tokenParam) {
        String raw = (authHeader != null && !authHeader.isBlank()) ? authHeader : tokenParam;
        return authService.verifyToken(raw);
    }

    @PostMapping("/auth")
    public Map<String, Object> verifyPost(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @RequestBody(required = false) Map<String, String> body) {
        String raw = (authHeader != null && !authHeader.isBlank())
                ? authHeader
                : (body != null ? body.get("token") : null);
        return authService.verifyToken(raw);
    }

    @GetMapping("/hello")
    public Map<String, Object> hello(Authentication authentication) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("message", "Hello World");
        res.put("user", authentication != null ? authentication.getName() : "anonymous");
        return res;
    }
}
