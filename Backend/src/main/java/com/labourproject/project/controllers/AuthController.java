package com.labourproject.project.controllers;

import com.labourproject.project.dto.request.GoogleAuthRequest;
import com.labourproject.project.dto.request.LoginRequest;
import com.labourproject.project.dto.request.SignupRequest;
import com.labourproject.project.dto.response.AuthResponse;
import com.labourproject.project.dto.request.CompleteProfileRequest;
import com.labourproject.project.service.UserService;
import com.labourproject.project.security.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    public AuthController(UserService userService, JwtUtil jwtUtil) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/signup")
    public ResponseEntity<AuthResponse> signup(@RequestBody @Valid SignupRequest request) {

        AuthResponse response = userService.signup(request);

        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        }

        return ResponseEntity.badRequest().body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody @Valid LoginRequest request) {

        AuthResponse response = userService.login(request);

        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        }

        return ResponseEntity.badRequest().body(response);
    }

    @PostMapping("/oauth/google/callback")
    public ResponseEntity<AuthResponse> googleCallback(@RequestBody @Valid GoogleAuthRequest request) {

        AuthResponse response = userService.loginWithGoogle(
                request.getCode(),
                request.getRedirectUri(),
                request.getRole(),
                request.getPhone(),
                request.getTradeCategory(),
                request.getExperienceYears(),
                request.getServiceArea());

        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        }

        return ResponseEntity.badRequest().body(response);
    }

    @PostMapping("/complete-profile")
    public ResponseEntity<AuthResponse> completeProfile(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody @Valid CompleteProfileRequest request) {

        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new AuthResponse("A pending Google profile session is required.", null, false));
        }

        String pendingToken = authorization.substring(7);
        if (!jwtUtil.isTokenValid(pendingToken)
                || !"PENDING_PROFILE".equals(jwtUtil.getRoleFromToken(pendingToken))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new AuthResponse("Invalid or expired pending Google profile session.", null, false));
        }

        String email = jwtUtil.getEmailFromToken(pendingToken);

        AuthResponse response = userService.completeProfile(
                email,
                request.getRole(),
                request.getPhone(),
                request.getTradeCategory(),
                request.getExperienceYears(),
                request.getServiceArea());

        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        }

        return ResponseEntity.badRequest().body(response);
    }
}
